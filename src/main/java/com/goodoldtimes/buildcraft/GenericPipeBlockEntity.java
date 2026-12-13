package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a {@link GenericPipeBlock} talks to: the block calls the hooks below and each kind of
 * transport fills them, so that the behaviour lives here and not in the block. Every hook does
 * nothing by default.
 * <p>
 * The kinds with an MJ store ({@link PipeKind#newBuffer()}) save it under {@code mj}. The client
 * gets the update tag when {@link #sync()} is called.
 */
public abstract class GenericPipeBlockEntity extends BlockEntity {
	private static final String MJ_TAG = FactoryMachine.MJ_TAG;

	private final PipeKind kind;
	private final @Nullable MjBuffer buffer;

	protected GenericPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		if (!(state.getBlock() instanceof GenericPipeBlock block)) {
			throw new IllegalArgumentException("a pipe block entity on " + state);
		}
		this.kind = block.kind();
		this.buffer = kind.newBuffer();
	}

	public PipeKind kind() {
		return kind;
	}

	/** The MJ store of the kinds that have one, else null. */
	public @Nullable MjBuffer buffer() {
		return buffer;
	}

	/** Called by the block's ticker on the server, every tick. */
	public void serverTick() {
	}

	/** Called by the block's ticker on the client, every tick. */
	public void clientTick() {
	}

	/** Called when a neighbouring block or the redstone signal changes. */
	public void neighbourChanged() {
	}

	/** Called on the server for an entity inside the block's space (touching the pipe). */
	public void entityInside(Entity entity) {
	}

	/** Called on a click with the wrench (server side); answers whether it did something. */
	public boolean wrenched() {
		return false;
	}

	/** Called on a click with no wrench; {@link InteractionResult#PASS} lets the click go on. */
	public InteractionResult opened(Player player) {
		return InteractionResult.PASS;
	}

	/** Called when the block is removed, to spill what the pipe holds. */
	public void dropContents() {
	}

	/** What the MJ lookup finds on this pipe, on every face; null = the pipe takes no MJ. */
	public @Nullable MjReceiver mjReceiver() {
		return null;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		dropContents();
	}

	/** Sends the update tag to the clients watching the pipe. */
	protected void sync() {
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		if (buffer != null) {
			buffer.setStored(input.getFloatOr(MJ_TAG, 0.0F));
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (buffer != null) {
			output.putFloat(MJ_TAG, buffer.stored());
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The saved data; a transport that sends the client less or more overrides it. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
