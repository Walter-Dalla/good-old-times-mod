package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.logic.GateKind;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

/** A block with a logic gate, and the thin cover that may share it. */
public class GateBlockEntity extends MicroHostBlockEntity implements GatePayloads.Target {
	/** Where {@link MicroHostBlockEntity} saves the core. */
	private static final String CORE = "core";

	/** The kind of the gate being read; null when there is none, or none that this version knows. */
	private @Nullable GateKind reading;

	public GateBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerLogic.GATE_ENTITY, pos, state);
	}

	/** A core has one kind for good: another kind, which the client gets when a gate takes the place of one, is another core. */
	@Override
	protected void loadAdditional(ValueInput input) {
		String kind = input.child(CORE).map(core -> core.getStringOr(GateCore.KIND, "")).orElse(null);
		reading = kind == null ? null : GateKind.byId(kind);
		if (kind != null && reading == null) {
			GoodOldTimes.LOGGER.warn("RedPower gate at {}: skipped the saved kind={}", getBlockPos(), kind);
		}
		HostCore replaced = reading != null && core() instanceof GateCore gate && gate.gateKind() != reading ? releaseCore() : null;
		super.loadAdditional(input);
		if (replaced != null && level != null && !level.isClientSide()) {
			// A command wrote over a gate that is in the level: what the old one fed works its strength out again.
			replaced.removed();
		}
	}

	@Override
	protected @Nullable HostCore newCore() {
		return reading == null ? null : GateCore.of(reading, 0, 0);
	}

	/** Who sneaks chooses the configuration by the cover too, which hides the plate ({@code ItemScrewdriver.java:27-72}). */
	private @Nullable GateCore configuredBy(int part, boolean sneaking) {
		return sneaking && coverAt(part) != null && core() instanceof GateCore gate ? gate : null;
	}

	@Override
	public int maxRotation(int part, boolean sneaking) {
		GateCore gate = configuredBy(part, sneaking);
		return gate == null ? super.maxRotation(part, sneaking) : gate.maxRotation(gate.face(), true);
	}

	@Override
	public int rotation(int part, boolean sneaking) {
		GateCore gate = configuredBy(part, sneaking);
		return gate == null ? super.rotation(part, sneaking) : gate.rotation(gate.face(), true);
	}

	@Override
	public void rotate(int part, boolean sneaking, int rotation) {
		GateCore gate = configuredBy(part, sneaking);
		super.rotate(gate == null ? part : gate.face(), sneaking, rotation);
	}

	@Override
	public int[] settings() {
		return core() instanceof GateCore gate ? gate.settings() : new int[0];
	}

	@Override
	public void settings(int[] values) {
		if (core() instanceof GateCore gate) {
			gate.settings(values);
		}
	}
}
