package com.goodoldtimes.client.ic2;

/**
 * The charge level a rechargeable store shows, 0 (empty) to 4 (full), one icon each
 * ({@code docs/modpack/industrialcraft-2-itens.md} § Baterias).
 */
public final class BatteryChargeProperty {
	/** The original's wear between a full and an empty store: its bar of 27, less the two ends. */
	private static final int STEPS = 25;

	private BatteryChargeProperty() {
	}

	/**
	 * The level of a store holding {@code charge} of {@code max} EU. The original picks the icon from
	 * the item's wear, which each charge and discharge sets to 1 plus the missing charge in
	 * {@link #STEPS} steps, rounded down. (Its battery class also has a rounding version of this
	 * rule, which nothing calls.)
	 */
	public static int level(long charge, long max) {
		if (max <= 0) {
			return 0;
		}
		long wear = 1 + (max - charge) * STEPS / max;
		if (wear <= 1) {
			return 4;
		} else if (wear <= 8) {
			return 3;
		} else if (wear <= 14) {
			return 2;
		}
		return wear <= 20 ? 1 : 0;
	}
}
