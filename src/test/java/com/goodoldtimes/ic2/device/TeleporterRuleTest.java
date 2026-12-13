package com.goodoldtimes.ic2.device;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.device.TeleporterRule.Kind;

/** The teleporter's weight, cost and drain; the expected numbers were stepped in jshell. */
class TeleporterRuleTest {
	private static final int[] NONE = new int[0];

	@Test
	void animalsAndOtherLivingThingsHaveAFixedWeight() {
		assertEquals(100, TeleporterRule.weight(Kind.ANIMAL, new int[] {64}, new int[] {64}, 4));
		assertEquals(500, TeleporterRule.weight(Kind.OTHER, new int[] {64}, new int[] {64}, 4));
	}

	@Test
	void aNakedPlayerOverAHundredBlocksCosts134259() {
		int weight = TeleporterRule.weight(Kind.PLAYER, NONE, NONE, 0);
		assertEquals(1000, weight);
		assertEquals(134259, TeleporterRule.cost(weight, 100.0));
	}

	@Test
	void aPlayerWith36FullStacksAndFourArmourPiecesWeighs5000() {
		int[] counts = new int[36];
		int[] max = new int[36];
		Arrays.fill(counts, 64);
		Arrays.fill(max, 64);
		int weight = TeleporterRule.weight(Kind.PLAYER, counts, max, 4);
		assertEquals(5000, weight);
		assertEquals(671297, TeleporterRule.cost(weight, 100.0));
	}

	@Test
	void eachStackWeighsItsShareOfAFullStackRoundedDown() {
		assertEquals(1119, TeleporterRule.weight(Kind.PLAYER, new int[] {10, 1, 63}, new int[] {64, 16, 64}, 0));
	}

	@Test
	void anAnimalOverFiveBlocksCosts3328() {
		assertEquals(3328, TeleporterRule.cost(100, 5.0));
	}

	@Test
	void drainTakesEqualSharesAndASmallStoreGivesAllItHas() {
		assertArrayEquals(new int[] {100, 900}, TeleporterRule.drain(1000, new int[] {100, 5000}));
	}

	@Test
	void drainRoundsTheShareUpSoTheFirstStoresGiveMore() {
		assertArrayEquals(new int[] {334, 334, 333}, TeleporterRule.drain(1001, new int[] {1000, 1000, 1000}));
	}

	@Test
	void anEmptyStoreTakesNoPart() {
		assertArrayEquals(new int[] {0, 500, 500}, TeleporterRule.drain(1000, new int[] {0, 4000, 4000}));
	}

	@Test
	void onlyAPlayerJumpingAThousandBlocksOrMoreEarnsFarAway() {
		assertTrue(TeleporterRule.awardsFarAway(Kind.PLAYER, 1000.0));
		assertTrue(TeleporterRule.awardsFarAway(Kind.PLAYER, 5000.0));
		assertFalse(TeleporterRule.awardsFarAway(Kind.PLAYER, 999.999));
		assertFalse(TeleporterRule.awardsFarAway(Kind.ANIMAL, 1000.0));
		assertFalse(TeleporterRule.awardsFarAway(Kind.OTHER, 1000.0));
	}

	@Test
	void playersLandOnTheTargetAndOthersHalfABlockAbove() {
		assertEquals(1.0, TeleporterRule.arrival(Kind.PLAYER));
		assertEquals(1.5, TeleporterRule.arrival(Kind.ANIMAL));
		assertEquals(1.5, TeleporterRule.arrival(Kind.OTHER));
	}
}
