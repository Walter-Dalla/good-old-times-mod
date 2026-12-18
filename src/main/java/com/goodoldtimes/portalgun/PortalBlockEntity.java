package com.goodoldtimes.portalgun;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.PlacementRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.goodoldtimes.portalgun.rule.SpawnerRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * One cell of an open portal ({@code docs/modpack/portal-gun-portais.md}): which pair and colour it
 * belongs to, its plane, where the other cell is and whether the portal has a link. The cell may
 * also, or only, be one of the two of a portal spawner ({@link Spawner}). Saved with the world and
 * sent to the client for the renderer. {@link PortalNetwork} is the only writer of the portal.
 */
public class PortalBlockEntity extends BlockEntity {
	private static final String CHANNEL = "channel";
	private static final String PLAYER = "player";
	private static final String COLOUR = "colour";
	private static final String SET = "set";
	private static final String TYPE = "type";
	private static final String TOP = "top";
	private static final String PAIR = "pair";
	private static final String LINKED = "linked";
	private static final String MOON_LINK = "moon_link";
	private static final String SPAWNER = "spawner";
	private static final String SPAWNER_COLOUR = "spawner_colour";
	private static final String SPAWNER_CHANNEL = "spawner_channel";
	private static final String SPAWNER_PLAYER = "spawner_player";
	private static final String SPAWNER_SET = "spawner_set";
	private static final String SPAWNER_TYPE = "spawner_type";
	private static final String SPAWNER_TOP = "spawner_top";
	private static final String SPAWNER_CLOSE = "spawner_close";
	private static final String POWERED = "powered";

	/**
	 * What one of the two cells of a portal spawner keeps; both cells hold the same but the plane's
	 * top.
	 *
	 * @param plane        the plane this cell has in the spawner's portal
	 * @param choice       the portal it opens
	 * @param player       whose pair {@link PortalChannel#SELF} means: the name of the player who chose
	 *                     that channel, or who placed the spawner
	 * @param closeWhenCut whether the portal closes when the signal ends
	 * @param powered      whether a signal reached the spawner on its last tick
	 */
	public record Spawner(PortalPlane plane, SpawnerRule.Choice choice, String player, boolean closeWhenCut, boolean powered) {
		/** A spawner just placed by {@code player}. */
		static Spawner placed(PortalPlane plane, String player) {
			return new Spawner(plane, SpawnerRule.DEFAULT_CHOICE, player, SpawnerRule.DEFAULT_CLOSE_WHEN_CUT, false);
		}

		Spawner withPowered(boolean powered) {
			return new Spawner(plane, choice, player, closeWhenCut, powered);
		}

		/** The pair the spawner's portal belongs to. */
		public ChannelKey key() {
			return ChannelKey.of(choice.channel(), player);
		}

		/**
		 * The spawner's other cell, seen from its cell at {@code pos}. It is not always the
		 * {@link PortalBlockEntity#pair}: a portal a player shot may share only one cell with a spawner.
		 */
		public BlockPos other(BlockPos pos) {
			Direction toTop = Direction.from3DDataValue(PlacementRule.towardTop(plane));
			return pos.relative(plane.top() ? toTop.getOpposite() : toTop);
		}
	}

	private @Nullable PortalChannel channel;
	private String player = "";
	private @Nullable PortalColour colour;
	private int set;
	private int type;
	private boolean top;
	private @Nullable BlockPos pair;
	private boolean linked;
	private boolean moonLink;
	/** Set on a cell of a portal spawner, with or without an open portal. */
	private @Nullable Spawner spawner;
	/** Entities that came out of this cell still rising; not saved, not sent to the client. */
	private final List<Entity> rising = new ArrayList<>();
	/** What the cell pulls while its portal is linked to a moon portal. */
	private final MoonPull moonPull = new MoonPull(this);

	public PortalBlockEntity(BlockPos pos, BlockState state) {
		super(PortalGun.PORTAL_BLOCK_ENTITY, pos, state);
	}

	/** Writes the cell's data and sends it to the client. */
	public void setup(ChannelKey key, PortalColour colour, PortalPlane plane, BlockPos pair, boolean linked) {
		this.channel = key.channel();
		this.player = key.player();
		this.colour = colour;
		this.set = plane.set();
		this.type = plane.type();
		this.top = plane.top();
		this.pair = pair.immutable();
		this.linked = linked;
		this.moonLink = false;
		changed();
	}

	/** The cell holds no open portal any more; only a cell of a spawner is kept without one. */
	void clearPortal() {
		this.channel = null;
		this.player = "";
		this.colour = null;
		this.pair = spawner == null ? null : spawner.other(worldPosition);
		this.linked = false;
		this.moonLink = false;
		moonPull.release();
		changed();
	}

	/** The spawner this cell belongs to, or null. */
	public @Nullable Spawner spawner() {
		return spawner;
	}

