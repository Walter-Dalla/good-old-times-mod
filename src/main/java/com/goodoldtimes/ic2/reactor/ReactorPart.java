package com.goodoldtimes.ic2.reactor;

/**
 * Everything a reactor grid may hold. Any other item is thrown out of the grid by the world
 * side; this enum is the shared vocabulary of the reactor rules.
 */
public enum ReactorPart {
	URANIUM_CELL(10000),
	COOLANT_CELL(10000),
	REACTOR_PLATING(10000),
	HEAT_DISPERSER(10000),
	DEPLETED_ISOTOPE_CELL(10000),
	RE_ENRICHED_URANIUM_CELL(0),
	NEAR_DEPLETED_URANIUM_CELL(0),
	ICE(0),
	WATER_BUCKET(0),
	LAVA_BUCKET(0),
	EMPTY_BUCKET(0);

	private final int maxDamage;

	ReactorPart(int maxDamage) {
		this.maxDamage = maxDamage;
	}

	/** Uses, heat or wear the part holds before one of the stack is lost; 0 = never wears. */
	public int maxDamage() {
		return maxDamage;
	}

	public boolean wears() {
		return maxDamage > 0;
	}
}
