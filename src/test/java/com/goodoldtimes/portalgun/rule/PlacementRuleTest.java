package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.PlacementRule.Attempt;
import com.goodoldtimes.portalgun.rule.PlacementRule.Cell;
import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Where a portal opens: the flight direction and the two attempts. */
class PlacementRuleTest {
	private static final int DOWN = 0;
	private static final int UP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;

	private static Cell cell(int x, int y, int z, int set, int type, boolean top) {
		return new Cell(new Pos(x, y, z), new PortalPlane(set, type, top));
	}

	@Test
	void yawDirFollowsTheFlight() {
		assertEquals(1, PlacementRule.yawDir(ProjectileRule.yaw(0, 1)));
		assertEquals(2, PlacementRule.yawDir(ProjectileRule.yaw(1, 0)));
		assertEquals(3, PlacementRule.yawDir(ProjectileRule.yaw(0, -1)));
		assertEquals(0, PlacementRule.yawDir(ProjectileRule.yaw(-1, 0)));
	}

	@Test
	void yawDirSplitsOnTheDiagonals() {
		// Values stepped in jshell from the original statement.
		assertEquals(2, PlacementRule.yawDir(45.0F));
		assertEquals(1, PlacementRule.yawDir(44.9F));
		assertEquals(1, PlacementRule.yawDir(-45.0F));
		assertEquals(0, PlacementRule.yawDir(-45.1F));
		assertEquals(3, PlacementRule.yawDir(135.0F));
		assertEquals(2, PlacementRule.yawDir(134.99F));
		assertEquals(0, PlacementRule.yawDir(-135.0F));
		assertEquals(3, PlacementRule.yawDir(-180.0F));
		assertEquals(3, PlacementRule.yawDir(180.0F));
		assertEquals(1, PlacementRule.yawDir(359.0F));
		assertEquals(2, PlacementRule.yawDir(-270.0F));
		assertEquals(0, PlacementRule.yawDir(225.0F));
	}

	@Test
	void nothingBelowTheBottom() {
		assertTrue(PlacementRule.attempts(0, -1, 0, UP, 1).isEmpty());
		assertTrue(PlacementRule.attempts(0, 0, 0, DOWN, 1).isEmpty());
		assertEquals(2, PlacementRule.attempts(0, 0, 0, UP, 1).size());
		assertEquals(2, PlacementRule.attempts(0, 0, 0, NORTH, 1).size());
	}

	@Test
	void aFloorTowardPlusZ() {
		int dir = PlacementRule.yawDir(ProjectileRule.yaw(0, 1));
		assertEquals(List.of(
				new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 3, false), cell(10, 65, 11, PortalPlane.FLOOR, 3, true)),
				new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 3, true), cell(10, 65, 9, PortalPlane.FLOOR, 3, false))),
				PlacementRule.attempts(10, 64, 10, UP, dir));
	}

	@Test
	void aCeilingInEachDirection() {
		assertEquals(List.of(
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 4, false), cell(4, 9, 5, PortalPlane.CEILING, 4, true)),
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 4, true), cell(6, 9, 5, PortalPlane.CEILING, 4, false))),
				PlacementRule.attempts(5, 10, 5, DOWN, 0));
		assertEquals(List.of(
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 2, false), cell(6, 9, 5, PortalPlane.CEILING, 2, true)),
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 2, true), cell(4, 9, 5, PortalPlane.CEILING, 2, false))),
				PlacementRule.attempts(5, 10, 5, DOWN, 2));
		assertEquals(List.of(
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 1, false), cell(5, 9, 4, PortalPlane.CEILING, 1, true)),
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 1, true), cell(5, 9, 6, PortalPlane.CEILING, 1, false))),
				PlacementRule.attempts(5, 10, 5, DOWN, 3));
	}

	@Test
	void theNorthFaceOfABlock() {
		assertEquals(List.of(
				new Attempt(cell(10, 64, 9, PortalPlane.WALL, 3, true), cell(10, 63, 9, PortalPlane.WALL, 3, false)),
				new Attempt(cell(10, 64, 9, PortalPlane.WALL, 3, false), cell(10, 65, 9, PortalPlane.WALL, 3, true))),
				PlacementRule.attempts(10, 64, 10, NORTH, 1));
	}

	@Test
	void wallTypesFollowTheHitFace() {
		assertEquals(new Pos(0, 0, 1), PlacementRule.attempts(0, 0, 0, SOUTH, 0).get(0).first().pos());
		assertEquals(1, PlacementRule.attempts(0, 0, 0, SOUTH, 0).get(0).first().plane().type());
		assertEquals(new Pos(-1, 0, 0), PlacementRule.attempts(0, 0, 0, WEST, 0).get(0).first().pos());
		assertEquals(2, PlacementRule.attempts(0, 0, 0, WEST, 0).get(0).first().plane().type());
		assertEquals(3, PlacementRule.attempts(0, 0, 0, NORTH, 0).get(0).first().plane().type());
		assertEquals(new Pos(1, 0, 0), PlacementRule.attempts(0, 0, 0, EAST, 0).get(0).first().pos());
		assertEquals(4, PlacementRule.attempts(0, 0, 0, EAST, 0).get(0).first().plane().type());
	}

	@Test
	void aWallIgnoresTheFlight() {
		assertEquals(PlacementRule.attempts(3, 4, 5, EAST, 0), PlacementRule.attempts(3, 4, 5, EAST, 3));
	}
}
