package com.goodoldtimes.buildcraft.silicon;

/**
 * The mean of the last {@link #TICKS} power values of an energy laser, one a tick, which picks the
 * beam's texture. The ring starts full of zeros and the sum is always divided by its whole length,
 * so a new beam starts weak and takes {@link #TICKS} ticks to show its full power.
 */
public final class PowerAverage {
	public static final int TICKS = 100;

	private final float[] values = new float[TICKS];
	private int next;
	private float sum;
	private boolean started;
	private long last;

	/** Puts the value of one tick in the place of the oldest. */
	public void push(float value) {
		sum -= values[next];
		sum += value;
		values[next] = value;
		next = (next + 1) % TICKS;
	}

	/**
	 * Pushes {@code value} once for each tick since the last call, so that calls more frequent than
	 * ticks, or less, still count one value a tick. The first call pushes one; a clock that went
	 * back pushes none.
	 */
	public void advance(long tick, float value) {
		long passed = started ? Math.clamp(tick - last, 0, TICKS) : 1;
		started = true;
		last = tick;
		for (long i = 0; i < passed; i++) {
			push(value);
		}
	}

	public float mean() {
		return sum / TICKS;
	}
}
