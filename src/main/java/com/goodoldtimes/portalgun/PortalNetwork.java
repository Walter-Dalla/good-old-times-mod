package com.goodoldtimes.portalgun;

import java.util.List;
import java.util.Optional;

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

/**
 * The open portals of one dimension and their links ({@code docs/modpack/portal-gun-portais.md}):
 * the only writer of portal blocks and of {@link LinkRule}. Saved with the dimension, so portals
 * link only inside it, as the original's file per dimension folder.
 *
 * <p>Every read checks that the stored cells still hold a portal of that key and colour (a block
 * may have been removed behind the network's back) and forgets the portal when not; a cell in an
 * unloaded chunk is trusted.
 */
public final class PortalNetwork extends SavedData {
	/** One open portal: the cell that owns the link, the top cell, and the plane's set and type. */
	private record Portal(BlockPos cell, BlockPos topCell, int set, int type) {
		boolean holds(BlockPos pos) {
			return cell.equals(pos) || topCell.equals(pos);
		}

		Target target() {
			return new Target(cell, topCell, set, type);
		}
	}

	/** One saved portal. */
	private record Saved(PortalChannel channel, String player, PortalColour colour, BlockPos cell, BlockPos topCell, int set,
			int type) {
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

	private static final Codec<PortalChannel> CHANNEL_CODEC = Codec.stringResolver(PortalChannel::serialName, PortalBlockEntity::channelOf);
	private static final Codec<PortalColour> COLOUR_CODEC = Codec.stringResolver(PortalColour::serialName, PortalBlockEntity::colourOf);
	private static final Codec<Saved> SAVED_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			CHANNEL_CODEC.fieldOf("channel").forGetter(Saved::channel),
			Codec.STRING.optionalFieldOf("player", "").forGetter(Saved::player),
			COLOUR_CODEC.fieldOf("colour").forGetter(Saved::colour),
			BlockPos.CODEC.fieldOf("cell").forGetter(Saved::cell),
			BlockPos.CODEC.fieldOf("top_cell").forGetter(Saved::topCell),
			Codec.INT.fieldOf("set").forGetter(Saved::set),
			Codec.INT.fieldOf("type").forGetter(Saved::type)).apply(instance, Saved::new));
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

	private final LinkRule<Portal> rule = new LinkRule<>();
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
		PortalPlane firstPlane = attempt.first().plane();
		PortalPlane secondPlane = attempt.second().plane();
		Portal portal = firstPlane.top()
				? new Portal(second, first, firstPlane.set(), firstPlane.type())
				: new Portal(first, second, firstPlane.set(), firstPlane.type());
		// The portal this one replaces goes first: its cells tell their neighbours, and a new cell beside
		// them must not be there yet.
		closeColour(level, key, colour);
		// No neighbour update yet: a cell must not see its pair before both carry their data.
		level.setBlock(first, PortalGun.PORTAL.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.setBlock(second, PortalGun.PORTAL.defaultBlockState(), Block.UPDATE_CLIENTS);
		LinkRule.Opened<Portal> opened = rule.open(key, colour, portal);
		boolean linked = opened.linked().isPresent();
		setup(level, first, key, colour, firstPlane, second, linked);
		setup(level, second, key, colour, secondPlane, first, linked);
		opened.linked().ifPresent(other -> setLinked(level, other, true));
		setDirty();
		// The portal's own cells are not told: a floor that takes a portal but does not keep it closes
		// it at the next change around, not at the opening.
		Direction toSecond = Direction.getNearest(second.subtract(first), Direction.UP);
		level.updateNeighborsAtExceptFromFacing(first, PortalGun.PORTAL, toSecond, null);
		level.updateNeighborsAtExceptFromFacing(second, PortalGun.PORTAL, toSecond.getOpposite(), null);
		return Optional.of(new Opened(first, firstPlane, second, secondPlane));
	}

	/**
	 * Closes the portal that holds {@code cell}: both cells become air, the portal of the other
	 * colour loses its link and the closing sound plays once at the cell's centre. A portal block
	 * the network does not know just becomes air.
	 */
	public void close(ServerLevel level, BlockPos cell) {
		this.level = level;
		for (LinkRule.Entry<Portal> entry : rule.entries()) {
			if (entry.portal().holds(cell)) {
				close(level, entry.key(), entry.colour(), entry.portal(), cell);
				return;
			}
		}
		if (level.getBlockState(cell).is(PortalGun.PORTAL)) {
			level.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	/** Closes both portals of {@code key} (the gun's reset). */
	public void closeKey(ServerLevel level, ChannelKey key) {
		for (PortalColour colour : PortalColour.values()) {
			closeColour(level, key, colour);
		}
	}

	/** Closes the portal of {@code key} and {@code colour}, if it is open; the other colour stays, unlinked. */
	public void closeColour(ServerLevel level, ChannelKey key, PortalColour colour) {
		this.level = level;
		rule.portal(key, colour).ifPresent(portal -> close(level, key, colour, portal, portal.cell()));
	}

	/** The portal linked to the portal that holds {@code cell}; empty when unlinked or unknown. */
	public Optional<Target> linkOf(BlockPos cell) {
		for (LinkRule.Entry<Portal> entry : rule.entries()) {
			if (entry.portal().holds(cell)) {
				if (!checked(entry.key(), entry.colour())) {
					return Optional.empty();
				}
				return checked(entry.key(), entry.colour().other())
						? rule.linked(entry.key(), entry.colour()).map(Portal::target)
						: Optional.empty();
			}
		}
		return Optional.empty();
	}

	/** Bit 1 when the blue portal of {@code key} is open, bit 2 when the orange one is. */
	public int mask(ChannelKey key) {
		for (PortalColour colour : PortalColour.values()) {
			checked(key, colour);
		}
		return rule.mask(key);
	}

	private void close(ServerLevel level, ChannelKey key, PortalColour colour, Portal portal, BlockPos soundCell) {
		rule.close(key, colour);
		rule.portal(key, colour.other()).ifPresent(other -> setLinked(level, other, false));
		setDirty();
		removeCells(level, key, colour, portal, soundCell);
	}

	/** Sets the cells of {@code portal} that still are its portal blocks to air and plays the closing sound. */
	private void removeCells(ServerLevel level, ChannelKey key, PortalColour colour, Portal portal, BlockPos soundCell) {
		level.playSound(null, soundCell.getX() + 0.5, soundCell.getY() + 0.5, soundCell.getZ() + 0.5, PortalGunSounds.CLOSE, SoundSource.BLOCKS,
				PortalGunSounds.VOLUME_CLOSE, 1.0F);
		for (BlockPos cell : List.of(portal.cell(), portal.topCell())) {
			if (isCellOf(level, cell, key, colour)) {
				level.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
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
		rule.portal(key, colour.other()).ifPresent(other -> setLinked(level, other, false));
		setDirty();
		return false;
	}

	private static boolean stands(ServerLevel level, ChannelKey key, PortalColour colour, Portal portal) {
		for (BlockPos cell : List.of(portal.cell(), portal.topCell())) {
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

	private static void setup(ServerLevel level, BlockPos cell, ChannelKey key, PortalColour colour, PortalPlane plane, BlockPos pair,
			boolean linked) {
		if (level.getBlockEntity(cell) instanceof PortalBlockEntity entity) {
			entity.setup(key, colour, plane, pair, linked);
		}
	}

	private static void setLinked(ServerLevel level, Portal portal, boolean linked) {
		for (BlockPos cell : List.of(portal.cell(), portal.topCell())) {
			if (level.isLoaded(cell) && level.getBlockEntity(cell) instanceof PortalBlockEntity entity) {
				entity.setLinked(linked);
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
			public boolean free(int x, int y, int z) {
				return state(x, y, z).canBeReplaced();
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

			/** No pedestal exists yet. */
			@Override
			public boolean pedestalNear(int x, int y, int z) {
				return false;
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

	private static PortalNetwork decode(List<Saved> saved) {
		PortalNetwork network = new PortalNetwork();
		for (Saved portal : saved) {
			network.rule.open(new ChannelKey(portal.channel(), portal.player()), portal.colour(),
					new Portal(portal.cell(), portal.topCell(), portal.set(), portal.type()));
		}
		return network;
	}

	private List<Saved> encode() {
		return rule.entries().stream()
				.map(entry -> new Saved(entry.key().channel(), entry.key().player(), entry.colour(), entry.portal().cell(),
						entry.portal().topCell(), entry.portal().set(), entry.portal().type()))
				.toList();
	}
}
