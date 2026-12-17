package com.goodoldtimes.portalgun;

import com.goodoldtimes.portalgun.rule.BeamRule;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The state of a heat beam device, saved with the world: whether an emitter had a signal, and how long
 * a receiver or a sensor stays lit ({@link BeamRule.Receiver}).
 */
public class HeatBeamBlockEntity extends BlockEntity {
	private static final String ACTIVE = "active";
	private static final String POWERED = "powered";
	private static final String TIMEOUT = "timeout";

	/** Whether the emitter had a signal on its last tick. */
	private boolean powered;
	/** The state of a receiver or a sensor; off in an emitter. */
	private BeamRule.Receiver receiver = BeamRule.Receiver.OFF;

	public HeatBeamBlockEntity(BlockPos pos, BlockState state) {
		super(PortalGunEnergy.HEAT_BEAM_DEVICE, pos, state);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		powered = input.getBooleanOr(POWERED, false);
		receiver = new BeamRule.Receiver(input.getBooleanOr(ACTIVE, false), input.getIntOr(TIMEOUT, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean(ACTIVE, receiver.active());
		output.putBoolean(POWERED, powered);
		output.putInt(TIMEOUT, receiver.timeout());
	}
}
