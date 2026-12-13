package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.buildcraft.builders.FillerPattern.Bounds;
import org.junit.jupiter.api.Test;

/**
 * Walls, pyramid and stairs on an empty 5 x 3 x 5 box at the origin. Every expected sequence (the
 * number of calls until done, then each placed cell) was stepped in jshell from the reference
 * statements, with the filler at the position given.
 */
class FillerShapesTest {
	private static final Bounds BOX = new Bounds(0, 0, 0, 4, 2, 4);

	private static String run(FillerPattern pattern, int x, int y, int z, Bounds box) {
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		world.machineX = x;
		world.machineY = y;
		world.machineZ = z;
		return world.run(pattern, box);
	}

	@Test
	void wallsFillTheFloorThenEachWallThenTheRoof() {
		assertEquals(
				"67 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 P2,0,0 P2,0,1 "
				+ "P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4 "
				+ "P0,1,0 P0,1,1 P0,1,2 P0,1,3 P0,1,4 P0,2,0 P0,2,1 P0,2,2 P0,2,3 P0,2,4 P1,1,0 P2,1,0 P3,1,0 "
				+ "P4,1,0 P1,2,0 P2,2,0 P3,2,0 P4,2,0 P4,1,1 P4,1,2 P4,1,3 P4,1,4 P4,2,1 P4,2,2 P4,2,3 P4,2,4 "
				+ "P1,1,4 P2,1,4 P3,1,4 P1,2,4 P2,2,4 P3,2,4 P1,2,1 P1,2,2 P1,2,3 P2,2,1 P2,2,2 P2,2,3 P3,2,1 "
				+ "P3,2,2 P3,2,3",
				run(FillerPattern.WALLS, 0, 0, 0, BOX));
	}

	@Test
	void aPyramidRisesFromTheFloorWhenTheFillerIsBelow() {
		assertEquals(
				"36 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 P2,0,0 P2,0,1 "
				+ "P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4 "
				+ "P1,1,1 P1,1,2 P1,1,3 P2,1,1 P2,1,2 P2,1,3 P3,1,1 P3,1,2 P3,1,3 P2,2,2",
				run(FillerPattern.PYRAMID, 2, -1, -1, BOX));
	}

	@Test
	void aPyramidHangsFromTheTopWhenTheFillerIsAbove() {
		assertEquals(
				"36 P0,2,0 P0,2,1 P0,2,2 P0,2,3 P0,2,4 P1,2,0 P1,2,1 P1,2,2 P1,2,3 P1,2,4 P2,2,0 P2,2,1 "
				+ "P2,2,2 P2,2,3 P2,2,4 P3,2,0 P3,2,1 P3,2,2 P3,2,3 P3,2,4 P4,2,0 P4,2,1 P4,2,2 P4,2,3 P4,2,4 "
				+ "P1,1,1 P1,1,2 P1,1,3 P2,1,1 P2,1,2 P2,1,3 P3,1,1 P3,1,2 P3,1,3 P2,0,2",
				run(FillerPattern.PYRAMID, 2, 5, -1, BOX));
	}

	@Test
	void stairsFromTheXMinFaceClimbAway() {
		assertEquals(
				"61 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 P2,0,0 P2,0,1 "
				+ "P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4 "
				+ "P1,1,0 P1,1,1 P1,1,2 P1,1,3 P1,1,4 P2,1,0 P2,1,1 P2,1,2 P2,1,3 P2,1,4 P3,1,0 P3,1,1 P3,1,2 "
				+ "P3,1,3 P3,1,4 P4,1,0 P4,1,1 P4,1,2 P4,1,3 P4,1,4 P2,2,0 P2,2,1 P2,2,2 P2,2,3 P2,2,4 P3,2,0 "
				+ "P3,2,1 P3,2,2 P3,2,3 P3,2,4 P4,2,0 P4,2,1 P4,2,2 P4,2,3 P4,2,4",
				run(FillerPattern.STAIRS, -1, 0, 2, BOX));
	}

