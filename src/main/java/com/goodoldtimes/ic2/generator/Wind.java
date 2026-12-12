package com.goodoldtimes.ic2.generator;

import java.util.function.IntUnaryOperator;

/** The wind strength, one for the whole server: a random walk updated every 128 ticks. */
public final class Wind {
	/** Server ticks between two updates. */
	public static final int UPDATE_PERIOD = 128;

	private final IntUnaryOperator roll;
	private int strength;
	private int ticker;

	/**
	 * @param roll given a bound, a random value from 0 to bound − 1 (the world side passes its
	 *             random source)
	 */
	public Wind(IntUnaryOperator roll) {
		this.roll = roll;
		this.strength = 10 + roll.applyAsInt(10);
	}

	public int strength() {
		return strength;
	}

	public void setStrength(int strength) {
		this.strength = strength;
	}

	/** One server tick: updates on the first tick and then every 128 ticks. */
	public void tick() {
		if (ticker % UPDATE_PERIOD == 0) {
			update();
		}
		ticker++;
	}

	/**
	 * One step of the walk. The chance to rise is 10 in 100, less one per unit above 20; the chance
	 * to fall is 10 in 100, less one per unit below 10; the rise is tried first, the fall only when
	 * it did not rise. A roll of 0 … 99 at or below the chance succeeds.
	 */
	public void update() {
		int upChance = 10;
		int downChance = 10;
		if (strength > 20) {
			upChance -= strength - 20;
		}
		if (strength < 10) {
			downChance -= 10 - strength;
		}
		if (roll.applyAsInt(100) <= upChance) {
			strength++;
		} else if (roll.applyAsInt(100) <= downChance) {
			strength--;
		}
	}
}
