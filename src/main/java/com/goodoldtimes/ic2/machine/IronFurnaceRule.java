package com.goodoldtimes.ic2.machine;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/** The iron furnace: burns fuel like the game's furnace and smelts in 160 ticks, no EU. */
public final class IronFurnaceRule {
	/** Ticks of one operation. */
	public static final int TICKS = 160;
	/** Burn ticks of a lava bucket; every other fuel burns for the game's burn time. */
	public static final int LAVA_BUCKET_FUEL = 2000;

	private int fuel;
	private int maxFuel;
	private int progress;

	public int fuel() {
		return fuel;
	}

	public void setFuel(int fuel) {
		this.fuel = Math.max(0, fuel);
	}

	/** Burn ticks of the fuel item last consumed (for the flame gauge). */
	public int maxFuel() {
		return maxFuel;
	}

	public void setMaxFuel(int maxFuel) {
		this.maxFuel = Math.max(0, maxFuel);
	}

	public int progress() {
		return progress;
	}

	public void setProgress(int progress) {
		this.progress = Math.max(0, progress);
	}

	/** Whether fuel is burning. */
	public boolean burning() {
		return fuel > 0;
	}

	/**
	 * One game tick.
	 *
	 * @param canWork  there is an input with a smelting result and the output has room
	 * @param nextFuel consumes one fuel item from the fuel slot and returns its burn ticks, 0 for none
	 * @param finish   ends an operation: consumes the input and puts the result in the output
	 * @return whether the furnace burns after this tick
	 */
	public boolean tick(BooleanSupplier canWork, IntSupplier nextFuel, Runnable finish) {
		if (fuel <= 0 && canWork.getAsBoolean()) {
			fuel = maxFuel = Math.max(0, nextFuel.getAsInt());
		}
		if (burning() && canWork.getAsBoolean()) {
			progress++;
			if (progress >= TICKS) {
				progress = 0;
				finish.run();
			}
		} else {
			progress = 0;
		}
		if (fuel > 0) {
			fuel--;
		}
		return burning();
	}
}
