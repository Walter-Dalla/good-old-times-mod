package com.goodoldtimes.ic2.generator;

/**
 * The lit look of the solar panel, the water mill and the wind mill: decided once every 256
 * ticks, lit when the ticks since the last decision produced more often than not.
 */
public final class ActivityMeter {
	/** Ticks between two decisions. */
	public static final int PERIOD = 256;

	private int ticks;
	private int balance;
	private boolean lit;

	/** @param startPhase 0 … 255, random per block so the generators do not all switch together */
	public ActivityMeter(int startPhase) {
		this.ticks = startPhase;
	}

	/**
	 * One tick, after the generator's tick.
	 *
	 * @param produced whether the generator produced in this tick
	 * @return whether the generator looks lit
	 */
	public boolean tick(boolean produced) {
		if (ticks % PERIOD == 0) {
			lit = balance > 0;
			balance = 0;
		}
		balance += produced ? 1 : -1;
		ticks++;
		return lit;
	}

	public boolean lit() {
		return lit;
	}
}
