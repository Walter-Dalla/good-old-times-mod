package com.goodoldtimes.logisticspipes.logic;

/** How often something may be done: a budget that each use takes one from and that time fills again. */
public final class RateBucket {
	/** Payloads of the order screen a player may send at once. A click sends two at most, so only a client that is not ours runs out. */
	private static final int ORDER_SCREEN_BUDGET = 10;
	/** Ticks until a player may send one payload more. */
	private static final int ORDER_SCREEN_REFILL_TICKS = 1;

	private final int capacity;
	private final int refillTicks;
	private int left;
	/** The tick up to which the passed time is already in {@link #left}. */
	private long countedTo;

	/**
	 * A full budget.
	 *
	 * @param capacity    the most it ever holds
	 * @param refillTicks ticks until one use comes back
	 */
	public RateBucket(int capacity, int refillTicks) {
		this.capacity = capacity;
		this.refillTicks = refillTicks;
		left = capacity;
	}

	/** The full budget of a player who opens an order screen for the first time. */
	public static RateBucket forOrderScreen() {
		return new RateBucket(ORDER_SCREEN_BUDGET, ORDER_SCREEN_REFILL_TICKS);
	}

	/**
	 * Takes one use, if any is left.
	 *
	 * @param tick the time now; when it is before the last one given, nothing comes back for it
	 * @return whether there was one
	 */
	public boolean take(long tick) {
		refill(tick);
		if (left == 0) {
			return false;
		}
		left--;
		return true;
	}

	private void refill(long tick) {
		long refills = Math.max(0, tick - countedTo) / refillTicks;
		if (tick < countedTo || left + refills >= capacity) {
			// The wait for the next one starts now: the clock went back, or there was nothing to wait for.
			countedTo = tick;
		} else {
			countedTo += refills * refillTicks;
		}
		left = (int) Math.min(capacity, left + refills);
	}
}
