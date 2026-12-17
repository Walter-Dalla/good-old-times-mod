package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.PelletRule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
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

	/** One tick of a launcher, on the server: {@link PelletRule#launcher} decides, this does it. */
	static void launcherTick(Level level, BlockPos pos, BlockState state, PelletDeviceBlockEntity device) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		PelletRule.LauncherStep step = PelletRule.launcher(device.launcher, level.hasNeighborSignal(pos));
		device.setLauncher(step.next());
		if (step.charges()) {
			level.playSound(null, pos, PortalGunSounds.PELLET_LAUNCH, SoundSource.BLOCKS, PortalGunSounds.VOLUME_PELLET_LAUNCH, 1.0F);
		}
		if (step.releases()) {
			PelletEntity.launch(server, pos, state.getValue(FaceDeviceBlock.FACING), pos);
		}
	}

	/** A pellet of this launcher ended other than in a catcher: the launcher waits, then fires again if it has a signal. */
	void pelletEnded() {
		if (!isCatcher()) {
			setLauncher(launcher.pelletEnded());
		}
	}

	/** The catcher takes a pellet that came from {@code launcher}, and turns on. */
	void take(ServerLevel level, @Nullable BlockPos launcher) {
		holding = true;
		origin = launcher;
		setChanged();
		FaceDeviceBlock.setActive(level, worldPosition, getBlockState(), true);
	}

	/** The catcher puts its pellet back in flight, still of the launcher it came from, and turns off. */
	void release(ServerLevel level) {
		PelletEntity.launch(level, worldPosition, getBlockState().getValue(FaceDeviceBlock.FACING), origin);
		holding = false;
		origin = null;
		setChanged();
		FaceDeviceBlock.setActive(level, worldPosition, getBlockState(), false);
	}

	/** A launcher's state. */
	public PelletRule.Launcher launcher() {
		return launcher;
	}

	private void setLauncher(PelletRule.Launcher next) {
		if (!next.equals(launcher)) {
			launcher = next;
			setChanged();
		}
	}

	private boolean isCatcher() {
		return getBlockState().getBlock() instanceof PelletDeviceBlock device && device.kind() == PelletDeviceBlock.Kind.CATCHER;
	}

	/** Whatever removes the device, it drops its item. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			RemovalDrop.drop(level, pos, state.getBlock());
		}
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
