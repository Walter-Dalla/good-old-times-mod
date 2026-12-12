package com.goodoldtimes.buildcraft.energy;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** The steam engine: burns furnace fuel, 1 energy per burn tick. */
public final class SteamEngineRule extends EngineRule {
	private final IntSupplier takeFuel;
	private int burnTime;
	private int totalBurnTime;

	/**
	 * @param takeFuel consumes one item of the fuel slot and returns its burn ticks, or 0 when the
	 *                 slot holds no fuel; called only with the burn time at 0 and the engine powered
	 */
	public SteamEngineRule(IntConsumer explode, IntSupplier takeFuel) {
		super(explode);
		this.takeFuel = takeFuel;
	}

	@Override
	public int maxEnergy() {
		return 10000;
	}

	@Override
	public int maxExtracted() {
		return 100;
	}

	@Override
	public int maxReceived() {
		return 200;
	}

	@Override
	public int explosionRange() {
		return 4;
	}

	@Override
	protected float pistonSpeed(EnergyStage stage) {
		return switch (stage) {
			case BLUE -> 0.02F;
			case GREEN -> 0.04F;
			case YELLOW -> 0.08F;
			case RED -> 0.16F;
			case EXPLOSION -> 0.0F;
		};
	}

	@Override
	public boolean burning() {
		return burnTime > 0;
	}

	/** The running fuel burns one tick; then, out of fuel and powered, a new item is taken. */
	@Override
	protected void burn(boolean powered) {
		if (burnTime > 0) {
			burnTime--;
			addEnergy(1);
		}
		if (burnTime == 0 && powered) {
			burnTime = totalBurnTime = takeFuel.getAsInt();
		}
	}

	/** Burn time left against the item's total, times {@code scale}; 0 when the total is 0. */
	public int scaledBurnTime(int scale) {
		if (totalBurnTime == 0) {
			return 0;
		}
		return (int) ((float) burnTime / totalBurnTime * scale);
	}

	public int burnTime() {
		return burnTime;
	}

	public void setBurnTime(int burnTime) {
		this.burnTime = burnTime;
	}

	public int totalBurnTime() {
		return totalBurnTime;
	}

	public void setTotalBurnTime(int totalBurnTime) {
		this.totalBurnTime = totalBurnTime;
	}
}
