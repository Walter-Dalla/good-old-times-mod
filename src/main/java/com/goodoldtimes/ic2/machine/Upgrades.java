package com.goodoldtimes.ic2.machine;

/**
 * The upgrades in a machine's four upgrade slots, counted by type. Overclockers count up to 32 and
 * transformers up to 10; a larger count is cut to the limit.
 */
public record Upgrades(int overclockers, int transformers, int storages) {
	public static final Upgrades NONE = new Upgrades(0, 0, 0);
	public static final int MAX_OVERCLOCKERS = 32;
	public static final int MAX_TRANSFORMERS = 10;
	public static final int STORAGE_PER_UPGRADE = 10000;

	public Upgrades {
		overclockers = Math.clamp(overclockers, 0, MAX_OVERCLOCKERS);
		transformers = Math.clamp(transformers, 0, MAX_TRANSFORMERS);
		storages = Math.max(0, storages);
	}

	/** EU per tick: base × 1.6 per overclocker, cut to an int. */
	public int energyPerTick(int base) {
		return (int) (base * Math.pow(1.6, overclockers));
	}

	/** Ticks of an operation: base × 0.7 per overclocker, rounded to the nearest, at least 1. */
	public int ticks(int base) {
		return Math.max(1, (int) Math.round(base * Math.pow(0.7, overclockers)));
	}

	/** Largest packet: base × 4 per transformer upgrade. */
	public int maxInput(int base) {
		return base * (int) Math.pow(4.0, transformers);
	}

	/** EU added to the machine's ceiling. */
	public int extraStorage() {
		return storages * STORAGE_PER_UPGRADE;
	}

	/** Voltage tier the machine takes from an electric item: transformers + 1. */
	public int tier() {
		return transformers + 1;
	}
}
