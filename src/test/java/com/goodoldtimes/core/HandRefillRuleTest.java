package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/** The eight combinations of "this row holds the item that ended", nearest row first. */
class HandRefillRuleTest {
	@Test
	void nothingMovesWhenTheNearestRowDiffers() {
		assertMoves(false, false, false);
		assertMoves(false, false, true);
		assertMoves(false, true, false);
		assertMoves(false, true, true);
	}

	@Test
	void rowsMoveUpToTheFirstThatDiffers() {
		assertMoves(true, false, false, 27);
		assertMoves(true, false, true, 27);
		assertMoves(true, true, false, 27, 18);
		assertMoves(true, true, true, 27, 18, 9);
	}

	private static void assertMoves(boolean nearest, boolean middle, boolean top, int... expected) {
		assertArrayEquals(expected, HandRefillRule.moves(new boolean[] {nearest, middle, top}));
	}
}
