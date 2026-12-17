package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The moon portal: the aim, the picks and the pull. Expected numbers stepped in jshell from the original statements. */
class MoonRuleTest {
	private static void assertPoint(double x, double y, double z, Point point) {
		assertEquals(x, point.x(), 1.0E-6);
		assertEquals(y, point.y(), 1.0E-6);
		assertEquals(z, point.z(), 1.0E-6);
	}

	@Test
	void midnightAimIsStraightUp() {
		assertEquals(-90.76923, MoonRule.moonPitch(0.5), 1.0E-4);
		assertTrue(MoonRule.aimed(0.5, -90.0F, -90.0F));
		assertTrue(MoonRule.aimed(0.5, 10.0F, -90.0F), "nearly any side");
		assertFalse(MoonRule.aimed(0.5, -90.0F, -85.0F));
	}

	@Test
	void theNightRunsFrom26To74() {
		// 0.26F is a hair under 0.26 and 0.74F a hair over 0.74: both are out, the next float inward is in.
		assertFalse(MoonRule.aimed(0.26F, -90.0F, -4.0F));
		assertFalse(MoonRule.aimed(0.26, -90.0F, -4.0F), "a double is read as the float it rounds to");
		assertTrue(MoonRule.aimed(Math.nextUp(0.26F), -90.0F, -4.0F));
		assertFalse(MoonRule.aimed(0.74F, 90.0F, -4.0F));
		assertTrue(MoonRule.aimed(Math.nextDown(0.74F), 90.0F, -4.0F));
	}

	@Test
	void noAimByDay() {
		assertFalse(MoonRule.aimed(0.0, -90.0F, -4.0F));
		assertFalse(MoonRule.aimed(0.1, -90.0F, -90.0F));
		assertFalse(MoonRule.aimed(0.9, 90.0F, -4.0F));
	}

	@Test
	void theMoonChangesSideAtMidnight() {
		assertEquals(270.0F, MoonRule.moonYaw(0.5, 1.0F));
		assertEquals(-90.0F, MoonRule.moonYaw(0.5, 0.0F));
		assertEquals(90.0F, MoonRule.moonYaw(0.51, 1.0F));
		assertEquals(-270.0F, MoonRule.moonYaw(0.51, 0.0F));
		assertFalse(MoonRule.aimed(0.30, 90.0F, -18.46F), "the other side before midnight");
		assertFalse(MoonRule.aimed(0.70, -90.0F, -18.46F), "the other side after midnight");
	}

	@Test
	void yawWindowIsWiderAfterMidnight() {
		assertEquals(4.38295, MoonRule.yawTolerance(0.30), 1.0E-4);
		assertEquals(31.43802, MoonRule.yawTolerance(0.70), 1.0E-4);
		assertTrue(MoonRule.aimed(0.30, -94.3F, -18.46F));
		assertFalse(MoonRule.aimed(0.30, -94.5F, -18.46F));
		assertTrue(MoonRule.aimed(0.30, 274.3F, -18.46F));
		assertTrue(MoonRule.aimed(0.30, 634.3F, -18.46F), "one turn more");
		assertTrue(MoonRule.aimed(0.70, 121.4F, -18.46F));
		assertFalse(MoonRule.aimed(0.70, 121.5F, -18.46F));
		assertTrue(MoonRule.aimed(0.70, -238.6F, -18.46F));
	}

	@Test
	void theYawWindowStepsNearMidnight() {
		assertEquals(10.37840, MoonRule.yawTolerance(0.475), 1.0E-3);
		assertEquals(24.72889, MoonRule.yawTolerance(0.48), 1.0E-3);
		assertEquals(46.70004, MoonRule.yawTolerance(0.49), 1.0E-3);
		assertEquals(61.23161, MoonRule.yawTolerance(0.495), 1.0E-3);
		assertEquals(276.22372, MoonRule.yawTolerance(0.5), 1.0E-3);
		assertEquals(66.53898, MoonRule.yawTolerance(0.505), 1.0E-3);
	}

	@Test
	void thePitchWindowIsTwoAndAHalfDegrees() {
		assertTrue(MoonRule.aimed(0.30, -90.0F, -20.9F));
		assertFalse(MoonRule.aimed(0.30, -90.0F, -21.0F));
		assertTrue(MoonRule.aimed(0.30, -90.0F, -16.0F));
		assertFalse(MoonRule.aimed(0.30, -90.0F, -15.9F));
	}

	@Test
	void aPickInsideTheRadiusIsKept() {
		assertEquals(Optional.of(new Pos(-2, 5, 3)), MoonRule.pick(PortalPlane.FLOOR, 1, 2, 5, 3, true, false, false));
		assertEquals(Optional.of(new Pos(0, 7, 0)), MoonRule.pick(PortalPlane.FLOOR, 1, 0, 7, 0, false, false, false));
	}

	@Test
	void aPickBeyondTheRadiusOrOnTheCellIsNone() {
		assertEquals(Optional.empty(), MoonRule.pick(PortalPlane.FLOOR, 1, 0, 8, 0, false, false, false));
		assertEquals(Optional.empty(), MoonRule.pick(PortalPlane.FLOOR, 1, 5, 5, 3, false, false, false));
		assertEquals(Optional.empty(), MoonRule.pick(PortalPlane.FLOOR, 1, 0, 0, 0, true, true, true));
	}

	@Test
	void theFacedAxisIgnoresItsSign() {
		for (boolean negative : new boolean[] {false, true}) {
			assertEquals(new Pos(1, -2, 3), MoonRule.pick(PortalPlane.CEILING, 1, 1, 2, 3, false, negative, false).orElseThrow());
			assertEquals(new Pos(1, 2, 3), MoonRule.pick(PortalPlane.FLOOR, 1, 1, 2, 3, false, negative, false).orElseThrow());
			assertEquals(new Pos(-1, -2, 3), MoonRule.pick(PortalPlane.WALL, 1, 1, 2, 3, true, true, negative).orElseThrow());
			assertEquals(new Pos(-1, 2, -3), MoonRule.pick(PortalPlane.WALL, 2, 1, 2, 3, negative, false, true).orElseThrow());
			assertEquals(new Pos(1, 2, -3), MoonRule.pick(PortalPlane.WALL, 3, 1, 2, 3, false, false, negative).orElseThrow());
			assertEquals(new Pos(1, -2, -3), MoonRule.pick(PortalPlane.WALL, 4, 1, 2, 3, negative, true, true).orElseThrow());
		}
	}

	@Test
	void thePullSetsTheSpeed() {
		Point first = MoonRule.pull(3.0, 0.0, -4.0, 5.0, 0.0, 0.0, 0.0);
		assertPoint(0.45, 0.0, -0.6, first);
		double dx = 3.0 - first.x();
		double dz = -4.0 - first.z();
		assertPoint(0.3705882, 0.0, -0.4941176, MoonRule.pull(dx, 0.0, dz, Math.sqrt(dx * dx + dz * dz), first.x(), first.y(), first.z()));
		assertPoint(0.125, 0.625, 0.5, MoonRule.pull(1.0, 2.0, 2.0, 3.0, 0.5, -0.5, 0.0));
	}

	@Test
	void noDistanceCountsAsAHundredthOfTheRadius() {
		assertPoint(-2.0, 1.0, 0.0, MoonRule.pull(0.0, 0.0, 0.0, 0.0, 0.2, -0.1, 0.0));
	}
}
