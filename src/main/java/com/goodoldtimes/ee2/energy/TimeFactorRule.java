package com.goodoldtimes.ee2.energy;

/** The arithmetic of the time factor, in the original's floats. Pure: no game class. */
public final class TimeFactorRule {
	private static final double STEP = 0.9;

	private TimeFactorRule() {
	}

	/** One more pedestal or watch on the factor. */
	static float step(float factor) {
		return (float) (factor * STEP);
	}

	/** Factor of the watches the players use: 0.9 for each, with no floor. */
	public static float watchFactor(int watches) {
		float factor = 1.0F;
		for (int i = 0; i < watches; i++) {
			factor = step(factor);
		}
		return factor;
	}

	/** How many times faster the machines work: 1 when nothing bends time. */
	public static float reciprocal(float factor) {
		return 1.0F / factor;
	}
}
