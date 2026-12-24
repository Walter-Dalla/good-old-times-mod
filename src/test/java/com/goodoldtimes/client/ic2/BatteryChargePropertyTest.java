package com.goodoldtimes.client.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The charge level of the rechargeable stores. The original's wear is 1 + floor(missing × 25 / max)
 * and its icon changes after wear 1, 8, 14 and 20. Wear stays at most w while missing × 25 / max is
 * below w, so the least charge of a level is the first one above max − max × w / 25:
 * <pre>
 * w = 1:  above 24/25 of max  (RE battery, 10000: above 9600)
 * w = 8:  above 17/25 of max  (above 6800)
 * w = 14: above 11/25 of max  (above 4400)
 * w = 20: above  5/25 of max  (above 2000)
 * </pre>
 */
class BatteryChargePropertyTest {
	/** Wear steps from full to empty: the bar of 27 less its two ends. */
	private static final int STEPS = 25;

	/** The last wear of a level against that level, on both sides, for the capacities of the three stores. */
	@ParameterizedTest
	@CsvSource({
			"10000, 1, 4", "10000, 8, 3", "10000, 14, 2", "10000, 20, 1",
			"100000, 1, 4", "100000, 8, 3", "100000, 14, 2", "100000, 20, 1",
			"1000000, 1, 4", "1000000, 8, 3", "1000000, 14, 2", "1000000, 20, 1"})
	void levelChangesRightAboveTheBoundary(long max, int lastWear, int level) {
		long boundary = max * (STEPS - lastWear) / STEPS;
		assertEquals(level, BatteryChargeProperty.level(boundary + 1, max), "above " + boundary);
		assertEquals(level - 1, BatteryChargeProperty.level(boundary, max), "at " + boundary);
	}

	/** The RE battery's boundaries written out: the arithmetic of the class comment. */
	@ParameterizedTest
	@CsvSource({"9601, 4", "9600, 3", "6801, 3", "6800, 2", "4401, 2", "4400, 1", "2001, 1", "2000, 0"})
	void reBatteryBoundaries(long charge, int level) {
		assertEquals(level, BatteryChargeProperty.level(charge, 10000));
	}

	@ParameterizedTest
	@ValueSource(longs = {10000, 100000, 1000000})
	void emptyIsZeroAndFullIsFour(long max) {
		assertEquals(0, BatteryChargeProperty.level(0, max));
		assertEquals(4, BatteryChargeProperty.level(max, max));
	}

	@Test
	void anItemThatHoldsNothingIsEmpty() {
		assertEquals(0, BatteryChargeProperty.level(0, 0));
	}
}
