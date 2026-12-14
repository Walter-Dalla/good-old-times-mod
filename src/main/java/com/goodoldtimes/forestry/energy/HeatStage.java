package com.goodoldtimes.forestry.energy;

/**
 * How hot a Forestry engine is, from its heat against the kind's maximum heat. The stage sets the
 * piston speed and the colour of the engine's trunk.
 */
public enum HeatStage {
	/** Below a quarter of the maximum heat. */
	COOL(0.03F),
	/** From a quarter to below half. */
	WARMED_UP(0.04F),
	/** From half to below three quarters. */
	OPERATING(0.05F),
	/** From three quarters up to the maximum, included. */
	OVERHEATING(0.06F),
	/** Above the maximum: the piston stops. The engine never explodes. */
	EXPLODING(0.0F);

	private final float pistonSpeed;

	HeatStage(float pistonSpeed) {
		this.pistonSpeed = pistonSpeed;
	}

	/** Progress added per tick to a running stroke at this stage. */
	public float pistonSpeed() {
		return pistonSpeed;
	}

	/** The stage of {@code heat} for an engine whose maximum heat is {@code maxHeat}. */
	public static HeatStage of(int heat, int maxHeat) {
		double scaled = (double) heat / maxHeat;
		if (scaled < 0.25) {
			return COOL;
		} else if (scaled < 0.5) {
			return WARMED_UP;
		} else if (scaled < 0.75) {
			return OPERATING;
		} else if (scaled <= 1.0) {
			return OVERHEATING;
		}
		return EXPLODING;
	}
}
