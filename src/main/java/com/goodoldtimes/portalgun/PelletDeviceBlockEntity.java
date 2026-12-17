package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.PelletRule;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The state of a pellet launcher ({@link PelletRule.Launcher}) or of a catcher (whether it holds a
 * pellet, and which launcher that pellet came from), saved with the world.
 */
public class PelletDeviceBlockEntity extends BlockEntity {
	private static final String ACTIVE = "active";
	private static final String ACTIVE_TIME = "active_time";
	private static final String RELEASE_TIMER = "release_timer";
	private static final String POWERED = "powered";
	private static final String ORIGIN = "origin";

	/** A launcher's state; idle in a catcher. */
	private PelletRule.Launcher launcher = PelletRule.Launcher.IDLE;
	/** Whether a catcher holds a pellet; false in a launcher. */
	private boolean holding;
	/** The launcher of the pellet a catcher holds. */
	private @Nullable BlockPos origin;

	public PelletDeviceBlockEntity(BlockPos pos, BlockState state) {
		super(PortalGunEnergy.PELLET_DEVICE, pos, state);
	}

	private boolean isCatcher() {
		return getBlockState().getBlock() instanceof PelletDeviceBlock device && device.kind() == PelletDeviceBlock.Kind.CATCHER;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		boolean active = input.getBooleanOr(ACTIVE, false);
		holding = active && isCatcher();
		launcher = new PelletRule.Launcher(active && !isCatcher(), input.getIntOr(ACTIVE_TIME, 0), input.getIntOr(RELEASE_TIMER, 0),
				input.getBooleanOr(POWERED, false));
		origin = input.read(ORIGIN, BlockPos.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean(ACTIVE, holding || launcher.launching());
		output.putInt(ACTIVE_TIME, launcher.timer());
		output.putInt(RELEASE_TIMER, launcher.refire());
		output.putBoolean(POWERED, launcher.powered());
		output.storeNullable(ORIGIN, BlockPos.CODEC, origin);
	}
}