	@Test
	void stairsFromTheXMaxFaceGoingDownWidenAwayFromTheFiller() {
		assertEquals(
				"31 P4,2,0 P4,2,1 P4,2,2 P4,2,3 P4,2,4 P3,1,0 P3,1,1 P3,1,2 P3,1,3 P3,1,4 P4,1,0 P4,1,1 "
				+ "P4,1,2 P4,1,3 P4,1,4 P2,0,0 P2,0,1 P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 "
				+ "P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4",
				run(FillerPattern.STAIRS, 5, 3, 2, BOX));
	}

	@Test
	void stairsFromTheZMinFaceGoingDown() {
		assertEquals(
				"31 P0,2,0 P1,2,0 P2,2,0 P3,2,0 P4,2,0 P0,1,0 P0,1,1 P1,1,0 P1,1,1 P2,1,0 P2,1,1 P3,1,0 "
				+ "P3,1,1 P4,1,0 P4,1,1 P0,0,0 P0,0,1 P0,0,2 P1,0,0 P1,0,1 P1,0,2 P2,0,0 P2,0,1 P2,0,2 P3,0,0 "
				+ "P3,0,1 P3,0,2 P4,0,0 P4,0,1 P4,0,2",
				run(FillerPattern.STAIRS, 2, 3, -1, BOX));
	}

	@Test
	void stairsFromTheZMaxFaceClimbAway() {
		assertEquals(
				"61 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 P2,0,0 P2,0,1 "
				+ "P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4 "
				+ "P0,1,0 P0,1,1 P0,1,2 P0,1,3 P1,1,0 P1,1,1 P1,1,2 P1,1,3 P2,1,0 P2,1,1 P2,1,2 P2,1,3 P3,1,0 "
				+ "P3,1,1 P3,1,2 P3,1,3 P4,1,0 P4,1,1 P4,1,2 P4,1,3 P0,2,0 P0,2,1 P0,2,2 P1,2,0 P1,2,1 P1,2,2 "
				+ "P2,2,0 P2,2,1 P2,2,2 P3,2,0 P3,2,1 P3,2,2 P4,2,0 P4,2,1 P4,2,2",
				run(FillerPattern.STAIRS, 2, 0, 5, BOX));
	}

	@Test
	void diagonalStairsFromACornerClimbAway() {
		assertEquals(
				"51 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 P2,0,0 P2,0,1 "
				+ "P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4 "
				+ "P1,1,1 P1,1,2 P1,1,3 P1,1,4 P2,1,1 P2,1,2 P2,1,3 P2,1,4 P3,1,1 P3,1,2 P3,1,3 P3,1,4 P4,1,1 "
				+ "P4,1,2 P4,1,3 P4,1,4 P2,2,2 P2,2,3 P2,2,4 P3,2,2 P3,2,3 P3,2,4 P4,2,2 P4,2,3 P4,2,4",
				run(FillerPattern.STAIRS, -2, 0, -2, BOX));
	}

	@Test
	void diagonalStairsFromTheOppositeCornerGoingDown() {
		assertEquals(
				"15 P4,2,4 P3,1,3 P3,1,4 P4,1,3 P4,1,4 P2,0,2 P2,0,3 P2,0,4 P3,0,2 P3,0,3 P3,0,4 P4,0,2 "
				+ "P4,0,3 P4,0,4",
				run(FillerPattern.STAIRS, 6, 3, 6, BOX));
	}

	@Test
	void aFillerInsideTheSpanOfTheBoxBuildsItsDiagonalStairsAroundZero() {
		assertEquals(
				"51 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 P2,0,0 P2,0,1 "
				+ "P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4 "
				+ "P1,1,1 P1,1,2 P1,1,3 P1,1,4 P2,1,1 P2,1,2 P2,1,3 P2,1,4 P3,1,1 P3,1,2 P3,1,3 P3,1,4 P4,1,1 "
				+ "P4,1,2 P4,1,3 P4,1,4 P2,2,2 P2,2,3 P2,2,4 P3,2,2 P3,2,3 P3,2,4 P4,2,2 P4,2,3 P4,2,4",
				run(FillerPattern.STAIRS, 12, 0, -3, new Bounds(10, 0, 0, 14, 2, 4)));
	}

