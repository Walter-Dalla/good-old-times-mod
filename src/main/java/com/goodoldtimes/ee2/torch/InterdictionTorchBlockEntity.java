package com.goodoldtimes.ee2.torch;

import com.goodoldtimes.ee2.Ee2Torch;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Makes a torch push every tick and counts the ticks its redstone signal still gives; the original shared one count among all torches. */
public class InterdictionTorchBlockEntity extends BlockEntity {
	private static final String POWERED_TAG = "powered_ticks";

	private int poweredTicks;

	public InterdictionTorchBlockEntity(BlockPos pos, BlockState state) {
		super(Ee2Torch.INTERDICTION_TORCH_BLOCK_ENTITY, pos, state);
	}

	void tick(ServerLevel level) {
		int pushes = InterdictionRule.pushes(poweredTicks);
		if (poweredTicks > 0) {
			poweredTicks--;
			setChanged();
		}
		push(level, pushes);
	}

	/** A neighbour changed while the torch has a redstone signal. */
	void powered(ServerLevel level) {
		push(level, InterdictionRule.NOTICE_PUSHES);
		poweredTicks = InterdictionRule.POWERED_TICKS;
		setChanged();
	}

	private void push(ServerLevel level, int times) {
		for (int i = 0; i < times; i++) {
			Interdiction.push(level, worldPosition, InterdictionRule.TORCH_REACH);
		}
	}

	/** How many ticks with one push more the last signal still gives. */
	public int poweredTicks() {
		return poweredTicks;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		poweredTicks = input.getIntOr(POWERED_TAG, 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(POWERED_TAG, poweredTicks);
	}
}
