package com.goodoldtimes.ee2.element;

/** How the second mode of the Swiftwolf's Rending Gale moves what is near ({@code docs/modpack/equivalent-exchange-2-elementos.md}, Vendaval). Pure. */
public final class PushRule {
	/** Farther than this from the middle, nothing moves. */
	private static final double RANGE = 6.0;
	private static final double SPEED = 0.12;
	private static final double STRENGTH = 0.02F * RANGE * RANGE * RANGE;

	private PushRule() {
	}

	/** The speed added in one turn, in blocks a tick. */
	public record Push(double x, double y, double z) {
		public static final Push NONE = new Push(0.0, 0.0, 0.0);
	}

	/**
	 * What pushes a target that is this far from the middle. To the sides only the direction counts; well above the middle
	 * and well below it, the push is upwards alike.
	 */
	public static Push push(double x, double y, double z) {
		double square = x * x + y * y + z * z;
		double fourth = square * square;
		if (fourth == 0.0 || fourth > RANGE * RANGE * RANGE * RANGE) {
			return Push.NONE;
		}
		double up = y * STRENGTH / fourth;
		return new Push(Math.signum(x) * SPEED, up > 0.2 || up < -0.1 ? SPEED : up, Math.signum(z) * SPEED);
	}
}
