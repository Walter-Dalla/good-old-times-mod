package com.goodoldtimes.redpower.logic;

/**
 * The one pending tick of a gate, a time of the gate clock or {@link #NONE}. No Minecraft class. The scheduled ticks of
 * the game are not used: there, a later request never gives way to an earlier one.
 *
 * <p>Once per server tick a gate brings its pending time through {@link #capped}; when it is {@link #due}, it forgets
 * the time and only then acts, so that what it does may ask for the next tick.
 */
public final class GateSchedule {
	public static final long NONE = -1;
	/** No tick is further ahead than this, or a clock set back would leave the gate waiting. */
	public static final int FURTHEST = 1200;

	private GateSchedule() {
	}

	/** The pending time after a request for a tick {@code delay} from now: the earlier of the two. */
	public static long request(long pending, long now, int delay) {
		long asked = now + delay;
		return pending < 0 ? asked : Math.min(pending, asked);
	}

	/** The pending time, brought to {@link #FURTHEST} from now when it is further ahead. */
	public static long capped(long pending, long now) {
		return Math.min(pending, now + FURTHEST);
	}

	/** Whether the pending tick is to run now, on time or late. */
	public static boolean due(long pending, long now) {
		return pending >= 0 && pending <= now;
	}
}