	@Test
	void stairsFromTheXMinFaceGoingDownWidenAwayFromTheFiller() {
		assertEquals(
				"31 P0,2,0 P0,2,1 P0,2,2 P0,2,3 P0,2,4 P0,1,0 P0,1,1 P0,1,2 P0,1,3 P0,1,4 P1,1,0 P1,1,1 "
				+ "P1,1,2 P1,1,3 P1,1,4 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 "
				+ "P2,0,0 P2,0,1 P2,0,2 P2,0,3 P2,0,4",
				run(FillerPattern.STAIRS, -1, 3, 2, BOX));
	}

	@Test
	void stairsFromTheXMaxFaceClimbAway() {
		assertEquals(
				"61 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 P2,0,0 P2,0,1 "
				+ "P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4 "
				+ "P0,1,0 P0,1,1 P0,1,2 P0,1,3 P0,1,4 P1,1,0 P1,1,1 P1,1,2 P1,1,3 P1,1,4 P2,1,0 P2,1,1 P2,1,2 "
				+ "P2,1,3 P2,1,4 P3,1,0 P3,1,1 P3,1,2 P3,1,3 P3,1,4 P0,2,0 P0,2,1 P0,2,2 P0,2,3 P0,2,4 P1,2,0 "
				+ "P1,2,1 P1,2,2 P1,2,3 P1,2,4 P2,2,0 P2,2,1 P2,2,2 P2,2,3 P2,2,4",
				run(FillerPattern.STAIRS, 5, 0, 2, BOX));
	}

	@Test
	void stairsFromTheZMinFaceClimbAway() {
		assertEquals(
				"61 P0,0,0 P0,0,1 P0,0,2 P0,0,3 P0,0,4 P1,0,0 P1,0,1 P1,0,2 P1,0,3 P1,0,4 P2,0,0 P2,0,1 "
				+ "P2,0,2 P2,0,3 P2,0,4 P3,0,0 P3,0,1 P3,0,2 P3,0,3 P3,0,4 P4,0,0 P4,0,1 P4,0,2 P4,0,3 P4,0,4 "
				+ "P0,1,1 P0,1,2 P0,1,3 P0,1,4 P1,1,1 P1,1,2 P1,1,3 P1,1,4 P2,1,1 P2,1,2 P2,1,3 P2,1,4 P3,1,1 "
				+ "P3,1,2 P3,1,3 P3,1,4 P4,1,1 P4,1,2 P4,1,3 P4,1,4 P0,2,2 P0,2,3 P0,2,4 P1,2,2 P1,2,3 P1,2,4 "
				+ "P2,2,2 P2,2,3 P2,2,4 P3,2,2 P3,2,3 P3,2,4 P4,2,2 P4,2,3 P4,2,4",
				run(FillerPattern.STAIRS, 2, 0, -1, BOX));
	}

	@Test
	void stairsFromTheZMaxFaceGoingDown() {
		assertEquals(
				"31 P0,2,4 P1,2,4 P2,2,4 P3,2,4 P4,2,4 P0,1,3 P0,1,4 P1,1,3 P1,1,4 P2,1,3 P2,1,4 P3,1,3 "
				+ "P3,1,4 P4,1,3 P4,1,4 P0,0,2 P0,0,3 P0,0,4 P1,0,2 P1,0,3 P1,0,4 P2,0,2 P2,0,3 P2,0,4 P3,0,2 "
				+ "P3,0,3 P3,0,4 P4,0,2 P4,0,3 P4,0,4",
				run(FillerPattern.STAIRS, 2, 3, 5, BOX));
	}
}
