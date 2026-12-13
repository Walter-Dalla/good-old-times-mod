package com.goodoldtimes.compactsolars;

/** The three solar arrays: block id, EU per tick with sun (also the largest packet) and charging tier. */
public enum SolarArrayKind {
	LV("lv_solar_array", 8, 1),
	MV("mv_solar_array", 64, 2),
	HV("hv_solar_array", 512, 3);

	private final String id;
	private final int output;
	private final int tier;

	SolarArrayKind(String id, int output, int tier) {
		this.id = id;
		this.output = output;
		this.tier = tier;
	}

	/** Path of the block and item id. */
	public String id() {
		return id;
	}

	/** EU produced per tick while the sun was seen at the last look; the array's largest packet. */
	public int output() {
		return output;
	}

	/** Tier with which the array charges the item in its slot. */
	public int tier() {
		return tier;
	}
}
