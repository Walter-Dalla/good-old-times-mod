package com.goodoldtimes.buildcraft.energy;

/** What the combustion engine burns: MJ per burn tick and the burning time of one bucket. */
public enum EngineFuel {
	LAVA(1, 20000),
	OIL(2, 10000),
	FUEL(5, 50000);

	private final int perTick;
	private final int totalBurningTime;

	EngineFuel(int perTick, int totalBurningTime) {
		this.perTick = perTick;
		this.totalBurningTime = totalBurningTime;
	}

	/** MJ added (and heat gained) per burn tick. */
	public int perTick() {
		return perTick;
	}

	/** Burn ticks of one bucket (1000 units); one unit burns a thousandth of it. */
	public int totalBurningTime() {
		return totalBurningTime;
	}
}
