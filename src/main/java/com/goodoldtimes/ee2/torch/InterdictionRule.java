package com.goodoldtimes.ee2.torch;

import org.jspecify.annotations.Nullable;

/**
 * How hard the interdiction torch pushes and how often. Every distance is counted from the lowest corner of the block,
 * not from its middle, as in the original.
 */
public final class InterdictionRule {
	/** The torch looks for what to push this far from its corner on each axis. */
	public static final double TORCH_REACH = 5.0;
	/** The same for a pedestal that holds the torch. */
	public static final double PEDESTAL_REACH = 9.0;
	/** Pushes at once when a neighbour of a powered torch changes. */
	public static final int NOTICE_PUSHES = 3;
	/** Ticks with one push more after that. */
	public static final int POWERED_TICKS = 16;

	/** Nothing farther than this is pushed, however far the torch or the pedestal looks. */
	private static final double MAX_DISTANCE = 6.0;
	/** A float in the original. */
	private static final float STRENGTH = 0.02F;
	private static final double SIDEWAYS = 0.22;
	private static final double UPWARDS = 0.12000000000000001;
	private static final double HIGH = 0.2;
	private static final double LOW = -0.1;

	/** A speed to add, in blocks per tick. */
	public record Push(double x, double y, double z) {
	}

	private InterdictionRule() {
	}

	/**
	 * What one push adds to the speed of something at this offset from the corner of the block, or null out of reach.
	 * Sideways it is always the same speed, away from the corner. Up and down it fades with the distance, except that a
	 * strong push, downwards too, becomes a fixed one upwards. Exactly on the corner the original divides by zero and
	 * spoils the speed; here nothing is pushed.
	 */
	public static @Nullable Push push(double x, double y, double z) {
		double square = x * x + y * y + z * z;
		double fourth = square * square;
		if (fourth == 0.0 || fourth > MAX_DISTANCE * MAX_DISTANCE * MAX_DISTANCE * MAX_DISTANCE) {
			return null;
		}
		double up = y * STRENGTH / fourth * (MAX_DISTANCE * MAX_DISTANCE * MAX_DISTANCE);
		return new Push(Math.signum(x) * SIDEWAYS, up > HIGH || up < LOW ? UPWARDS : up, Math.signum(z) * SIDEWAYS);
	}

	/** Pushes of a torch in a tick, {@code powered} being how many ticks of the redstone signal it still has. */
	public static int pushes(int powered) {
		return powered > 0 ? 2 : 1;
	}
}
