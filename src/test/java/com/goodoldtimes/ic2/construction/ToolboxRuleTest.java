package com.goodoldtimes.ic2.construction;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** What fits in the toolbox and where its stacks go. */
class ToolboxRuleTest {
	@Test
	void anItemThatSaysItselfDecides() {
		assertTrue(ToolboxRule.fits(true, true, 64, false));
		assertFalse(ToolboxRule.fits(true, false, 1, false));
		assertFalse(ToolboxRule.fits(true, false, 64, true));
	}

	@Test
	void otherwiseOneToAStackOrScaffoldOrPipe() {
		assertTrue(ToolboxRule.fits(false, false, 1, false));
		assertFalse(ToolboxRule.fits(false, false, 16, false));
		assertFalse(ToolboxRule.fits(false, true, 64, false));
		assertTrue(ToolboxRule.fits(false, false, 64, true));
	}

	@Test
	void packTakesTheFittingSlotsInOrderSkippingTheToolbox() {
		boolean[] fits = {true, false, true, true, false, false, true, false, true};
		assertEquals(List.of(0, 3, 6, 8), ToolboxRule.pack(fits, 2));
		assertEquals(List.of(0, 2, 3, 6, 8), ToolboxRule.pack(fits, -1));
		assertEquals(List.of(), ToolboxRule.pack(new boolean[9], 0));
	}

	@Test
	void packKeepsAtMostEight() {
		boolean[] fits = {true, true, true, true, true, true, true, true, true};
		assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7), ToolboxRule.pack(fits, -1));
		assertEquals(List.of(0, 1, 2, 3, 5, 6, 7, 8), ToolboxRule.pack(fits, 4));
	}

	@Test
	void unpackFillsTheEmptySlotsFromTheLeftAndDropsTheRest() {
		boolean[] empty = {false, true, false, true, false, false, false, false, true};
		assertArrayEquals(new int[] {1, 3, 8, -1, -1}, ToolboxRule.unpack(empty, 5));
		assertArrayEquals(new int[] {1, 3}, ToolboxRule.unpack(empty, 2));
		assertArrayEquals(new int[] {-1}, ToolboxRule.unpack(new boolean[9], 1));
	}
}
