package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.portalgun.rule.PortalPlane;

/**
 * The camera of a portal's image. The expected numbers were printed by stepping the 1.2.5 mod's
 * statements and the 1.2.5 camera transform in jshell.
 */
class PortalViewCameraTest {
	/**
	 * Degrees and blocks: the 1.2.5 game reads sines from a table of 65536 steps, ours are exact, so
	 * directions differ by some hundredths of a degree.
	 */
	private static final double ANGLE = 0.05;
	private static final double PLACE = 0.001;
	private static final double VECTOR = 0.001;

	private static final PortalPlane WALL_SOUTH = new PortalPlane(PortalPlane.WALL, 1, false);
	private static final PortalPlane WALL_WEST = new PortalPlane(PortalPlane.WALL, 2, false);
	private static final PortalPlane WALL_NORTH = new PortalPlane(PortalPlane.WALL, 3, false);
	private static final PortalPlane WALL_EAST = new PortalPlane(PortalPlane.WALL, 4, false);
	private static final PortalPlane FLOOR = new PortalPlane(PortalPlane.FLOOR, 1, false);
	private static final PortalPlane FLOOR_WEST = new PortalPlane(PortalPlane.FLOOR, 2, false);
	private static final PortalPlane CEILING = new PortalPlane(PortalPlane.CEILING, 1, false);
	private static final PortalPlane CEILING_EAST = new PortalPlane(PortalPlane.CEILING, 4, false);

	/** Eyes before a wall portal facing +z whose bottom cell is (0, 64, 0). */
	private static final double[] FRONT = {0.5, 65.5, 4.0};
	private static final double[] OBLIQUE = {1.5, 66.0, 4.0};
	private static final double[] FAR_TO_THE_SIDE = {10.5, 65.5, 2.0};
	private static final double[] FAR_ABOVE = {0.5, 75.5, 2.0};

	/** The camera at the exit portal with its bottom cell at (10, 70, 20), for an entry at (0, 64, 0). */
	private static PortalViewCamera.Pose camera(PortalPlane in, PortalPlane out, double[] eye) {
		return PortalViewCamera.camera(in, 0, 64, 0, out, 10, 70, 20, eye[0], eye[1], eye[2]);
	}

	private static void assertPose(PortalViewCamera.Pose pose, double x, double y, double z, double yaw, double pitch, int roll, int turn) {
		assertEquals(x, pose.x(), PLACE, "x");
		assertEquals(y, pose.y(), PLACE, "y");
		assertEquals(z, pose.z(), PLACE, "z");
		assertEquals(yaw, pose.yaw(), ANGLE, "yaw");
		assertEquals(pitch, pose.pitch(), ANGLE, "pitch");
		assertEquals(roll, pose.roll(), "roll");
		assertEquals(turn, pose.turn(), "turn");
	}

	/** Also checks that the two vectors are unit and perpendicular. */
	private static void assertVectors(PortalViewCamera.Pose pose, double... expected) {
		double[] actual = PortalViewCamera.forwardAndUp(pose);
		assertEquals(6, actual.length);
		for (int i = 0; i < expected.length; i++) {
			assertEquals(expected[i], actual[i], VECTOR, "component " + i);
		}
		assertEquals(1.0, actual[0] * actual[0] + actual[1] * actual[1] + actual[2] * actual[2], 1.0E-9, "forward is unit");
		assertEquals(1.0, actual[3] * actual[3] + actual[4] * actual[4] + actual[5] * actual[5], 1.0E-9, "up is unit");
		assertEquals(0.0, actual[0] * actual[3] + actual[1] * actual[4] + actual[2] * actual[5], 1.0E-9, "perpendicular");
	}

