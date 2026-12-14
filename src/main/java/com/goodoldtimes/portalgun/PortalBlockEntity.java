package com.goodoldtimes.portalgun;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.PortalPlane;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * One cell of an open portal ({@code docs/modpack/portal-gun-portais.md}): which pair and colour it
 * belongs to, its plane, where the other cell is and whether the portal has a link. Saved with the
 * world and sent to the client for the renderer. {@link PortalNetwork} is the only writer.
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

	private @Nullable PortalChannel channel;
	private String player = "";
	private @Nullable PortalColour colour;
	private int set;
	private int type;
	private boolean top;
	private @Nullable BlockPos pair;
	private boolean linked;
	/** Entities that came out of this cell still rising; not saved, not sent to the client. */
	private final List<Entity> rising = new ArrayList<>();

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
		changed();
	}

	/** Whether the cell was set up; a portal block without data removes itself. */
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

	/** The other cell of the same portal, or null before setup. */
	public @Nullable BlockPos pair() {
		return pair;
	}

	/** Whether the portal of this cell is linked to the portal of the other colour. */
	public boolean linked() {
		return linked;
	}

	/** Marks the cell linked or not and sends that to the client when it changes. */
	public void setLinked(boolean linked) {
		if (this.linked != linked) {
			this.linked = linked;
			changed();
		}
	}

	/**
	 * Server ticker: a portal block that never got its data (placed by a command) goes away; a cell
	 * with data sends on the entities that pass through it ({@link PortalTravel#tick}), then clears
	 * the fall of those that came out of it and stopped rising ({@link PortalTravel#settle}).
	 */
	public static void serverTick(Level level, BlockPos pos, BlockState state, PortalBlockEntity portal) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		if (!portal.hasData()) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			return;
		}
		PortalTravel.tick(server, pos, portal);
		PortalTravel.settle(portal);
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
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (!hasData()) {
			return;
		}
		output.putString(CHANNEL, channel.serialName());
		output.putString(PLAYER, player);
		output.putString(COLOUR, colour.serialName());
		output.putInt(SET, set);
		output.putInt(TYPE, type);
		output.putBoolean(TOP, top);
		output.store(PAIR, BlockPos.CODEC, pair);
		output.putBoolean(LINKED, linked);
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
