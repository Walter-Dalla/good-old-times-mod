package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The nano saber. */
class SaberRuleTest {
	@Test
	void chargeAndDamage() {
		assertEquals(40000, SaberRule.CAPACITY);
		assertEquals(128, SaberRule.LIMIT);
		assertEquals(2, SaberRule.TIER);
		assertEquals(20, SaberRule.damage(true));
		assertEquals(4, SaberRule.damage(false));
		assertEquals(4.0f, SaberRule.SPEED_ON);
	}

	@Test
	void weaknessTakesTwoAndDoublesWithEachLevel() {
		assertEquals(18.0, SaberRule.weakened(0));
		assertEquals(16.0, SaberRule.weakened(1));
		assertEquals(4.0, SaberRule.weakened(3));
		assertEquals(0.0, SaberRule.weakened(4));
		assertEquals(0.0, SaberRule.weakened(255));
		assertEquals(21.0, SaberRule.weakened(0, 3));
		assertEquals(0.0, SaberRule.weakened(4, 12));
		assertEquals(3.0, SaberRule.weakened(4, 15));
	}

	@Test
	void itTurnsOnWithAnyCharge() {
		assertFalse(SaberRule.canTurnOn(0));
		assertTrue(SaberRule.canTurnOn(1));
	}

	@Test
	void aHitDrainsSixteenPerNanoPieceThenForty() {
		assertArrayEquals(new int[] {40}, SaberRule.hitDrains(0));
		assertArrayEquals(new int[] {16, 16, 16, 16, 40}, SaberRule.hitDrains(4));
		assertEquals(80, SaberRule.EU_PER_BLOCK);
	}

	@Test
	void carriedItSpendsInTheHotbarEverySixteenTicksAndElsewhereEverySixtyFour() {
		long hotbar = 0;
		long inventory = 0;
		for (long tick = 1; tick <= 640; tick++) {
			hotbar += SaberRule.carryCost(tick, 0);
			inventory += SaberRule.carryCost(tick, 9);
		}
		assertEquals(40 * 128, hotbar);
		assertEquals(10 * 512, inventory);
		assertEquals(128, SaberRule.carryCost(16, 8));
		assertEquals(0, SaberRule.carryCost(17, 8));
		assertEquals(0, SaberRule.carryCost(16, 9));
		assertEquals(512, SaberRule.carryCost(64, 35));
	}

	@Test
	void aDrainItCannotPayTurnsItOff() {
		assertTrue(SaberRule.staysOn(40, 40));
		assertFalse(SaberRule.staysOn(39, 40));
		assertFalse(SaberRule.staysOn(0, 128));
	}
}
