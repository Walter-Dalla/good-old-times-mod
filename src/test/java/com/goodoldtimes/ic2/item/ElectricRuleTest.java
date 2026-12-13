package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The charge rule on the batteries' numbers; expected values stepped from the 1.95b statements. */
class ElectricRuleTest {
	private static final ElectricSpec RE_BATTERY = new ElectricSpec(10000, 100, 1, true);
	private static final ElectricSpec ENERGY_CRYSTAL = new ElectricSpec(100000, 250, 2, true);
	private static final ElectricSpec LAPOTRON_CRYSTAL = new ElectricSpec(1000000, 600, 3, true);

	@Test
	void anItemAboveTheSourceTierTakesNothing() {
		assertEquals(0, ElectricRule.charge(0, LAPOTRON_CRYSTAL, 500, 2, false));
		assertEquals(0, ElectricRule.discharge(1000000, LAPOTRON_CRYSTAL, 5000, 2, false));
	}

	@Test
	void aSourceAboveTheItemTierMoves() {
		assertEquals(250, ElectricRule.charge(0, ENERGY_CRYSTAL, 250, 3, false));
	}

	@Test
	void theAmountIsCutToTheTransferLimit() {
		assertEquals(100, ElectricRule.charge(0, RE_BATTERY, 500, 1, false));
		assertEquals(600, ElectricRule.charge(0, LAPOTRON_CRYSTAL, 5000, 3, false));
		assertEquals(100, ElectricRule.discharge(5000, RE_BATTERY, 500, 1, false));
	}

	@Test
	void anIgnoredLimitLetsTheWholeAmountIn() {
		assertEquals(500, ElectricRule.charge(0, RE_BATTERY, 500, 1, true));
		assertEquals(10000, ElectricRule.charge(0, RE_BATTERY, Integer.MAX_VALUE, Integer.MAX_VALUE, true));
	}

	@Test
	void theAmountIsCutToTheRoomLeft() {
		assertEquals(50, ElectricRule.charge(9950, RE_BATTERY, 500, 1, true));
		assertEquals(50, ElectricRule.charge(9950, RE_BATTERY, 500, 1, false));
		assertEquals(0, ElectricRule.charge(10000, RE_BATTERY, Integer.MAX_VALUE, Integer.MAX_VALUE, true));
	}

	@Test
	void theAmountIsCutToTheChargeHeld() {
		assertEquals(30, ElectricRule.discharge(30, RE_BATTERY, 500, 1, true));
	}

	@Test
	void aNegativeAmountMovesNothing() {
		assertEquals(0, ElectricRule.charge(0, RE_BATTERY, -5, 1, false));
		assertEquals(0, ElectricRule.discharge(500, RE_BATTERY, -5, 1, false));
	}
}
