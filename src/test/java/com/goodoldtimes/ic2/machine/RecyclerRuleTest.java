package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The recycler's scrap chance. */
class RecyclerRuleTest {
	@Test
	void oneRollInEightMakesScrap() {
		assertEquals(8, RecyclerRule.CHANCE);
		int scrap = 0;
		for (int roll = 0; roll < RecyclerRule.CHANCE; roll++) {
			if (RecyclerRule.makesScrap(roll, false)) {
				scrap++;
			}
		}
		assertEquals(1, scrap);
		assertTrue(RecyclerRule.makesScrap(0, false));
	}

	@Test
	void aBlacklistedItemNeverMakesScrap() {
		for (int roll = 0; roll < RecyclerRule.CHANCE; roll++) {
			assertFalse(RecyclerRule.makesScrap(roll, true));
		}
	}

	@Test
	void theRecyclerRunsTheCommonCycle() {
		assertEquals(1, MachineKind.RECYCLER.energyPerTick());
		assertEquals(45, MachineKind.RECYCLER.ticks());
	}
}
