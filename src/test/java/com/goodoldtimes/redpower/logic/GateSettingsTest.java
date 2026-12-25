package com.goodoldtimes.redpower.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The bounds of what a gate's screen sets, against those of the 1.2.5 screens. */
class GateSettingsTest {
	@Test
	void anIntervalIsAtLeastFourTicks() {
		assertArrayEquals(new int[] {4}, GateSettings.bounded(new int[] {3}));
		assertArrayEquals(new int[] {4}, GateSettings.bounded(new int[] {4}));
		assertArrayEquals(new int[] {5}, GateSettings.bounded(new int[] {5}));
		assertArrayEquals(new int[] {4}, GateSettings.bounded(new int[] {Integer.MIN_VALUE}));
		assertArrayEquals(new int[] {Integer.MAX_VALUE}, GateSettings.bounded(new int[] {Integer.MAX_VALUE}));
	}

	@Test
	void eachValueOfTheCounterIsAtLeastOne() {
		assertArrayEquals(new int[] {1, 1, 1}, GateSettings.bounded(new int[] {0, -1, Integer.MIN_VALUE}));
		assertArrayEquals(new int[] {1, 2, 3}, GateSettings.bounded(new int[] {1, 2, 3}));
	}

	@Test
	void theCountMayGoUpOrDownByMoreThanTheMaximum() {
		assertArrayEquals(new int[] {10, 25, 100}, GateSettings.bounded(new int[] {10, 25, 100}));
	}

	@Test
	void aButtonChangesItsOwnValue() {
		assertArrayEquals(new int[] {240}, GateSettings.stepped(new int[] {40}, 0, 200));
		assertArrayEquals(new int[] {35, 1, 1}, GateSettings.stepped(new int[] {10, 1, 1}, GateSettings.MAXIMUM, 25));
		assertArrayEquals(new int[] {10, 6, 1}, GateSettings.stepped(new int[] {10, 1, 1}, GateSettings.UP, 5));
		assertArrayEquals(new int[] {10, 1, 2}, GateSettings.stepped(new int[] {10, 1, 1}, GateSettings.DOWN, 1));
	}

	@Test
	void aButtonStopsAtTheLeastValue() {
		assertArrayEquals(new int[] {4}, GateSettings.stepped(new int[] {40}, 0, -200));
		assertArrayEquals(new int[] {1, 1, 1}, GateSettings.stepped(new int[] {10, 1, 1}, GateSettings.MAXIMUM, -25));
	}

	@Test
	void aButtonNeverWrapsAround() {
		assertArrayEquals(new int[] {Integer.MAX_VALUE}, GateSettings.stepped(new int[] {Integer.MAX_VALUE - 1}, 0, 200));
	}

	@Test
	void theValuesGivenAreLeftAlone() {
		int[] values = {2};
		GateSettings.bounded(values);
		GateSettings.stepped(values, 0, 20);
		assertArrayEquals(new int[] {2}, values);
	}

	@Test
	void onlyOneOrThreeValuesHaveAScreen() {
		boolean[] expected = {false, true, false, true, false};
		for (int length = 0; length < expected.length; length++) {
			assertEquals(expected[length], GateSettings.hasScreen(length), "length " + length);
		}
	}
}
