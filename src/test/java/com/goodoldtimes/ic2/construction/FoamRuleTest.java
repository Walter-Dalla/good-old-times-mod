package com.goodoldtimes.ic2.construction;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

/**
 * The spray rule worked as in the spec: the directions for a set of looks, and a spray into a
 * 3 x 3 x 3 hollow and along a row of scaffolds. Expected values stepped in jshell with the 1.2.5
 * statements and the same seeds.
 */
class FoamRuleTest {
	/** The 27 cells of a hollow from (0, 0, 0) to (2, 2, 2). */
	private static final Predicate<int[]> HOLLOW = p -> p[0] >= 0 && p[0] <= 2 && p[1] >= 0 && p[1] <= 2 && p[2] >= 0 && p[2] <= 2;
	/** Twenty cells along x from (0, 0, 0). */
	private static final Predicate<int[]> ROW = p -> p[1] == 0 && p[2] == 0 && p[0] >= 0 && p[0] < 20;

	private static void assertDirections(float yaw, float pitch, boolean... expected) {
		assertArrayEquals(expected, FoamRule.directions(yaw, pitch), "yaw " + yaw + " pitch " + pitch);
	}

	private static void assertPositions(int[][] expected, List<int[]> actual) {
		assertEquals(expected.length, actual.size());
		for (int i = 0; i < expected.length; i++) {
			assertArrayEquals(expected[i], actual.get(i), "position " + i);
		}
	}

	@Test
	void levelLookClosesTheSideThePlayerStandsOn() {
		assertDirections(0.0F, 0.0F, true, true, false, true, true, true);
		assertDirections(90.0F, 0.0F, true, true, true, true, true, false);
		assertDirections(180.0F, 0.0F, true, true, true, false, true, true);
		assertDirections(270.0F, 0.0F, true, true, true, true, false, true);
		assertDirections(360.0F, 0.0F, true, true, false, true, true, true);
	}

	@Test
	void diagonalsCloseTwoSides() {
		assertDirections(45.0F, 0.0F, true, true, false, true, true, false);
		assertDirections(330.0F, 0.0F, true, true, false, true, false, true);
	}

	@Test
	void yawIsTakenModulo360KeepingTheSign() {
		assertDirections(450.0F, 0.0F, true, true, true, true, true, false);
		assertDirections(-90.0F, 0.0F, true, true, true, true, true, true);
	}

	@Test
	void pitchClosesUpOrDown() {
		assertDirections(0.0F, 39.9F, true, true, false, true, true, true);
		assertDirections(180.0F, 40.0F, true, false, true, false, true, true);
		assertDirections(180.0F, 70.0F, true, false, true, true, true, true);
		assertDirections(180.0F, -40.0F, false, true, true, false, true, true);
		assertDirections(180.0F, -66.0F, false, true, true, true, true, true);
	}

	@Test
	void shuffleMatchesTheReferenceSequence() {
		assertArrayEquals(new int[] {4, 1, 2, 0, 5, 3}, FoamRule.shuffledDirections(new Random(42)));
	}

	@Test
	void sprayIntoAHollowTakesThirteenCells() {
		List<int[]> taken = FoamRule.spread(1, 1, 2, FoamRule.directions(180.0F, 0.0F), false, HOLLOW, new Random(42));
		assertPositions(new int[][] {{1, 1, 2}, {0, 1, 2}, {1, 2, 2}, {1, 1, 1}, {1, 0, 2}, {2, 1, 2}, {0, 1, 1}, {0, 0, 2}, {0, 2, 2},
				{1, 2, 1}, {2, 2, 2}, {2, 1, 1}, {1, 0, 1}}, taken);
	}

	@Test
	void anotherSeedTakesOtherCells() {
		List<int[]> taken = FoamRule.spread(1, 1, 2, FoamRule.directions(180.0F, 0.0F), false, HOLLOW, new Random(7));
		assertPositions(new int[][] {{1, 1, 2}, {1, 2, 2}, {1, 0, 2}, {0, 1, 2}, {2, 1, 2}, {1, 1, 1}, {2, 2, 2}, {1, 2, 1}, {0, 2, 2},
				{1, 0, 1}, {2, 0, 2}, {0, 0, 2}, {0, 1, 1}}, taken);
	}

	@Test
	void onScaffoldTheDirectionsAreIgnored() {
		List<int[]> taken = FoamRule.spread(0, 0, 0, FoamRule.directions(90.0F, 0.0F), true, ROW, new Random(42));
		int[][] expected = new int[13][];
		for (int i = 0; i < 13; i++) {
			expected[i] = new int[] {i, 0, 0};
		}
		assertPositions(expected, taken);
	}

	@Test
	void aClosedDirectionStopsTheSpread() {
		assertPositions(new int[][] {{0, 0, 0}}, FoamRule.spread(0, 0, 0, FoamRule.directions(90.0F, 0.0F), false, ROW, new Random(42)));
	}

	@Test
	void aStartThatDoesNotFitTakesNothing() {
		assertEquals(0, FoamRule.spread(5, 5, 5, FoamRule.directions(0.0F, 0.0F), false, HOLLOW, new Random(1)).size());
	}
}