	/** Makes the cell one of a spawner, changes that spawner's data or, with null, takes the mark off. */
	void setSpawner(@Nullable Spawner spawner) {
		this.spawner = spawner;
		if (!hasData()) {
			this.pair = spawner == null ? null : spawner.other(worldPosition);
		}
		changed();
	}

	/** The spawner's other cell, or null when this cell is of no spawner or the other one does not point back. */
	@Nullable PortalBlockEntity otherSpawnerCell() {
		return spawner != null && level != null && level.getBlockEntity(spawner.other(worldPosition)) instanceof PortalBlockEntity other
				&& other.spawner != null && other.spawner.other(other.worldPosition).equals(worldPosition) ? other : null;
	}

	/** Whether the cell holds an open portal; a portal block with neither a portal nor a spawner removes itself. */
	public boolean hasData() {
		return channel != null && colour != null && pair != null;
	}

	/** The pair the cell belongs to; only valid when {@link #hasData()}. */
	public ChannelKey key() {
		return new ChannelKey(channel, player);
	}

	public @Nullable PortalColour colour() {
		return colour;
	}

	public PortalPlane plane() {
		return new PortalPlane(set, type, top);
	}

	/** The other cell of the open portal or, with none open, of the spawner; null before setup. */
	public @Nullable BlockPos pair() {
		return pair;
	}

	/** Whether the portal of this cell is linked to the portal of the other colour. */
	public boolean linked() {
		return linked;
	}

	/** Whether that other portal is a moon portal. */
	public boolean moonLink() {
		return moonLink;
	}

	/** What the cell pulls while {@link #moonLink}. */
	MoonPull moonPull() {
		return moonPull;
	}

	/** A cell that goes, or whose chunk is unloaded, lets go of what it pulls. */
	@Override
	public void setRemoved() {
		super.setRemoved();
		moonPull.release();
	}

	/** Marks the cell linked or not, to a moon portal or not, and sends that to the client when it changes. */
	void setLink(boolean linked, boolean moonLink) {
		if (this.linked != linked || this.moonLink != moonLink) {
			this.linked = linked;
			this.moonLink = moonLink;
			if (!moonLink) {
				moonPull.release();
			}
			changed();
		}
	}

