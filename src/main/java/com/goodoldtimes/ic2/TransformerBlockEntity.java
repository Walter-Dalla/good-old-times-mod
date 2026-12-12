package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.energy.EuSource;
import com.goodoldtimes.ic2.energy.TransformerBuffer;
import com.goodoldtimes.ic2.energy.TransformerTier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The energy of a transformer. A source and a sink of the EU network: stepping down it accepts
 * only through its facing and emits through the other five faces; stepping up, the other way
 * round. Saves {@code energy}; the mode comes back from the redstone around it on the next tick.
 */
public class TransformerBlockEntity extends BlockEntity implements EuSource, EuSink {
	private static final String ENERGY_TAG = "energy";

	private final TransformerBuffer buffer;

	public TransformerBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2.EU_TRANSFORMER, pos, state);
		TransformerTier tier = state.getBlock() instanceof TransformerBlock block ? block.tier() : TransformerTier.LV;
		this.buffer = new TransformerBuffer(tier, this::explode);
	}

	public TransformerBuffer buffer() {
		return buffer;
	}

	private void explode() {
		if (!isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.explodeMachine(serverLevel, worldPosition);
		}
	}

	private EuSide facing() {
		return Ic2Energy.euSide(getBlockState().getValue(TransformerBlock.FACING));
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return (side == facing()) == buffer.steppingUp();
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return (side == facing()) != buffer.steppingUp();
	}

	@Override
	public int maxOutput() {
		return buffer.maxOutput();
	}

	@Override
	public boolean demands() {
		return buffer.demands();
	}

	@Override
	public int inject(EuSide from, int amount) {
		int before = buffer.energy();
		int rest = buffer.inject(amount);
		if (!isRemoved() && buffer.energy() != before) {
			setChanged();
		}
		return rest;
	}

	/**
	 * Server ticker: any powered neighbour switches the transformer to stepping up, which changes
	 * its links, so the network forgets and finds it again; then it sends its packets.
	 */
	public static void serverTick(Level level, BlockPos pos, BlockState state, TransformerBlockEntity transformer) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		boolean powered = level.hasNeighborSignal(pos);
		if (powered != transformer.buffer.steppingUp()) {
			Ic2Energy.nodeRemoved(serverLevel, pos);
			transformer.buffer.setSteppingUp(powered);
			Ic2Energy.nodeAdded(serverLevel, pos);
		}
		BlockState current = transformer.getBlockState();
		if (current.getValue(TransformerBlock.ACTIVE) != transformer.buffer.steppingUp()) {
			level.setBlock(pos, current.setValue(TransformerBlock.ACTIVE, transformer.buffer.steppingUp()), Block.UPDATE_ALL);
		}
		int before = transformer.buffer.energy();
		transformer.buffer.tick(amount -> Ic2Energy.network(serverLevel).emit(Ic2Energy.euPos(pos), amount));
		if (!transformer.isRemoved() && transformer.buffer.energy() != before) {
			transformer.setChanged();
		}
	}

	/**
	 * A new facing on a standing block changes which neighbours it is linked to. The game marks
	 * this method deprecated for callers; the chunk calls it on every state change of the block.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		boolean turned = getBlockState().getValue(TransformerBlock.FACING) != state.getValue(TransformerBlock.FACING);
		super.setBlockState(state);
		if (turned && !isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.nodeRemoved(serverLevel, worldPosition);
			Ic2Energy.nodeAdded(serverLevel, worldPosition);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		buffer.setEnergy(input.getIntOr(ENERGY_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(ENERGY_TAG, buffer.energy());
	}
}
