package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.redpower.control.CpuScreenGeometry.Click;

/** The areas are those of {@code GuiCPU.java:99-158}, their edges included. */
class CpuScreenGeometryTest {
	/** Control, left, top. */
	@ParameterizedTest
	@CsvSource({"0, 14, 57", "1, 118, 57", "2, 118, 101"})
	void everySwitchTurnsItsBit(int control, int left, int top) {
		for (int bit = 0; bit < 8; bit++) {
			Click expected = new Click(control, 1 << bit);
			// The first pixel is the last one of the switch before it.
			int first = left + bit * 12 + (bit == 0 ? 0 : 1);
			int last = left + bit * 12 + 12;
			for (int x : new int[] {first, last}) {
				assertEquals(expected, CpuScreenGeometry.at(x, top), "top at " + x);
				assertEquals(expected, CpuScreenGeometry.at(x, top + 32), "bottom at " + x);
			}
		}
		for (int y : new int[] {top, top + 32}) {
			assertNull(CpuScreenGeometry.at(left - 1, y), "left of the row");
			assertNull(CpuScreenGeometry.at(left + 97, y), "right of the row");
		}
		assertNull(CpuScreenGeometry.at(left, top - 1), "above the row");
		assertNull(CpuScreenGeometry.at(left, top + 33), "below the row");
	}

	/** Control, top. */
	@ParameterizedTest
	@CsvSource({"3, 98", "4, 111", "5, 124"})
	void everyButtonHasItsArea(int control, int top) {
		Click expected = new Click(control, 0);
		for (int x : new int[] {87, 96}) {
			assertEquals(expected, CpuScreenGeometry.at(x, top));
			assertEquals(expected, CpuScreenGeometry.at(x, top + 9));
			assertNull(CpuScreenGeometry.at(x, top - 1));
			assertNull(CpuScreenGeometry.at(x, top + 10));
		}
		assertNull(CpuScreenGeometry.at(86, top));
		assertNull(CpuScreenGeometry.at(97, top));
	}

	@Test
	void theLightIsBesideStartOrHalt() {
		assertEquals(99, CpuScreenGeometry.lightY(true));
		assertEquals(112, CpuScreenGeometry.lightY(false));
	}
}
