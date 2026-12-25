package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.KleinStarRule.Change;

/** The Klein stars' capacities, what they accept and give, and their bar. */
class KleinStarRuleTest {
	private static final long EIN = 50_000;
	private static final int BAR = 13;

	@Test
	void eachLevelHoldsFourTimesTheOneBefore() {
		long[] capacities = {50_000, 200_000, 800_000, 3_200_000, 12_800_000, 51_200_000};
		for (int level = 1; level <= capacities.length; level++) {
			assertEquals(capacities[level - 1], KleinStarRule.capacity(level), "level " + level);
		}
	}

	@Test
	void thereIsNoLevelZeroNorSeven() {
		assertThrows(IllegalArgumentException.class, () -> KleinStarRule.capacity(0));
		assertThrows(IllegalArgumentException.class, () -> KleinStarRule.capacity(7));
	}

	@Test
	void anAdditionThatFitsWholeIsAccepted() {
		assertEquals(new Change(150, true), KleinStarRule.add(100, 50, EIN));
		assertEquals(new Change(EIN, true), KleinStarRule.add(EIN - 50, 50, EIN));
	}

	@Test
	void anAdditionThatDoesNotFitWholeChangesNothing() {
		assertEquals(new Change(EIN - 49, false), KleinStarRule.add(EIN - 49, 50, EIN));
		assertEquals(new Change(0, false), KleinStarRule.add(0, EIN + 1, EIN));
	}

	@Test
	void pointsAreTakenOnlyWhenTheStarHoldsThemAll() {
		assertEquals(new Change(0, true), KleinStarRule.take(384, 384));
		assertEquals(new Change(616, true), KleinStarRule.take(1000, 384));
		assertEquals(new Change(383, false), KleinStarRule.take(383, 384));
	}

	@Test
	void anEmptyStarShowsNoBar() {
		assertFalse(KleinStarRule.barVisible(0));
		assertTrue(KleinStarRule.barVisible(1));
		assertEquals(0, KleinStarRule.barWidth(0, EIN, BAR));
		assertEquals(0.0F, KleinStarRule.barFill(0, EIN));
	}

	/** 13 minus the original's wear (1001 minus the thousandths held) times 13 over 1001, to the nearest. */
	@Test
	void theBarGrowsWithThePoints() {
		for (int level = 1; level <= 6; level++) {
			long capacity = KleinStarRule.capacity(level);
			assertEquals(0, KleinStarRule.barWidth(1, capacity, BAR), "one point, level " + level);
			assertEquals(3, KleinStarRule.barWidth(capacity / 4, capacity, BAR), "a quarter, level " + level);
			assertEquals(6, KleinStarRule.barWidth(capacity / 2, capacity, BAR), "half, level " + level);
			assertEquals(10, KleinStarRule.barWidth(capacity / 4 * 3, capacity, BAR), "three quarters, level " + level);
			assertEquals(13, KleinStarRule.barWidth(capacity, capacity, BAR), "full, level " + level);
			assertEquals(1000.0F / 1001.0F, KleinStarRule.barFill(capacity, capacity), "full, level " + level);
		}
	}

	/** The value table reads the same wear: with less than a thousandth of its capacity a star is worth nothing. */
	@Test
	void aStarBelowAThousandthOfItsCapacityIsWorthNothingAsAnObject() {
		int base = 24_576;
		assertEquals(base, EmcTable.klein(base, 0, EIN));
		assertEquals(0, EmcTable.klein(base, 1, EIN));
		assertEquals(0, EmcTable.klein(base, 49, EIN));
		assertTrue(EmcTable.klein(base, 50, EIN) > 0);
	}

	@Test
	void theLevelComesFromTheId() {
		assertEquals(1, KleinStarRule.levelOf("good-old-times:klein_star_ein"));
		assertEquals(6, KleinStarRule.levelOf("good-old-times:klein_star_omega"));
		assertEquals(0, KleinStarRule.levelOf("minecraft:coal"));
	}

	@Test
	void theWearTellsAnEmptyStarFromAFullOne() {
		assertEquals(0, KleinStarRule.wear(0, 50_000));
		assertEquals(1001, KleinStarRule.wear(49, 50_000));
		assertEquals(1000, KleinStarRule.wear(50, 50_000));
		assertEquals(1, KleinStarRule.wear(50_000, 50_000));
	}
}
