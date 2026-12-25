package com.goodoldtimes.ee2.ring;

/** What a Gem of Eternal Density in the hotbar eats and makes ({@code docs/modpack/equivalent-exchange-2-aneis.md}, "Gem of Eternal Density"). */
public final class DensityRule {
	/** With this many cobblestones or fewer, none of them is chosen to be eaten. */
	private static final int SPARED_COBBLESTONE = 64;

	private DensityRule() {
	}

	public static boolean sparesCobblestone(int held) {
		return held <= SPARED_COBBLESTONE;
	}

	/**
	 * The slot whose item is eaten from now on: the cheapest one, and of equals the last. -1 when there is none.
	 *
	 * @param values the EMC of what is in each slot, 0 for what is not eaten
	 */
	public static int target(int[] values) {
		int target = -1;
		for (int slot = 0; slot < values.length; slot++) {
			if (values[slot] > 0 && (target < 0 || values[slot] <= values[target])) {
				target = slot;
			}
		}
		return target;
	}

	/**
	 * What is made while an item worth {@code eaten} is eaten: the first product worth more, or -1.
	 *
	 * @param products the EMC of each product, cheapest first
	 */
	public static int product(int eaten, int[] products) {
		for (int i = 0; i < products.length; i++) {
			if (eaten < products[i]) {
				return i;
			}
		}
		return -1;
	}
}