	@Test
	void straightInFrontOfAWallLooksStraightOutOfTheOtherWall() {
		PortalViewCamera.Pose facing = camera(WALL_SOUTH, WALL_NORTH, FRONT);
		assertPose(facing, 10.5, 71.5, 21.0, 180.035, 0.0, 0, 0);
		assertVectors(facing, 0.0006, 0.0, -1.0, 0.0, 1.0, 0.0);

		PortalViewCamera.Pose sideBySide = camera(WALL_SOUTH, WALL_SOUTH, FRONT);
		assertPose(sideBySide, 10.5, 71.5, 20.0, 0.040, 0.0, 0, 0);
		assertVectors(sideBySide, -0.0007, 0.0, 1.0, 0.0, 1.0, 0.0);

		assertPose(camera(WALL_SOUTH, WALL_WEST, FRONT), 11.0, 71.5, 20.5, 90.035, 0.0, 0, 0);
		assertPose(camera(WALL_SOUTH, WALL_EAST, FRONT), 10.0, 71.5, 20.5001, 270.029, 0.0, 0, 0);
	}

	@Test
	void theWallExitFollowsTheViewersDirection() {
		PortalViewCamera.Pose facing = camera(WALL_SOUTH, WALL_NORTH, OBLIQUE);
		assertPose(facing, 10.5, 71.5, 21.0, 165.998, 6.914, 0, 0);
		assertVectors(facing, -0.2402, -0.1204, -0.9632, -0.0291, 0.9927, -0.1168);

		PortalViewCamera.Pose sideBySide = camera(WALL_SOUTH, WALL_SOUTH, OBLIQUE);
		assertPose(sideBySide, 10.5, 71.5, 20.0, -13.996, 6.914, 0, 0);
		assertVectors(sideBySide, 0.2401, -0.1204, 0.9633, 0.0291, 0.9927, 0.1168);

		assertVectors(camera(WALL_SOUTH, WALL_WEST, OBLIQUE), -0.9632, -0.1204, 0.2402, -0.1168, 0.9927, 0.0291);
		assertVectors(camera(WALL_SOUTH, WALL_EAST, OBLIQUE), 0.9632, -0.1204, -0.2403, 0.1168, 0.9927, -0.0291);
	}

	@Test
	void theEyeOfAWallExitIsOneAndAHalfAboveTheBottomCellsFloor() {
		for (PortalPlane wall : new PortalPlane[] {WALL_SOUTH, WALL_WEST, WALL_NORTH, WALL_EAST}) {
			assertEquals(70 + 1.5, camera(WALL_SOUTH, wall, FRONT).y(), 1.0E-9, wall.toString());
		}
	}

	@Test
	void farToOneSideTheYawIsHeldAt35DegreesFromStraight() {
		assertEquals(180.0F - 35.0F, camera(WALL_SOUTH, WALL_NORTH, FAR_TO_THE_SIDE).yaw());
		assertEquals(-35.0F, camera(WALL_SOUTH, WALL_SOUTH, FAR_TO_THE_SIDE).yaw());
		assertEquals(90.0F - 35.0F, camera(WALL_SOUTH, WALL_WEST, FAR_TO_THE_SIDE).yaw());
		assertEquals(270.0F - 35.0F, camera(WALL_SOUTH, WALL_EAST, FAR_TO_THE_SIDE).yaw());
		assertEquals(-35.0F, camera(WALL_SOUTH, FLOOR, FAR_TO_THE_SIDE).yaw());
		assertEquals(35.0F, camera(WALL_SOUTH, CEILING, FAR_TO_THE_SIDE).yaw());
		assertVectors(camera(WALL_SOUTH, WALL_NORTH, FAR_TO_THE_SIDE), -0.5736, 0.0, -0.8192, 0.0, 1.0, 0.0);
	}

	@Test
	void farAboveThePitchIsHeldAt17Degrees() {
		PortalViewCamera.Pose facing = camera(WALL_SOUTH, WALL_NORTH, FAR_ABOVE);
		assertEquals(17.0F, facing.pitch());
		assertVectors(facing, 0.0006, -0.2924, -0.9563, 0.0002, 0.9563, -0.2924);
		assertEquals(17.0F, camera(WALL_SOUTH, WALL_SOUTH, FAR_ABOVE).pitch());
		PortalViewCamera.Pose floor = camera(WALL_SOUTH, FLOOR, FAR_ABOVE);
		assertEquals(17.0F, floor.pitch());
		assertVectors(floor, 0.0005, 0.9563, 0.2924, 0.0001, 0.2924, -0.9563);
	}

