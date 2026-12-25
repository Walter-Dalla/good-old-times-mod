package com.goodoldtimes.ee2.ring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DensityRuleTest {
	/** Iron, gold, diamond, dark matter, red matter. */
	private static final int[] PRODUCTS = {256, 2048, 8192, 139264, 466944};

	@Test
	void theCheapestIsEatenAndOfEqualsTheLast() {
		assertEquals(3, DensityRule.target(new int[] {256, 1, 0, 1, 64}));
		assertEquals(0, DensityRule.target(new int[] {1, 256, 0}));
		assertEquals(-1, DensityRule.target(new int[] {0, 0}));
	}

	@Test
	void theLastSixtyFourCobblestonesAreNotChosen() {
		assertTrue(DensityRule.sparesCobblestone(64));
		assertFalse(DensityRule.sparesCobblestone(65));
	}

	@ParameterizedTest
	@CsvSource({"1, 0", "255, 0", "256, 1", "2047, 1", "2048, 2", "8192, 3", "139264, 4", "466943, 4", "466944, -1"})
	void theProductIsTheFirstWorthMoreThanWhatIsEaten(int eaten, int product) {
		assertEquals(product, DensityRule.product(eaten, PRODUCTS));
	}
}
