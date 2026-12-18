package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TurretRule.Opening;

/**
 * What a turret sees through a pair of wall portals. The expected borders were stepped apart from the
 * rule, with the sums of the original. The portals are at (10, 64, 20) and (30, 70, 40).
 */
class TurretSightTest {
	private static final double COW = 1.4;
	private static final double CLOSE = 1.0E-4;

	/**
	 * The turret stands 4 blocks out of the entry's middle and 0.7 aside, to +x or +z, and the creature
	 * 3 blocks out of the exit's: the two borders, from the middle of the exit's cell towards +x or +z.
	 */
	@Test
	void theWindowTurnsWithThePairOfWalls() {
		double[][] borders = {
				{1, 1, -0.175, 1.225}, {1, 2, -0.175, 1.225}, {1, 3, -1.225, 0.175}, {1, 4, -1.225, 0.175},
				{2, 1, -0.175, 1.225}, {2, 2, -0.175, 1.225}, {2, 3, -1.225, 0.175}, {2, 4, -1.225, 0.175},
				{3, 1, -1.225, 0.175}, {3, 2, -1.225, 0.175}, {3, 3, -0.175, 1.225}, {3, 4, -0.175, 1.225},
				{4, 1, -1.225, 0.175}, {4, 2, -1.225, 0.175}, {4, 3, -0.175, 1.225}, {4, 4, -0.175, 1.225}};
		for (double[] row : borders) {
			int in = (int) row[0];
			int out = (int) row[1];
			String pair = in + " to " + out;
			assertTrue(sees(in, out, 0.7, row[2] + CLOSE), pair + ", inside the low border");
			assertFalse(sees(in, out, 0.7, row[2] - CLOSE), pair + ", outside the low border");
			assertTrue(sees(in, out, 0.7, row[3] - CLOSE), pair + ", inside the high border");
			assertFalse(sees(in, out, 0.7, row[3] + CLOSE), pair + ", outside the high border");
		}
	}

	/** The lines past the bottom and the top of the portal are carried on; a box that touches the band is seen. */
	@Test
	void theCreaturesBoxHasToTouchTheBand() {
		assertFalse(seesAt(67.55), "its top at 68.95, the band from 68.977");
		assertTrue(seesAt(67.6), "its top at 69.0, the band from 68.986");
		assertTrue(seesAt(70.0), "on the portal's level");
		assertTrue(seesAt(72.95), "its feet below the band's end at 72.980");
		assertFalse(seesAt(73.0), "its feet above the band's end at 72.988");
	}

	/** In the portal's plane nothing is seen: beside the portal, and at its very side, where the quotient is 0 / 0. */
	@Test
	void aTurretInThePortalsPlaneSeesNothing() {
		Opening in = new Opening(10, 64, 20, 1);
		Opening out = new Opening(30, 70, 40, 1);
		double plane = in.middle().z();
		for (double x : new double[] {12.5, 8.5, in.middle().x() + 0.4, in.middle().x() - 0.4}) {
			assertFalse(TurretRule.seenThrough(in, out, new Point(x, 64.0, plane), 64.98, new Point(30.5, 70.0, 43.05), 71.4), "turret at x " + x);
		}
	}

	@Test
	void thePortalsMiddleAndAimAreOffItsWall() {
		assertEquals(new Point(10.5, 64.5, 20.05), new Opening(10, 64, 20, 1).middle());
		assertEquals(new Point(10.95, 64.5, 20.5), new Opening(10, 64, 20, 2).middle());
		assertEquals(new Point(10.5, 64.5, 20.95), new Opening(10, 64, 20, 3).middle());
		assertEquals(new Point(10.05, 64.5, 20.5), new Opening(10, 64, 20, 4).middle());
		assertEquals(new Point(10.05, 65.0, 20.5), new Opening(10, 64, 20, 4).aim());
	}

	/** 4 blocks to the entry's middle and 3 from the exit's. */
	@Test
	void theWayIsTheSumOfItsTwoParts() {
		Opening in = new Opening(10, 64, 20, 1);
		Opening out = new Opening(30, 70, 40, 4);
		assertEquals(7.0, TurretRule.wayThrough(in, out, new Point(10.5, 64.5, 24.05), new Point(33.05, 70.5, 40.5)), 1.0E-9);
	}

	@Test
	void theConeToAPortalIsNarrowerThanToACreature() {
		assertTrue(looks(48.5));
		assertFalse(looks(48.7));
	}

	private static boolean looks(double yaw) {
		return TurretRule.inCone(TurretRule.PORTAL_CONE, 0.0F, 0.0F, -Math.sin(Math.toRadians(yaw)), 0.0, Math.cos(Math.toRadians(yaw)));
	}

	/** Whether a cow {@code side} off the middle of the exit, on its level, is seen by a turret {@code aside} off the entry's. */
	private static boolean sees(int typeIn, int typeOut, double aside, double side) {
		Opening in = new Opening(10, 64, 20, typeIn);
		Opening out = new Opening(30, 70, 40, typeOut);
		Point feet = before(out, 3.0, side, 70.0);
		return TurretRule.seenThrough(in, out, before(in, 4.0, aside, 64.0), 64.0 + TurretRule.EYE_HEIGHT, feet, feet.y() + COW);
	}

	/** Whether a cow with its feet at {@code y}, straight out of the exit, is seen by a turret straight before the entry. */
	private static boolean seesAt(double y) {
		Opening in = new Opening(10, 64, 20, 1);
		Opening out = new Opening(30, 70, 40, 1);
		return TurretRule.seenThrough(in, out, before(in, 4.0, 0.0, 64.0), 64.0 + TurretRule.EYE_HEIGHT, before(out, 3.0, 0.0, y), y + COW);
	}

	private static Point before(Opening portal, double away, double aside, double y) {
		Point middle = portal.middle();
		return switch (portal.type()) {
			case 1 -> new Point(middle.x() + aside, y, middle.z() + away);
			case 2 -> new Point(middle.x() - away, y, middle.z() + aside);
			case 3 -> new Point(middle.x() + aside, y, middle.z() - away);
			default -> new Point(middle.x() + away, y, middle.z() + aside);
		};
	}
}
