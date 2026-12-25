package com.goodoldtimes.ee2.pedestal;

import java.util.Set;

/** What the pedestal itself, and not an effect, does differently for some items, by their ids. */
final class PedestalRule {
	private static final String TORCH = "good-old-times:interdiction_torch";
	private static final String ARCHANGEL = "good-old-times:archangels_smite";
	private static final Set<String> AMULETS = Set.of("good-old-times:evertide_amulet", "good-old-times:volcanite_amulet");

	private PedestalRule() {
	}

	/** Whether the pedestal shines while it holds the item, switched on or off. */
	static boolean shines(String item) {
		return TORCH.equals(item);
	}

	/** Whether redstone switches a pedestal that holds the item. */
	static boolean obeysRedstone(String item) {
		return !ARCHANGEL.equals(item);
	}

	/**
	 * Whether a pedestal saved switched on counts as just switched on when the world comes back. The two amulets do
	 * not: they would change the weather again.
	 */
	static boolean startsAgainOnLoad(String item) {
		return !AMULETS.contains(item);
	}
}
