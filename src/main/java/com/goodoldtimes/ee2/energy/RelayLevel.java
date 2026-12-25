package com.goodoldtimes.ee2.energy;

/** The three antimatter relays. */
public enum RelayLevel {
	MK1(8, 4, 64, 100_000, 20, 7),
	MK2(14, 12, 192, 1_000_000, 5, 11),
	MK3(22, 40, 640, 10_000_000, 1, 15);

	private final int slots;
	private final int bonus;
	private final int output;
	private final int maximum;
	private final int burnInterval;
	private final int light;

	RelayLevel(int slots, int bonus, int output, int maximum, int burnInterval, int light) {
		this.slots = slots;
		this.bonus = bonus;
		this.output = output;
		this.maximum = maximum;
		this.burnInterval = burnInterval;
		this.light = light;
	}

	public int slots() {
		return slots;
	}

	/** Scaled EMC a collector adds to each packet for this relay. */
	public int bonus() {
		return bonus;
	}

	/** Scaled EMC sent from the stock per tick. */
	public int output() {
		return output;
	}

	/** The most the relay stores, in EMC, not scaled. */
	public int maximum() {
		return maximum;
	}

	/** Ticks from one burnt item to the next. */
	public int burnInterval() {
		return burnInterval;
	}

	/** Light the block gives. */
	public int light() {
		return light;
	}
}
