package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Each lamp of the I/O expander shows its own output. */
class ExpanderLampsTest {
	private static final int VALUES = 16;
	private static final int ACROSS = 8;

	/** The squares go in a row, two pixels each, the one of the outputs 0 to 3 at the left of who looks at the lamps. */
	@Test
	void squaresAreInARowFromTheLeft() {
		assertEquals(4, ExpanderLamps.SQUARES);
		for (int square = 0; square < ExpanderLamps.SQUARES; square++) {
			// Who looks at the north side has the highest x at the left.
			int left = 12 - 2 * square;
			assertArrayEquals(new int[] {left - 2, 3, left, 5}, ExpanderLamps.place(square), "square " + square);
		}
	}

	/** Every value of every square, whatever the others show. */
	@Test
	void everyValueOfEverySquareHasItsPicture() {
		for (int square = 0; square < ExpanderLamps.SQUARES; square++) {
			for (int value = 0; value < VALUES; value++) {
				for (int others : new int[] {0, 0xFFFF & ~(0xF << 4 * square)}) {
					int shown = ExpanderLamps.value(others | value << 4 * square, square);
					assertEquals(value, shown, "value of the square " + square);
					// The pictures lie in two rows of eight.
					int u = 112 + 2 * (value % ACROSS);
					int v = 48 + 2 * (value / ACROSS);
					assertArrayEquals(new int[] {u, v, u + 2, v + 2}, ExpanderLamps.picture(shown), "square " + square + ", value " + value);
				}
			}
		}
	}
}
