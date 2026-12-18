package com.goodoldtimes.portalgun.rule;

import static com.goodoldtimes.portalgun.rule.PortalPlane.CEILING;
import static com.goodoldtimes.portalgun.rule.PortalPlane.FLOOR;
import static com.goodoldtimes.portalgun.rule.PortalPlane.WALL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;
import com.goodoldtimes.portalgun.rule.PlateRule.Launch;
import com.goodoldtimes.portalgun.rule.TravelRule.Body;
import org.junit.jupiter.api.Test;

/** The launch plate; the speeds were stepped in jshell from the original statements. */
class PlateRuleTest {
	private static final double EPSILON = 1.0E-12;

	private static void assertLaunch(double vx, double vy, double vz, Launch launch) {
		assertEquals(vx, launch.vx(), EPSILON);
		assertEquals(vy, launch.vy(), EPSILON);
		assertEquals(vz, launch.vz(), EPSILON);
	}

	/** A body 0.6 wide and 1.8 high around (x, z). */
	private static Body body(double x, double feetY, double z, double vx, double vy, double vz) {
		return new Body(x - 0.3, feetY, z - 0.3, x + 0.3, feetY + 1.8, z + 0.3, vx, vy, vz);
	}

	@Test
	void livingThingLaunchSpeeds() {
		assertLaunch(0.0, 1.5, -2.94, PlateRule.launch(FLOOR, 1, 3, 3, true));
		assertLaunch(-2.94, 1.5, 0.0, PlateRule.launch(FLOOR, 2, 3, 3, true));
		assertLaunch(0.0, 1.5, 2.94, PlateRule.launch(FLOOR, 3, 3, 3, true));
		assertLaunch(2.94, 1.5, 0.0, PlateRule.launch(FLOOR, 4, 3, 3, true));
		assertLaunch(4.9, 0.5, 0.0, PlateRule.launch(FLOOR, 4, 5, 1, true));
	}

	@Test
	void aLivingThingInTheAirTakesOneTickOfGravityAndDrag() {
		assertLaunch(0.0, 1.3916000270843505, 2.6754000771045683, PlateRule.afterAirTick(PlateRule.launch(FLOOR, 3, 3, 3, true)));
		assertLaunch(0.0, -1.5484000301361085, 2.6754000771045683, PlateRule.afterAirTick(PlateRule.launch(CEILING, 3, 3, 3, true)));
	}

	@Test
	void anItemLaunchSpeeds() {
		assertLaunch(0.0, 1.08, 0.9702, PlateRule.launch(FLOOR, 3, 3, 3, false));
		assertLaunch(1.617, 0.0, 0.0, PlateRule.launch(WALL, 4, 5, 0, false));
	}

	@Test
	void aCeilingPlatePushesDown() {
		assertLaunch(0.0, -1.5, 2.94, PlateRule.launch(CEILING, 3, 3, 3, true));
	}

	@Test
	void aWallPlatePushesAwayFromItsWall() {
		assertLaunch(0.0, 1.5, 2.94, PlateRule.launch(WALL, 1, 3, 3, true));
		assertLaunch(-2.94, 1.5, 0.0, PlateRule.launch(WALL, 2, 3, 3, true));
		assertLaunch(0.0, 1.5, -2.94, PlateRule.launch(WALL, 3, 3, 3, true));
		assertLaunch(2.94, 1.5, 0.0, PlateRule.launch(WALL, 4, 3, 3, true));
	}

	@Test
	void theSecondCellFollowsTheYawOnFloorsAndCeilings() {
		Pos clicked = new Pos(10, 64, 10);
		for (int face = 0; face <= 1; face++) {
			assertEquals(new Pos(10, 64, 11), PlateRule.secondCell(face, clicked, 0.0F, -30.0F));
			assertEquals(new Pos(9, 64, 10), PlateRule.secondCell(face, clicked, 90.0F, 30.0F));
			assertEquals(new Pos(10, 64, 9), PlateRule.secondCell(face, clicked, 180.0F, 0.0F));
			assertEquals(new Pos(11, 64, 10), PlateRule.secondCell(face, clicked, -90.0F, 0.0F));
		}
	}

	@Test
	void theYawDirectionSplitsOnTheDiagonals() {
		assertEquals(1, PlateRule.yawDirection(44.9F));
		assertEquals(2, PlateRule.yawDirection(45.0F));
		assertEquals(1, PlateRule.yawDirection(-45.0F));
		assertEquals(0, PlateRule.yawDirection(-45.1F));
	}

	@Test
	void theSecondCellFollowsThePitchOnWalls() {
		Pos clicked = new Pos(10, 64, 10);
		assertEquals(new Pos(10, 65, 10), PlateRule.secondCell(3, clicked, 180.0F, -0.1F));
		assertEquals(new Pos(10, 63, 10), PlateRule.secondCell(3, clicked, 180.0F, 0.0F));
		assertEquals(new Pos(10, 63, 10), PlateRule.secondCell(3, clicked, 180.0F, 20.0F));
	}

