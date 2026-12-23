package com.goodoldtimes.portalgun;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.LinkRule;
import com.goodoldtimes.portalgun.rule.PlacementRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The open portals of one dimension and their links ({@code docs/modpack/portal-gun-portais.md}):
 * the only writer of portal blocks and of {@link LinkRule}. Saved with the dimension, so portals
 * link only inside it, as the original's file per dimension folder.
 *
 * <p>Every read checks that the stored cells still hold a portal of that key and colour (a block
 * may have been removed behind the network's back) and forgets the portal when not; a cell in an
 * unloaded chunk is trusted.
 *
 * <p>A moon portal ({@link #openMoon}) is a portal like the others, but it has no cells: nothing in
 * the world shows it but what the portal linked to it does ({@link MoonPull}).
 */
public final class PortalNetwork extends SavedData {
	/**
	 * One open portal: the cell that owns the link, the top cell, and the plane's set and type. A
	 * moon portal is always {@link #MOON}, whose cells and plane say nothing.
	 */
	private record Portal(BlockPos cell, BlockPos topCell, int set, int type, boolean moon) {
		static final Portal MOON = new Portal(BlockPos.ZERO, BlockPos.ZERO, PortalPlane.FLOOR, 0, true);

		/** The cells it has in the world: none for a moon portal. */
		List<BlockPos> cells() {
			return moon ? List.of() : List.of(cell, topCell);
		}

		boolean holds(BlockPos pos) {
			return cells().contains(pos);
		}

		Target target() {
			return new Target(cell, topCell, set, type);
		}
	}

	/** One saved portal. */
	private record Saved(PortalChannel channel, String player, PortalColour colour, BlockPos cell, BlockPos topCell, int set,
			int type, boolean moon) {
	}

	/** One of the two portals a pair may have. */
	record Side(ChannelKey key, PortalColour colour) {
	}

	/**
	 * A portal that opened.
	 *
	 * @param first  the cell in front of the hit face
	 * @param second the other cell
	 */
	public record Opened(BlockPos first, PortalPlane firstPlane, BlockPos second, PortalPlane secondPlane) {
	}

	/**
	 * The portal a cell is linked to.
	 *
	 * @param cell    its cell that owns the link (not the top one)
	 * @param topCell its top cell
	 */
	public record Target(BlockPos cell, BlockPos topCell, int set, int type) {
	}

	/** The portals that were open at one moment, for {@link #restore}; kept in memory only. */
	public static final class Snapshot {
		private final List<Saved> portals;

		private Snapshot(List<Saved> portals) {
			this.portals = List.copyOf(portals);
		}
	}

	private static final Codec<PortalChannel> CHANNEL_CODEC = Codec.stringResolver(PortalChannel::serialName, PortalBlockEntity::channelOf);
	private static final Codec<PortalColour> COLOUR_CODEC = Codec.stringResolver(PortalColour::serialName, PortalBlockEntity::colourOf);
	private static final Codec<Saved> SAVED_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			CHANNEL_CODEC.fieldOf("channel").forGetter(Saved::channel),
			Codec.STRING.optionalFieldOf("player", "").forGetter(Saved::player),
			COLOUR_CODEC.fieldOf("colour").forGetter(Saved::colour),
			BlockPos.CODEC.fieldOf("cell").forGetter(Saved::cell),
			BlockPos.CODEC.fieldOf("top_cell").forGetter(Saved::topCell),
			Codec.INT.fieldOf("set").forGetter(Saved::set),
			Codec.INT.fieldOf("type").forGetter(Saved::type),
			Codec.BOOL.optionalFieldOf("moon", false).forGetter(Saved::moon)).apply(instance, Saved::new));
	/** The open portals in the order they were first opened; decoding opens them again in that order. */
	private static final Codec<PortalNetwork> CODEC = SAVED_CODEC.listOf().fieldOf("portals").codec()
			.xmap(PortalNetwork::decode, PortalNetwork::encode);

	/**
	 * The saved type, {@code good-old-times:portals}, one per dimension. No data fixer: Fabric reads
	 * a saved data type with a null {@code DataFixTypes} as it is.
	 */
	public static final SavedDataType<PortalNetwork> TYPE = new SavedDataType<>(GoodOldTimes.id("portals"), PortalNetwork::new, CODEC, null);

	/** Blocks that hold no portal themselves and leave it to the block under them ({@link PlacementRule.Cells#readsSupportBelow}). */
	public static final TagKey<Block> SUPPORT_BELOW = TagKey.create(Registries.BLOCK, GoodOldTimes.id("portal_support_below"));

	/** A floor cell takes no portal with a pedestal nearer than this to the middle of its bottom. */
	private static final double PEDESTAL_DISTANCE = 0.4;

	private final LinkRule<Portal> rule = new LinkRule<>();
	/** The moon portals shot and not open yet; not saved. */
	private final Set<Side> awaited = new HashSet<>();
	private @Nullable ServerLevel level;

	public PortalNetwork() {
	}

	/** The network of {@code level}. */
	public static PortalNetwork of(ServerLevel level) {
		PortalNetwork network = level.getDataStorage().computeIfAbsent(TYPE);
		network.level = level;
		return network;
	}

	/**
	 * Tries to open a portal of {@code colour} and {@code key} on {@code face} of {@code hitBlock}
	 * ({@link PlacementRule#place}): closes the portals the hit marks and the one the new portal
	 * replaces, then sets the two cells and links them to the other colour of the key.
	 *
	 * @param projectileYaw the projectile's yaw in the 1.2.5 convention, for floors and ceilings
	 */
	public Optional<Opened> open(ServerLevel level, ChannelKey key, PortalColour colour, BlockPos hitBlock, Direction face,
			float projectileYaw) {
		this.level = level;
		PlacementRule.Placed placed = PlacementRule.place(cellsOf(level), key, colour, hitBlock.getX(), hitBlock.getY(), hitBlock.getZ(),
				face.get3DDataValue(), PlacementRule.yawDir(projectileYaw));
		for (PlacementRule.Occupant occupant : placed.close()) {
			rule.portal(occupant.key(), occupant.colour()).ifPresent(portal -> close(level, occupant.key(), occupant.colour(), portal, portal.cell()));
		}
		if (placed.portal().isEmpty()) {
			return Optional.empty();
		}
		PlacementRule.Attempt attempt = placed.portal().get();
		BlockPos first = pos(attempt.first().pos());
		BlockPos second = pos(attempt.second().pos());
		openAt(level, key, colour, first, attempt.first().plane(), second, attempt.second().plane());
		return Optional.of(new Opened(first, attempt.first().plane(), second, attempt.second().plane()));
	}

	/**
	 * Opens a portal on two given cells, without asking whether it fits there: closes every portal
	 * that holds one of them and the one the new portal replaces, then links it to the other colour
	 * of the key. A spawner and {@link #restore} open portals this way; a shot goes through {@link #open}.
	 */
	void openAt(ServerLevel level, ChannelKey key, PortalColour colour, BlockPos first, PortalPlane firstPlane, BlockPos second,
			PortalPlane secondPlane) {
		this.level = level;
		for (BlockPos cell : List.of(first, second)) {
			if (level.getBlockEntity(cell) instanceof PortalBlockEntity entity && entity.hasData()) {
				close(level, cell);
			}
		}
		Portal portal = firstPlane.top()
				? new Portal(second, first, firstPlane.set(), firstPlane.type(), false)
				: new Portal(first, second, firstPlane.set(), firstPlane.type(), false);
		// The portal this one replaces goes first: its cells tell their neighbours, and a new cell beside
		// them must not be there yet.
		closeColour(level, key, colour);
		// No neighbour update yet: a cell must not see its pair before both carry their data.
		level.setBlock(first, PortalGun.PORTAL.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.setBlock(second, PortalGun.PORTAL.defaultBlockState(), Block.UPDATE_CLIENTS);
		LinkRule.Opened<Portal> opened = rule.open(key, colour, portal);
		setup(level, first, key, colour, firstPlane, second);
		setup(level, second, key, colour, secondPlane, first);
		setLink(level, portal, opened.linked());
		opened.linked().ifPresent(other -> setLink(level, other, Optional.of(portal)));
		setDirty();
		// The portal's own cells are not told: a floor that takes a portal but does not keep it closes
		// it at the next change around, not at the opening.
		updateNeighbours(level, first, second);
	}

	/**
	 * A shot of {@code side} was aimed at the moon: {@link #openAwaitedMoon} will open its portal, unless
	 * that colour of the pair opens or closes before.
	 */
	void awaitMoon(Side side) {
		awaited.add(side);
	}

	/** {@code side} no longer awaits its moon portal: the shot's countdown is gone. */
	void forgetMoon(Side side) {
		awaited.remove(side);
	}

	/** Opens the moon portal of {@code side} if it is still awaited. */
	void openAwaitedMoon(ServerLevel level, Side side) {
		if (awaited.remove(side)) {
			openMoon(level, side.key(), side.colour());
		}
	}

	/**
	 * Opens the moon portal of {@code key} and {@code colour} in place of the pair's portal of that
	 * colour, and links the portal of the other colour to it. One that is open already stays.
	 */
	public void openMoon(ServerLevel level, ChannelKey key, PortalColour colour) {
		this.level = level;
		if (isMoon(key, colour)) {
			return;
		}
		closeColour(level, key, colour);
		rule.open(key, colour, Portal.MOON).linked().ifPresent(other -> setLink(level, other, Optional.of(Portal.MOON)));
		setDirty();
	}

	private boolean isMoon(ChannelKey key, PortalColour colour) {
		return rule.portal(key, colour).filter(Portal::moon).isPresent();
	}

	/**
	 * Closes the portal that holds {@code cell}: both cells become air (a spawner's cell stays, with
	 * no portal), the portal of the other colour loses its link and the closing sound plays once at
	 * the cell's centre. A portal block the network does not know is just cleared the same way.
	 */
	public void close(ServerLevel level, BlockPos cell) {
		this.level = level;
		for (LinkRule.Entry<Portal> entry : rule.entries()) {
			if (entry.portal().holds(cell)) {
				close(level, entry.key(), entry.colour(), entry.portal(), cell);
				return;
			}
		}
		clearCell(level, cell);
	}

	/** Takes the portal off one cell: a spawner's cell stays as an empty one, any other portal block becomes air. */
	private static void clearCell(ServerLevel level, BlockPos cell) {
		if (!level.getBlockState(cell).is(PortalGun.PORTAL)) {
			return;
		}
		if (level.getBlockEntity(cell) instanceof PortalBlockEntity entity && entity.spawner() != null) {
			entity.clearPortal();
			level.setBlock(cell, PortalGun.PORTAL.defaultBlockState().setValue(PortalBlock.OPEN, false), Block.UPDATE_ALL);
		} else {
			level.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	/**
	 * Makes the two cells of {@code cells} a portal spawner placed by {@code player}; a portal open on
	 * one of them stays. The caller checked the cells ({@link #takesSpawner}).
	 */
	static void placeSpawner(ServerLevel level, PlacementRule.Attempt cells, String player) {
		BlockPos first = pos(cells.first().pos());
		BlockPos second = pos(cells.second().pos());
		// No neighbour update yet: a cell must not see its pair before both carry their data.
		for (BlockPos cell : List.of(first, second)) {
			if (!level.getBlockState(cell).is(PortalGun.PORTAL)) {
				level.setBlock(cell, PortalGun.PORTAL.defaultBlockState().setValue(PortalBlock.OPEN, false), Block.UPDATE_CLIENTS);
			}
		}
		setSpawner(level, first, PortalBlockEntity.Spawner.placed(cells.first().plane(), player));
		setSpawner(level, second, PortalBlockEntity.Spawner.placed(cells.second().plane(), player));
		updateNeighbours(level, first, second);
	}

	private static void setSpawner(ServerLevel level, BlockPos cell, PortalBlockEntity.Spawner spawner) {
		if (level.getBlockEntity(cell) instanceof PortalBlockEntity entity) {
			entity.setSpawner(spawner);
		}
	}

	/** Whether a spawner may take {@code cell} for {@code face}: a portal fits there or one stands there, and no spawner does. */
	static boolean takesSpawner(ServerLevel level, PlacementRule.Pos cell, Direction face) {
		BlockPos pos = pos(cell);
		if (level.getBlockState(pos).is(PortalGun.PORTAL)) {
			return !(level.getBlockEntity(pos) instanceof PortalBlockEntity entity) || entity.spawner() == null;
		}
		return PlacementRule.valid(cellsOf(level), cell, face.get3DDataValue());
	}

	/**
	 * Ends the spawner that holds {@code cell}: a cell with an open portal only loses the mark, one
	 * without goes away (its top cell drops the item, {@link PortalBlockEntity#preRemoveSideEffects}).
	 */
	static void removeSpawner(ServerLevel level, BlockPos cell) {
		if (!(level.getBlockEntity(cell) instanceof PortalBlockEntity entity) || entity.spawner() == null) {
			return;
		}
		PortalBlockEntity other = entity.otherSpawnerCell();
		removeMark(level, entity);
		// Removing the first cell told the other one, which may be gone already.
		if (other != null && !other.isRemoved() && other.spawner() != null) {
			removeMark(level, other);
		}
	}

	private static void removeMark(ServerLevel level, PortalBlockEntity cell) {
		if (cell.hasData()) {
			cell.setSpawner(null);
		} else {
			level.setBlock(cell.getBlockPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	/** The face of the supporting block a portal of {@code plane} stands on, which is also where it looks. */
	static Direction faceOf(PortalPlane plane) {
		return Direction.from3DDataValue(PlacementRule.faceOf(plane));
	}

	/** Tells the blocks around the two cells of a portal or spawner, but not the cells themselves. */
	private static void updateNeighbours(ServerLevel level, BlockPos first, BlockPos second) {
		Direction toSecond = Direction.getNearest(second.subtract(first), Direction.UP);
		level.updateNeighborsAtExceptFromFacing(first, PortalGun.PORTAL, toSecond, null);
		level.updateNeighborsAtExceptFromFacing(second, PortalGun.PORTAL, toSecond.getOpposite(), null);
	}

	/** Closes both portals of {@code key} (the gun's reset). */
	public void closeKey(ServerLevel level, ChannelKey key) {
		for (PortalColour colour : PortalColour.values()) {
			closeColour(level, key, colour);
		}
	}

	/**
	 * Closes the portal of {@code key} and {@code colour}, if it is open, and forgets the one awaited on
	 * the moon; the other colour stays, unlinked.
	 */
	public void closeColour(ServerLevel level, ChannelKey key, PortalColour colour) {
		this.level = level;
		awaited.remove(new Side(key, colour));
		rule.portal(key, colour).ifPresent(portal -> close(level, key, colour, portal, portal.cell()));
	}

	/**
	 * The portal linked to the portal that holds {@code cell}; empty when unlinked, unknown or linked to
	 * a moon portal, which nothing travels to ({@link #moonLinked}).
	 */
	public Optional<Target> linkOf(BlockPos cell) {
		for (LinkRule.Entry<Portal> entry : rule.entries()) {
			if (entry.portal().holds(cell)) {
				if (!checked(entry.key(), entry.colour())) {
					return Optional.empty();
				}
				return checked(entry.key(), entry.colour().other())
						? rule.linked(entry.key(), entry.colour()).filter(other -> !other.moon()).map(Portal::target)
						: Optional.empty();
			}
		}
		return Optional.empty();
	}

	/** Whether the portal that holds {@code cell} is linked to a moon portal. */
	public boolean moonLinked(BlockPos cell) {
		for (LinkRule.Entry<Portal> entry : rule.entries()) {
			if (entry.portal().holds(cell)) {
				return isMoon(entry.key(), entry.colour().other()) && checked(entry.key(), entry.colour());
			}
		}
		return false;
	}

	/** Bit 1 when the blue portal of {@code key} is open, bit 2 when the orange one is. */
	public int mask(ChannelKey key) {
		for (PortalColour colour : PortalColour.values()) {
			checked(key, colour);
		}
		return rule.mask(key);
	}

	/** The portals open now, with their cells; whether a cell is a spawner's is not part of it. */
	public Snapshot snapshot() {
		for (LinkRule.Entry<Portal> entry : rule.entries()) {
			checked(entry.key(), entry.colour());
		}
		return new Snapshot(encode());
	}

	/**
	 * Closes every open portal of the dimension without a sound (a spawner's cells stay) and opens
	 * those of {@code snapshot} on their cells again, linked; one whose cells no longer take a portal
	 * stays closed. A moon portal still counting down opens no more: the snapshot holds what was open.
	 */
	public void restore(ServerLevel level, Snapshot snapshot) {
		this.level = level;
		awaited.clear();
		for (LinkRule.Entry<Portal> entry : rule.entries()) {
			close(level, entry.key(), entry.colour(), entry.portal(), null);
		}
		PlacementRule.Cells cells = cellsOf(level);
		for (Saved portal : snapshot.portals) {
			if (portal.moon()) {
				openMoon(level, new ChannelKey(portal.channel(), portal.player()), portal.colour());
				continue;
			}
			PortalPlane plane = new PortalPlane(portal.set(), portal.type(), false);
			int face = faceOf(plane).get3DDataValue();
			if (PlacementRule.valid(cells, pos(portal.cell()), face) && PlacementRule.valid(cells, pos(portal.topCell()), face)) {
				openAt(level, new ChannelKey(portal.channel(), portal.player()), portal.colour(), portal.cell(), plane, portal.topCell(),
						new PortalPlane(portal.set(), portal.type(), true));
			}
		}
	}

	/** @param soundCell where the closing sound plays, or null for none; a moon portal closes in silence */
	private void close(ServerLevel level, ChannelKey key, PortalColour colour, Portal portal, @Nullable BlockPos soundCell) {
		rule.close(key, colour);
		rule.portal(key, colour.other()).ifPresent(other -> setLink(level, other, Optional.empty()));
		setDirty();
		removeCells(level, key, colour, portal, soundCell);
	}

	/** Clears the cells of {@code portal} that still are its portal blocks and plays the closing sound, if any. */
	private void removeCells(ServerLevel level, ChannelKey key, PortalColour colour, Portal portal, @Nullable BlockPos soundCell) {
		if (soundCell != null && !portal.moon()) {
			level.playSound(null, soundCell.getX() + 0.5, soundCell.getY() + 0.5, soundCell.getZ() + 0.5, PortalGunSounds.CLOSE,
					SoundSource.BLOCKS, PortalGunSounds.VOLUME_CLOSE, 1.0F);
		}
		for (BlockPos cell : portal.cells()) {
			if (isCellOf(level, cell, key, colour)) {
				clearCell(level, cell);
			}
		}
	}

	/**
	 * Whether the portal of {@code key} and {@code colour}, if any, still stands; one that does not
	 * is forgotten.
	 */
	private boolean checked(ChannelKey key, PortalColour colour) {
		Optional<Portal> portal = rule.portal(key, colour);
		if (portal.isEmpty() || level == null) {
			return portal.isPresent();
		}
		if (stands(level, key, colour, portal.get())) {
			return true;
		}
		rule.close(key, colour);
		rule.portal(key, colour.other()).ifPresent(other -> setLink(level, other, Optional.empty()));
		setDirty();
		return false;
	}

	private static boolean stands(ServerLevel level, ChannelKey key, PortalColour colour, Portal portal) {
		for (BlockPos cell : portal.cells()) {
			if (level.isLoaded(cell) && !isCellOf(level, cell, key, colour)) {
				return false;
			}
		}
		return true;
	}

	private static boolean isCellOf(ServerLevel level, BlockPos cell, ChannelKey key, PortalColour colour) {
		return level.getBlockState(cell).is(PortalGun.PORTAL)
				&& level.getBlockEntity(cell) instanceof PortalBlockEntity entity
				&& entity.hasData() && entity.key().equals(key) && entity.colour() == colour;
	}

	private static void setup(ServerLevel level, BlockPos cell, ChannelKey key, PortalColour colour, PortalPlane plane, BlockPos pair) {
		if (level.getBlockEntity(cell) instanceof PortalBlockEntity entity) {
			entity.setup(key, colour, plane, pair, false);
		}
	}

	/** Tells the cells of {@code portal} what they are linked to. */
	private static void setLink(ServerLevel level, Portal portal, Optional<Portal> other) {
		for (BlockPos cell : portal.cells()) {
			// A cell not loaded now learns its link when it next ticks (PortalBlockEntity#followMoonLink).
			if (level.hasChunkAt(cell) && level.getBlockEntity(cell) instanceof PortalBlockEntity entity) {
				entity.setLink(other.isPresent(), other.filter(Portal::moon).isPresent());
			}
		}
	}

	/**
	 * What {@link PlacementRule} asks about the blocks, answered from {@code level}; the portal block
	 * asks {@link PlacementRule#stays} through it too.
	 */
	public static PlacementRule.Cells cellsOf(ServerLevel level) {
		return new PlacementRule.Cells() {
			@Override
			public int bottom() {
				return level.getMinY();
			}

			/** A spawner's cell with no portal is free: a shot may open its portal there. */
			@Override
			public boolean free(int x, int y, int z) {
				BlockState state = state(x, y, z);
				return state.canBeReplaced() || state.is(PortalGun.PORTAL) && !state.getValue(PortalBlock.OPEN);
			}

			@Override
			public boolean liquid(int x, int y, int z) {
				return !state(x, y, z).getFluidState().isEmpty();
			}

			/**
			 * An opaque full cube on every face; a slab or stairs on a face that is sturdy; farmland on
			 * its four sides.
			 */
			@Override
			public boolean solidOnSide(int x, int y, int z, int face) {
				BlockState state = state(x, y, z);
				if (state.isSolidRender()) {
					return true;
				}
				Direction side = Direction.from3DDataValue(face);
				if (state.getBlock() instanceof SlabBlock || state.getBlock() instanceof StairBlock) {
					return state.isFaceSturdy(level, new BlockPos(x, y, z), side);
				}
				return state.is(Blocks.FARMLAND) && side.getAxis().isHorizontal();
			}

			@Override
			public boolean glowstone(int x, int y, int z) {
				return state(x, y, z).is(Blocks.GLOWSTONE);
			}

			@Override
			public boolean leaves(int x, int y, int z) {
				return state(x, y, z).is(BlockTags.LEAVES);
			}

			/** A full collision cube of a block that stops movement. */
			@Override
			public boolean solidCube(int x, int y, int z) {
				BlockState state = state(x, y, z);
				return state.isSolid() && state.isCollisionShapeFullBlock(level, new BlockPos(x, y, z));
			}

			@Override
			public boolean opaqueCube(int x, int y, int z) {
				return state(x, y, z).isSolidRender();
			}

			@Override
			public boolean pedestalNear(int x, int y, int z) {
				Vec3 point = new Vec3(x + 0.5, y, z + 0.5);
				return !level.getEntities(PortalGunGear.PEDESTAL, AABB.ofSize(point, 2.0 * PEDESTAL_DISTANCE, 2.0 * PEDESTAL_DISTANCE,
						2.0 * PEDESTAL_DISTANCE), pedestal -> pedestal.isAlive() && pedestal.position().distanceTo(point) < PEDESTAL_DISTANCE).isEmpty();
			}

			@Override
			public boolean readsSupportBelow(int x, int y, int z) {
				return state(x, y, z).is(SUPPORT_BELOW);
			}

			@Override
			public PlacementRule.@Nullable Occupant portalAt(int x, int y, int z) {
				BlockPos pos = new BlockPos(x, y, z);
				if (state(x, y, z).is(PortalGun.PORTAL) && level.getBlockEntity(pos) instanceof PortalBlockEntity entity && entity.hasData()) {
					return new PlacementRule.Occupant(entity.key(), entity.colour());
				}
				return null;
			}

			private BlockState state(int x, int y, int z) {
				return level.getBlockState(new BlockPos(x, y, z));
			}
		};
	}

	private static BlockPos pos(PlacementRule.Pos pos) {
		return new BlockPos(pos.x(), pos.y(), pos.z());
	}

	private static PlacementRule.Pos pos(BlockPos pos) {
		return new PlacementRule.Pos(pos.getX(), pos.getY(), pos.getZ());
	}

	private static PortalNetwork decode(List<Saved> saved) {
		PortalNetwork network = new PortalNetwork();
		for (Saved portal : saved) {
			network.rule.open(new ChannelKey(portal.channel(), portal.player()), portal.colour(),
					new Portal(portal.cell(), portal.topCell(), portal.set(), portal.type(), portal.moon()));
		}
		return network;
	}

	private List<Saved> encode() {
		return rule.entries().stream()
				.map(entry -> new Saved(entry.key().channel(), entry.key().player(), entry.colour(), entry.portal().cell(),
						entry.portal().topCell(), entry.portal().set(), entry.portal().type(), entry.portal().moon()))
				.toList();
	}
}
