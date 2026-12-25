package com.goodoldtimes.redpower.logic;

/**
 * What a gate's screen may set, and its bounds. The settings of a gate are an array: one value, the interval in ticks,
 * for the timer, the sequencer and the state cell; three for the counter, in the order {@link #MAXIMUM}, {@link #UP},
 * {@link #DOWN}. A gate of any other kind has no screen and an empty array.
 *
 * <p>The original kept these bounds in the screen alone, each only from below: the interval at 4 or more
 * ({@code eloraam/logic/GuiTimer.java:92-94}), the maximum of the counter at 1 or more
 * ({@code eloraam/logic/GuiCounter.java:79-81}) and so what it counts up by (99-101) and down by (119-121). Its
 * server took any number ({@code eloraam/logic/ContainerCounter.java:79-101}).
 */
public final class GateSettings {
	/** How many values a gate with an interval has, and the counter. */
	public static final int INTERVAL_VALUES = 1;
	public static final int COUNTER_VALUES = 3;

	/** Places of the counter's values. */
	public static final int MAXIMUM = 0;
	public static final int UP = 1;
	public static final int DOWN = 2;

	/** The shortest interval, in ticks. */
	public static final int SHORTEST_INTERVAL = 4;
	/** The least of each of the counter's values. */
	public static final int LEAST_COUNT = 1;

	private GateSettings() {
	}

	/** Whether an array of this length belongs to a gate that has a screen. */
	public static boolean hasScreen(int length) {
		return length == INTERVAL_VALUES || length == COUNTER_VALUES;
	}

	/** A copy of {@code values} with each one within its bounds. */
	public static int[] bounded(int[] values) {
		int least = values.length == COUNTER_VALUES ? LEAST_COUNT : SHORTEST_INTERVAL;
		int[] bounded = values.clone();
		for (int i = 0; i < bounded.length; i++) {
			bounded[i] = Math.max(least, bounded[i]);
		}
		return bounded;
	}

	/** A copy of {@code values}, within bounds, after a button that adds {@code step} to the value at {@code place}. */
	public static int[] stepped(int[] values, int place, int step) {
		int[] stepped = values.clone();
		stepped[place] = Math.clamp((long) stepped[place] + step, Integer.MIN_VALUE, Integer.MAX_VALUE);
		return bounded(stepped);
	}
}
