package com.goodoldtimes.portalgun.rule;

/**
 * Counts quick hits on a device that no damage kills: enough of them in a row knock it down, and a
 * pause forgets them. Shared by the gun pedestal and the cubes; the count is not saved.
 */
public final class HitCounter {
	private final int hits;
	private final int window;
	private int count;
	private int left;

	/**
	 * @param hits   how many hits knock the device down
	 * @param window ticks after a hit in which the next one still counts with it
	 */
	public HitCounter(int hits, int window) {
		this.hits = hits;
		this.window = window;
	}

	/** Counts a hit and opens the window anew; true from the hit that knocks the device down. */
	public boolean hit() {
		left = window;
		count++;
		return count >= hits;
	}

	/** One tick: when the window runs out, the hits are forgotten. */
	public void tick() {
		if (left > 0) {
			left--;
			if (left == 0) {
				count = 0;
			}
		}
	}
}
