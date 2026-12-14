package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.TravelRule.Body;
import com.goodoldtimes.portalgun.rule.TravelRule.Column;
import org.junit.jupiter.api.Test;

/**
 * The watched column and the passing test. Every expected value was stepped in jshell from the
 * original statements; the portal cell is at (10, 64, 20) and the bodies are a player-sized box
 * 0.6 wide and 1.8 tall.
 */
class TravelRuleTest {
	private static final PortalPlane CEILING = new PortalPlane(PortalPlane.CEILING, 1, false);
	private static final PortalPlane FLOOR = new PortalPlane(PortalPlane.FLOOR, 1, false);

	private static PortalPlane wall(int type, boolean top) {
		return new PortalPlane(PortalPlane.WALL, type, top);
	}

	private static boolean passes(PortalPlane plane, int y, Body body) {
		return TravelRule.passes(plane, 10, y, 20, body);
	}

	@Test
	void theColumnReachesFourBlocksInFront() {
		assertEquals(new Column(10, 60, 20, 11, 65, 21), TravelRule.column(CEILING, 10, 64, 20));
		assertEquals(new Column(10, 64, 20, 11, 69, 21), TravelRule.column(FLOOR, 10, 64, 20));
		assertEquals(new Column(10, 64, 20, 11, 65, 25), TravelRule.column(wall(1, false), 10, 64, 20));
		assertEquals(new Column(6, 64, 20, 11, 65, 21), TravelRule.column(wall(2, false), 10, 64, 20));
		assertEquals(new Column(10, 64, 16, 11, 65, 21), TravelRule.column(wall(3, false), 10, 64, 20));
		assertEquals(new Column(10, 64, 20, 15, 65, 21), TravelRule.column(wall(4, false), 10, 64, 20));
	}

	@Test
	void ceiling() {
		assertTrue(passes(CEILING, 64, new Body(10.2, 62.9, 20.2, 10.8, 64.7, 20.8, 0, 0.42, 0)));
		assertTrue(passes(CEILING, 64, new Body(10.2, 63.2, 20.2, 10.8, 65.0, 20.8, 0, 0, 0)));
		assertFalse(passes(CEILING, 64, new Body(10.2, 62.9, 20.2, 10.8, 64.7, 20.8, 0, 0.2, 0)));
	}

	@Test
	void floor() {
		assertTrue(passes(FLOOR, 64, new Body(10.2, 64.5, 20.2, 10.8, 66.3, 20.8, 0, -0.6, 0)));
		assertTrue(passes(FLOOR, 64, new Body(10.2, 64.0, 20.2, 10.8, 65.8, 20.8, 0, 0, 0)));
		assertFalse(passes(FLOOR, 64, new Body(10.2, 64.5, 20.2, 10.8, 66.3, 20.8, 0, -0.3, 0)));
		assertFalse(passes(FLOOR, 64, new Body(10.2, 64.5, 20.2, 10.8, 66.3, 20.8, 0, 0.6, 0)));
	}

	@Test
	void wallFacingPlusZ() {
		assertTrue(passes(wall(1, false), 64, new Body(10.2, 64.0, 20.3, 10.8, 65.8, 20.9, 0, 0, -0.2)));
		assertFalse(passes(wall(1, false), 64, new Body(10.2, 64.0, 20.3, 10.8, 65.8, 20.9, 0, 0, -0.1)));
		assertTrue(passes(wall(1, true), 65, new Body(10.2, 64.0, 20.3, 10.8, 65.8, 20.9, 0, 0, -0.2)));
		assertFalse(passes(wall(1, true), 65, new Body(10.2, 64.4, 20.3, 10.8, 66.2, 20.9, 0, 0, -0.2)));
		assertFalse(passes(wall(1, false), 64, new Body(10.2, 63.8, 20.3, 10.8, 65.6, 20.9, 0, 0, -0.2)));
	}

	@Test
	void wallFacingMinusX() {
		assertTrue(passes(wall(2, false), 64, new Body(10.1, 64.0, 20.2, 10.7, 65.8, 20.8, 0.2, 0, 0)));
		assertTrue(passes(wall(2, false), 64, new Body(10.4, 64.0, 20.2, 11.0, 65.8, 20.8, 0, 0, 0)));
		assertFalse(passes(wall(2, false), 64, new Body(10.1, 64.0, 20.7, 10.7, 65.8, 21.3, 0.2, 0, 0)));
	}

	@Test
	void wallFacingMinusZ() {
		assertTrue(passes(wall(3, false), 64, new Body(10.2, 64.0, 20.1, 10.8, 65.8, 20.7, 0, 0, 0.2)));
		assertFalse(passes(wall(3, false), 64, new Body(10.2, 64.0, 20.1, 10.8, 65.8, 20.7, 0, 0, -0.2)));
	}

	@Test
	void wallFacingPlusX() {
		assertTrue(passes(wall(4, false), 64, new Body(10.3, 64.0, 20.2, 10.9, 65.8, 20.8, -0.2, 0, 0)));
		assertTrue(passes(wall(4, false), 64, new Body(10.0, 64.0, 20.2, 10.6, 65.8, 20.8, 0, 0, 0)));
		assertFalse(passes(wall(4, false), 64, new Body(10.3, 64.0, 20.2, 10.9, 65.8, 20.8, -0.1, 0, 0)));
	}

	@Test
	void theTopCellOfEveryWallTypeChecksTheHead() {
		assertTrue(passes(wall(2, true), 65, new Body(10.1, 64.0, 20.2, 10.7, 65.8, 20.8, 0.2, 0, 0)));
		assertFalse(passes(wall(2, true), 65, new Body(10.1, 64.4, 20.2, 10.7, 66.2, 20.8, 0.2, 0, 0)));
		assertTrue(passes(wall(3, true), 65, new Body(10.2, 64.0, 20.1, 10.8, 65.8, 20.7, 0, 0, 0.2)));
		assertFalse(passes(wall(3, true), 65, new Body(10.2, 64.4, 20.1, 10.8, 66.2, 20.7, 0, 0, 0.2)));
		assertTrue(passes(wall(4, true), 65, new Body(10.3, 64.0, 20.2, 10.9, 65.8, 20.8, -0.2, 0, 0)));
		assertFalse(passes(wall(4, true), 65, new Body(10.3, 64.4, 20.2, 10.9, 66.2, 20.8, -0.2, 0, 0)));
	}

	@Test
	void anUnknownSetOrWallTypeFallsBackToX() {
		PortalPlane unknownSet = new PortalPlane(3, 1, false);
		assertEquals(new Column(10, 10, 10, 10, 10, 10), TravelRule.column(unknownSet, 10, 64, 20));
		assertEquals(new Column(10, 64, 10, 10, 65, 10), TravelRule.column(wall(5, false), 10, 64, 20));
		assertFalse(passes(unknownSet, 64, new Body(10.2, 64.0, 20.2, 10.8, 65.8, 20.8, 0, -0.6, 0)));
		assertFalse(passes(wall(5, false), 64, new Body(10.2, 64.0, 20.2, 10.8, 65.8, 20.8, -0.2, 0, -0.2)));
	}
}
