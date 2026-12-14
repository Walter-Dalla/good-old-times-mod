package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The bog earth rule, with no game: water in the 3 x 3 of its layer, the 1-in-13 step, the drops. */
class BogEarthRuleTest {
	@Test
	void constantsAreTheOriginals() {
		assertEquals(3, BogEarthRule.MAX_MATURITY);
		assertEquals(13, BogEarthRule.MATURE_CHANCE);
	}

	@Test
	void maturesOnlyBesideWater() {
		assertFalse(BogEarthRule.moistened((dx, dz) -> false), "no water anywhere in the layer");
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int x = dx;
				int z = dz;
				assertTrue(BogEarthRule.moistened((a, b) -> a == x && b == z), "water at " + dx + ", " + dz);
			}
		}
	}

	@Test
	void waterTwoBlocksAwayDoesNotCount() {
		assertFalse(BogEarthRule.moistened((dx, dz) -> Math.abs(dx) > 1 || Math.abs(dz) > 1));
	}

	@Test
	void nineCellsReadRowByRow() {
		assertFalse(BogEarthRule.moistened(false, false, false, false, false, false, false, false, false));
		assertTrue(BogEarthRule.moistened(false, false, false, false, true, false, false, false, false), "itself");
		assertTrue(BogEarthRule.moistened(false, false, false, false, false, false, false, false, true), "south-east corner");
		assertTrue(BogEarthRule.moistened(true, false, false, false, false, false, false, false, false), "north-west corner");
		assertThrows(IllegalArgumentException.class, () -> BogEarthRule.moistened(true, true));
	}

	/** Stepped in jshell from the original tick: a draw of 0 raises 0, 1 and 2 by one; 3 stays; any other draw changes nothing. */
	@ParameterizedTest
	@CsvSource({"0, 0, 1", "1, 0, 2", "2, 0, 3", "3, 0, 3", "0, 1, 0", "2, 12, 2", "3, 12, 3", "1, 6, 1"})
	void maturesOnADrawOfZeroUpToThree(int maturity, int roll, int expected) {
		assertEquals(expected, BogEarthRule.mature(maturity, roll));
	}

	@Test
	void dropsPeatAndDirtWhenMature() {
		assertEquals(BogEarthRule.Drops.PEAT_AND_DIRT, BogEarthRule.drops(3));
		assertEquals(BogEarthRule.Drops.BOG_EARTH, BogEarthRule.drops(2));
		assertEquals(BogEarthRule.Drops.BOG_EARTH, BogEarthRule.drops(1));
		assertEquals(BogEarthRule.Drops.BOG_EARTH, BogEarthRule.drops(0));
	}
}
