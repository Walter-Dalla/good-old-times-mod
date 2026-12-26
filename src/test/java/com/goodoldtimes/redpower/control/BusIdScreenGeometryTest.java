package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The areas are those of {@code GuiBusId.java:60-75}, their edges included. */
class BusIdScreenGeometryTest {
	@Test
	void everySwitchTurnsItsBitAndTheGapsNone() {
		for (int bit = 0; bit < 8; bit++) {
			int left = 16 + 12 * bit;
			assertEquals(left, BusIdScreenGeometry.switchX(bit));
			for (int y : new int[] {25, 41}) {
				assertEquals(0, BusIdScreenGeometry.maskAt(left - 1, y), "before the switch " + bit);
				assertEquals(1 << bit, BusIdScreenGeometry.maskAt(left, y), "left edge of the switch " + bit);
				assertEquals(1 << bit, BusIdScreenGeometry.maskAt(left + 8, y), "right edge of the switch " + bit);
				assertEquals(0, BusIdScreenGeometry.maskAt(left + 9, y), "after the switch " + bit);
			}
			assertEquals(0, BusIdScreenGeometry.maskAt(left, 24), "above the switch " + bit);
			assertEquals(0, BusIdScreenGeometry.maskAt(left, 42), "below the switch " + bit);
		}
	}
}
