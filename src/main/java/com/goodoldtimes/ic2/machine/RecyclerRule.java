package com.goodoldtimes.ic2.machine;

/** What the recycler makes at the end of an operation; the input item is consumed either way. */
public final class RecyclerRule {
	/** One scrap in {@code CHANCE} operations. */
	public static final int CHANCE = 8;

	private RecyclerRule() {
	}

	/**
	 * @param roll        a random number from 0 to {@code CHANCE - 1}
	 * @param blacklisted whether the input item is on the recycler's blacklist
	 * @return whether one scrap goes to the output
	 */
	public static boolean makesScrap(int roll, boolean blacklisted) {
		return roll == 0 && !blacklisted;
	}
}
