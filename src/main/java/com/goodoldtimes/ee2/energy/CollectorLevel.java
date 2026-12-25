package com.goodoldtimes.ee2.energy;

/** The three energy collectors. */
public enum CollectorLevel {
	MK1(11, 1, 800_000, 7),
	MK2(15, 3, 2_400_000, 11),
	MK3(19, 10, 4_800_000, 15);

	private final int slots;
	private final int factor;
	private final int limit;
	private final int light;

	CollectorLevel(int slots, int factor, int limit, int light) {
		this.slots = slots;
		this.factor = factor;
		this.limit = limit;
		this.light = light;
	}

	public int slots() {
		return slots;
	}

	/** Scaled EMC per tick for each step of light. */
	public int factor() {
		return factor;
	}

	/** Scaled EMC past which production that nobody takes is not stored. */
	public int limit() {
		return limit;
	}

	/** Light the block gives. */
	public int light() {
		return light;
	}
}