	@Test
	void thePlaneFollowsTheLookAndTheFace() {
		for (int direction = 0; direction <= 3; direction++) {
			assertEquals(new PortalPlane(CEILING, 4 - direction, false), PlateRule.plane(0, direction, true));
			assertEquals(new PortalPlane(FLOOR, 4 - direction, true), PlateRule.plane(1, direction, false));
		}
		assertEquals(new PortalPlane(WALL, 3, true), PlateRule.plane(2, 0, true));
		assertEquals(new PortalPlane(WALL, 1, true), PlateRule.plane(3, 0, true));
		assertEquals(new PortalPlane(WALL, 2, true), PlateRule.plane(4, 0, true));
		assertEquals(new PortalPlane(WALL, 4, false), PlateRule.plane(5, 0, false));
	}

	@Test
	void aCellStaysOnADryOpaqueSupport() {
		assertTrue(PlateRule.canStay(true, false, true, false));
		assertFalse(PlateRule.canStay(false, false, true, false));
		assertFalse(PlateRule.canStay(true, true, true, false));
		assertFalse(PlateRule.canStay(true, false, true, true));
		assertTrue(PlateRule.canStay(true, false, false, true));
	}

	@Test
	void aFloorPlateTakesWhatIsLowOrFallsIntoIt() {
		PortalPlane floor = new PortalPlane(FLOOR, 1, false);
		assertTrue(PlateRule.suitable(floor, false, 0, 64, 0, body(0.5, 64.0, 0.5, 0, 0, 0)));
		assertTrue(PlateRule.suitable(floor, false, 0, 64, 0, body(0.5, 64.125, 0.5, 0, 0.1, 0)));
		assertFalse(PlateRule.suitable(floor, false, 0, 64, 0, body(0.5, 64.25, 0.5, 0, 0, 0)));
		assertTrue(PlateRule.suitable(floor, false, 0, 64, 0, body(0.5, 64.25, 0.5, 0, -0.3, 0)));
		assertFalse(PlateRule.suitable(floor, false, 0, 64, 0, body(0.5, 64.25, 0.5, 0, -0.2, 0)));
		assertFalse(PlateRule.suitable(floor, false, 0, 64, 0, body(1.0, 64.0, 1.0, 0, 0, 0)));
	}

	@Test
	void aWallPlateTakesWhatWalksIntoIt() {
		PortalPlane wall = new PortalPlane(WALL, 1, true);
		assertTrue(PlateRule.suitable(wall, false, 0, 64, 0, body(0.5, 64.0, 0.5, 0, 0, -0.2)));
		assertFalse(PlateRule.suitable(wall, false, 0, 64, 0, body(0.5, 64.0, 0.5, 0, 0, 0)));
		assertFalse(PlateRule.suitable(wall, true, 0, 64, 0, body(0.5, 64.0, 0.5, 0, 0, -0.2)));
		assertTrue(PlateRule.suitable(wall, true, 0, 65, 0, body(0.5, 64.0, 0.5, 0, 0, -0.2)));
	}

	@Test
	void aBodyOnTheGroundIsLiftedFirst() {
		assertEquals(0.12, PlateRule.lift(FLOOR, true));
		assertEquals(0.3501, PlateRule.lift(WALL, true));
		assertEquals(0.0, PlateRule.lift(CEILING, true));
		assertEquals(0.0, PlateRule.lift(FLOOR, false));
		assertEquals(0.0, PlateRule.lift(WALL, false));
	}

	@Test
	void onlyAPlateThatNeedsPowerWaitsForIt() {
		assertTrue(PlateRule.needsPowerMet(false, false));
		assertTrue(PlateRule.needsPowerMet(true, true));
		assertFalse(PlateRule.needsPowerMet(true, false));
	}

	@Test
	void aWallPlateHasNoHorizontalZero() {
		assertTrue(PlateRule.axisUnused(WALL, true));
		assertFalse(PlateRule.axisUnused(WALL, false));
		assertStrengths(WALL, true, 1);
		assertStrengths(WALL, false, 0);
	}

	@Test
	void aFloorOrCeilingPlateHasNoVerticalZero() {
		for (int set : new int[] {CEILING, FLOOR}) {
			assertTrue(PlateRule.axisUnused(set, false));
			assertFalse(PlateRule.axisUnused(set, true));
			assertStrengths(set, false, 1);
			assertStrengths(set, true, 0);
		}
	}

	private static void assertStrengths(int set, boolean horizontalAxis, int lowest) {
		for (int strength = -1; strength <= PlateRule.MAX + 1; strength++) {
			assertEquals(strength >= lowest && strength <= PlateRule.MAX,
					PlateRule.allowsStrength(set, horizontalAxis, strength));
		}
	}
}
