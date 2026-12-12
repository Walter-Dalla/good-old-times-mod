package com.goodoldtimes.buildcraft.energy;

import java.util.function.IntConsumer;

/** The redstone engine: gains 1 energy every 20 world ticks while powered; no fuel. */
public final class RedstoneEngineRule extends EngineRule {
	public RedstoneEngineRule(IntConsumer explode) {
		super(explode);
	}

	@Override
	public int maxEnergy() {
		return 1000;
	}

	@Override
	public int maxExtracted() {
		return 1;
	}

	@Override
	public int maxReceived() {
		return 50;
	}

	@Override
	public int explosionRange() {
		return 1;
	}

	@Override
	protected float pistonSpeed(EnergyStage stage) {
		return switch (stage) {
			case BLUE -> 0.01F;
			case GREEN -> 0.02F;
			case YELLOW -> 0.04F;
			case RED -> 0.08F;
			case EXPLOSION -> 0.0F;
		};
	}

	/** The common loss, then the gain: direct, so it neither explodes nor caps. */
	@Override
	protected void update(boolean powered, long worldTime) {
		super.update(powered, worldTime);
		if (powered && worldTime % 20 == 0) {
			energy++;
		}
	}

	@Override
	public boolean burning() {
		return powered();
	}

	@Override
	protected void burn(boolean powered) {
	}
}