	/**
	 * Server ticker: a portal block that never got its data (placed by a command) goes away; a cell
	 * with a portal sends on the entities that pass through it ({@link PortalTravel#tick}) or, linked to
	 * a moon portal, pulls what is around ({@link MoonPull#tick}), then clears
	 * the fall of those that came out of it and stopped rising ({@link PortalTravel#settle}). A
	 * spawner's cell then follows its redstone signal.
	 */
	public static void serverTick(Level level, BlockPos pos, BlockState state, PortalBlockEntity portal) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		if (!portal.hasData() && portal.spawner == null) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			return;
		}
		if (portal.hasData() && portal.followMoonLink(server, pos)) {
			portal.moonPull.tick(server);
		} else if (portal.hasData()) {
			PortalTravel.tick(server, pos, portal);
		}
		PortalTravel.settle(portal);
		portal.followSignal(server);
	}

	/**
	 * Whether the network links the portal of this cell to a moon portal; {@link #moonLink} follows it.
	 * The network tells only the cells whose chunk is loaded, so a cell loaded later learns it here.
	 */
	private boolean followMoonLink(ServerLevel server, BlockPos pos) {
		PortalNetwork network = PortalNetwork.of(server);
		boolean moon = network.moonLinked(pos);
		if (moon != moonLink) {
			setLink(moon || network.linkOf(pos).isPresent(), moon);
		}
		return moon;
	}

	/**
	 * A signal that reaches either cell of the spawner opens its portal, in place of a different one;
	 * when it ends on both, the spawner's portal closes if the option says so ({@link SpawnerRule#onSignal}).
	 */
	private void followSignal(ServerLevel server) {
		if (spawner == null || !server.hasChunkAt(spawner.other(worldPosition))) {
			return;
		}
		PortalBlockEntity other = otherSpawnerCell();
		if (other == null) {
			return;
		}
		boolean powered = server.hasNeighborSignal(worldPosition) || server.hasNeighborSignal(other.worldPosition);
		SpawnerRule.Edge edge = SpawnerRule.onSignal(spawner.powered(), powered, spawner.closeWhenCut());
		if (spawner.powered() != powered) {
			setSpawner(spawner.withPowered(powered));
			other.setSpawner(other.spawner.withPowered(powered));
		}
		if (edge == SpawnerRule.Edge.OPEN && !(holdsSpawnersPortal() && top == spawner.plane().top())) {
			PortalColour opened = spawner.choice().colour();
			PortalNetwork.of(server).openAt(server, spawner.key(), opened, worldPosition, spawner.plane(), other.worldPosition,
					other.spawner.plane());
			server.playSound(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
					opened == PortalColour.BLUE ? PortalGunSounds.OPEN_BLUE : PortalGunSounds.OPEN_ORANGE, SoundSource.BLOCKS,
					PortalGunSounds.VOLUME_OPEN, 1.0F);
		} else if (edge == SpawnerRule.Edge.CLOSE && holdsSpawnersPortal()) {
			PortalNetwork.of(server).close(server, worldPosition);
		}
	}

	/** Whether the open portal is of the spawner's pair and colour and on its two cells, whoever opened it. */
	private boolean holdsSpawnersPortal() {
		return hasData() && key().equals(spawner.key()) && colour == spawner.choice().colour() && spawner.other(worldPosition).equals(pair);
	}

	/** Remembers an entity that came out of this cell rising, until it stops rising. */
	void remember(Entity entity) {
		if (!rising.contains(entity)) {
			rising.add(entity);
		}
	}

	/** The entities that came out of this cell and still rise, for {@link PortalTravel#settle}. */
	List<Entity> rising() {
		return rising;
	}

	/** Whether {@code entity} came out of this cell and is still remembered as rising. */
	public boolean remembers(Entity entity) {
		return rising.contains(entity);
	}

	/** The top cell of a spawner drops its item however it is removed; an unmarked one drops nothing. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level instanceof ServerLevel && spawner != null && spawner.plane().top()) {
			Block.popResource(level, pos, new ItemStack(PortalGun.PORTAL_SPAWNER));
		}
	}

	private void changed() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		channel = input.getString(CHANNEL).map(PortalBlockEntity::channelOf).orElse(null);
		player = input.getStringOr(PLAYER, "");
		colour = input.getString(COLOUR).map(PortalBlockEntity::colourOf).orElse(null);
		set = input.getIntOr(SET, 0);
		type = input.getIntOr(TYPE, 0);
		top = input.getBooleanOr(TOP, false);
		pair = input.read(PAIR, BlockPos.CODEC).orElse(null);
		linked = input.getBooleanOr(LINKED, false);
		moonLink = input.getBooleanOr(MOON_LINK, false);
		spawner = input.getBooleanOr(SPAWNER, false) ? readSpawner(input) : null;
	}

	private static Spawner readSpawner(ValueInput input) {
		PortalColour colour = input.getString(SPAWNER_COLOUR).map(PortalBlockEntity::colourOf).orElse(SpawnerRule.DEFAULT_CHOICE.colour());
		PortalChannel channel = input.getString(SPAWNER_CHANNEL).map(PortalBlockEntity::channelOf).orElse(SpawnerRule.DEFAULT_CHOICE.channel());
		return new Spawner(
				new PortalPlane(input.getIntOr(SPAWNER_SET, 0), input.getIntOr(SPAWNER_TYPE, 0), input.getBooleanOr(SPAWNER_TOP, false)),
				new SpawnerRule.Choice(colour, channel), input.getStringOr(SPAWNER_PLAYER, ""),
				input.getBooleanOr(SPAWNER_CLOSE, SpawnerRule.DEFAULT_CLOSE_WHEN_CUT), input.getBooleanOr(POWERED, false));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (spawner != null) {
			output.putBoolean(SPAWNER, true);
			output.putString(SPAWNER_COLOUR, spawner.choice().colour().serialName());
			output.putString(SPAWNER_CHANNEL, spawner.choice().channel().serialName());
			output.putString(SPAWNER_PLAYER, spawner.player());
			output.putInt(SPAWNER_SET, spawner.plane().set());
			output.putInt(SPAWNER_TYPE, spawner.plane().type());
			output.putBoolean(SPAWNER_TOP, spawner.plane().top());
			output.putBoolean(SPAWNER_CLOSE, spawner.closeWhenCut());
			output.putBoolean(POWERED, spawner.powered());
		}
		if (pair != null) {
			output.store(PAIR, BlockPos.CODEC, pair);
		}
		if (!hasData()) {
			return;
		}
		output.putString(CHANNEL, channel.serialName());
		output.putString(PLAYER, player);
		output.putString(COLOUR, colour.serialName());
		output.putInt(SET, set);
		output.putInt(TYPE, type);
		output.putBoolean(TOP, top);
		output.putBoolean(LINKED, linked);
		if (moonLink) {
			output.putBoolean(MOON_LINK, true);
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The client gets every saved field: the renderer needs them all. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	/** The channel of {@code name}, or null for an unknown name. */
	static @Nullable PortalChannel channelOf(String name) {
		for (PortalChannel value : PortalChannel.values()) {
			if (value.serialName().equals(name)) {
				return value;
			}
		}
		return null;
	}

	/** The colour of {@code name}, or null for an unknown name. */
	static @Nullable PortalColour colourOf(String name) {
		for (PortalColour value : PortalColour.values()) {
			if (value.serialName().equals(name)) {
				return value;
			}
		}
		return null;
	}
}
