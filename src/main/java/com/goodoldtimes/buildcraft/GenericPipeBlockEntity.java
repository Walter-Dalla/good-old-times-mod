package com.goodoldtimes.buildcraft;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a {@link GenericPipeBlock} talks to: the block calls the hooks below and each kind of
 * transport fills them, so that the behaviour lives here and not in the block. Every hook does
 * nothing by default.
 * <p>
 * The kinds with an MJ store ({@link PipeKind#newBuffer()}) save it under {@code mj}. Every pipe
 * has a {@link PipeGate} (its wires and gate), saved beside it. The client gets the update tag when
 * {@link #sync()} is called; the gate's part of it is in every update tag.
 */
public abstract class GenericPipeBlockEntity extends BlockEntity {
	private static final String MJ_TAG = FactoryMachine.MJ_TAG;

	private final PipeKind kind;
	private final @Nullable MjBuffer buffer;
	private final PipeGate gate = new PipeGate(this);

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

	/** The wires and the gate this pipe carries. */
	public PipeGate gate() {
		return gate;
	}

	/** Called by the block's ticker on the server, every tick. */
	public void serverTick() {
	}

	/**
	 * Called by the block's ticker on the server, every tick, after {@link #serverTick()}: the wires
	 * and the gate.
	 */
	public final void gateTick() {
		gate.tick();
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

	/** Called when the block is removed, to spill what the pipe holds; the wires and the gate drop apart from it. */
	public void dropContents() {
	}

	/**
	 * Called on the server each time the pipe's gate resolves, with every action that came out true
	 * (redstone and wires too, which the gate applies itself), in registration order; empty when none
	 * did, and once more, empty, when the pipe no longer has the gate.
	 */
	public void gateActions(List<Statements.Action> active) {
	}

	/** What the MJ lookup finds on this pipe, on every face; null = the pipe takes no MJ. */
	public @Nullable MjReceiver mjReceiver() {
		return null;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		dropContents();
		gate.dropItems();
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
		gate.load(input);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (buffer != null) {
			output.putFloat(MJ_TAG, buffer.stored());
		}
		gate.save(output);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The saved data and the gate's lit wires; a transport that sends the client less or more overrides it. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			saveCustomOnly(output);
			gate.saveForClient(output);
			return output.buildResult();
		}
	}

	/** Writes what the client draws of the wires and the gate; the overrides of {@link #getUpdateTag} call it. */
	protected final void saveGateForClient(ValueOutput output) {
		gate.save(output);
		gate.saveForClient(output);
	}
}
