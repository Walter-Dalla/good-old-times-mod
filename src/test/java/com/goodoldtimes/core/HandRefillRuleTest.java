package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When the stack in the hand counts as spent, and the eight combinations of "this row holds the item that ended", nearest row first. */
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

	@Test
	void aStackThatWentToAnEquipmentSlotIsNotSpent() {
		assertFalse(HandRefillRule.spent(true, true));
	}

	@Test
	void anEmptiedHandIsSpent() {
		assertTrue(HandRefillRule.spent(true, false));
		assertFalse(HandRefillRule.spent(false, false));
		assertFalse(HandRefillRule.spent(false, true));
	}

	private static void assertMoves(boolean nearest, boolean middle, boolean top, int... expected) {
		assertArrayEquals(expected, HandRefillRule.moves(new boolean[] {nearest, middle, top}));
	}
}