	@Test
	void theFloorExitLooksUpFromBelowTheFloor() {
		PortalViewCamera.Pose front = camera(WALL_SOUTH, FLOOR, FRONT);
		assertPose(front, 10.5, 69.62, 19.5, 0.0, 0.0, 0, 90);
		assertVectors(front, 0.0, 1.0, 0.0, 0.0, 0.0, -1.0);

		PortalViewCamera.Pose oblique = camera(WALL_SOUTH, FLOOR, OBLIQUE);
		assertPose(oblique, 10.5, 69.62, 19.5, -14.037, 7.124, 0, 90);
		assertVectors(oblique, 0.2407, 0.9627, 0.1240, 0.0301, 0.1203, -0.9923);

		PortalViewCamera.Pose rolled = camera(WALL_SOUTH, FLOOR_WEST, OBLIQUE);
		assertPose(rolled, 11.5, 69.62, 20.5, 7.122, 14.038, 1, 90);
		assertVectors(rolled, -0.1203, 0.9627, 0.2426, 0.9923, 0.1240, 0.0);
	}

	@Test
	void theCeilingExitLooksDownWithAFixedPitch() {
		for (double[] eye : new double[][] {FRONT, OBLIQUE, FAR_TO_THE_SIDE, FAR_ABOVE}) {
			assertEquals(-15.0F, camera(WALL_SOUTH, CEILING, eye).pitch());
			assertEquals(-15.0F, camera(WALL_SOUTH, CEILING_EAST, eye).pitch());
		}
		PortalViewCamera.Pose front = camera(WALL_SOUTH, CEILING, FRONT);
		assertPose(front, 10.5, 71.62, 19.5, 0.0, -15.0, 0, -90);
		assertVectors(front, 0.0, -0.9659, 0.2588, 0.0, 0.2588, 0.9659);

		assertVectors(camera(WALL_SOUTH, CEILING, OBLIQUE), -0.2343, -0.9371, 0.2588, 0.0628, 0.2511, 0.9659);

		PortalViewCamera.Pose rolled = camera(WALL_SOUTH, CEILING_EAST, OBLIQUE);
		assertPose(rolled, 9.5, 71.62, 20.5002, -7.124, -15.0, 3, -90);
		assertVectors(rolled, 0.1198, -0.9585, 0.2588, -0.9923, -0.1240, 0.0);
	}

	@Test
	void aFloorEntryLeadsStraightOutOfTheWall() {
		PortalViewCamera.Pose front = camera(FLOOR, WALL_SOUTH, new double[] {0.5, 68.0, -0.5});
		assertPose(front, 10.5, 71.5, 20.0, 0.040, 0.0, 0, 0);
		assertVectors(front, -0.0007, 0.0, 1.0, 0.0, 1.0, 0.0);

		PortalViewCamera.Pose oblique = camera(FLOOR, WALL_SOUTH, new double[] {1.5, 68.0, 0.0});
		assertPose(oblique, 10.5, 71.5, 20.0, -13.996, -6.915, 0, 0);
		assertVectors(oblique, 0.2401, 0.1204, 0.9633, -0.0291, 0.9927, -0.1168);

		assertEquals(-35.0F, camera(FLOOR, WALL_SOUTH, new double[] {10.5, 65.0, -0.5}).yaw());
		assertEquals(-17.0F, camera(FLOOR, WALL_SOUTH, new double[] {0.5, 65.0, 9.5}).pitch());
		assertEquals(17.0F, camera(FLOOR, WALL_SOUTH, new double[] {0.5, 65.0, -10.5}).pitch());
	}
}
