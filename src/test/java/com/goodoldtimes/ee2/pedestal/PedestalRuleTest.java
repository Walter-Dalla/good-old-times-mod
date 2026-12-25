package com.goodoldtimes.ee2.pedestal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PedestalRuleTest {
	private static final String WATCH = "good-old-times:watch_of_flowing_time";

	/** BlockEEPedestal.java:49-55. */
	@Test
	void onlyTheTorchShines() {
		assertTrue(PedestalRule.shines("good-old-times:interdiction_torch"));
		assertFalse(PedestalRule.shines(WATCH));
	}

	/** TilePedestal.java:1188-1190. */
	@Test
	void onlyTheArchangelIgnoresRedstone() {
		assertFalse(PedestalRule.obeysRedstone("good-old-times:archangels_smite"));
		assertTrue(PedestalRule.obeysRedstone(WATCH));
	}

	/** TilePedestal.java:87-89. */
	@Test
	void theAmuletsDoNotStartAgain() {
		assertFalse(PedestalRule.startsAgainOnLoad("good-old-times:evertide_amulet"));
		assertFalse(PedestalRule.startsAgainOnLoad("good-old-times:volcanite_amulet"));
		assertTrue(PedestalRule.startsAgainOnLoad(WATCH));
	}
}
