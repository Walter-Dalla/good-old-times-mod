package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

	@Test
	void aWallExitSpans138DegreesAndShowsEverything() {
		for (PortalPlane wall : new PortalPlane[] {WALL_SOUTH, WALL_WEST, WALL_NORTH, WALL_EAST}) {
			assertEquals(138.0F, PortalViewCamera.fieldOfView(wall));
			assertFalse(PortalViewCamera.terrainOnly(wall));
		}
	}

	@Test
	void aFloorOrCeilingExitSpans90DegreesAndShowsOnlyTerrain() {
		for (PortalPlane turned : new PortalPlane[] {FLOOR, FLOOR_WEST, CEILING, CEILING_EAST}) {
			assertEquals(90.0F, PortalViewCamera.fieldOfView(turned));
			assertTrue(PortalViewCamera.terrainOnly(turned));
		}
	}

	@Test
	void theImageIsTheLower1355RowsOfTheProjection() {
		assertEquals(683.0F / 2048.0F, PortalViewCamera.aspect());
		float[] crop = PortalViewCamera.crop();
		assertEquals(1.0F, crop[0]);
		assertEquals(0.0F, crop[2]);
		assertEquals(-1.0F, -1.0F * crop[1] + crop[3], 1.0E-6F);
		assertEquals(1.0F, (2.0F * 1355.0F / 2048.0F - 1.0F) * crop[1] + crop[3], 1.0E-6F);
		// The camera's axis, y = 0 of the projection, as a fraction of the image's height.
		assertEquals((crop[3] + 1.0F) / 2.0F, PortalViewCamera.horizon(), 1.0E-6F);
		assertEquals(1024.0F / 1355.0F, PortalViewCamera.horizon(), 1.0E-6F);
	}

	/** The values {@code PortalRenderer} aims its ray at. */
	@Test
	void theCentreSitsNearTheSupportingBlock() {
		assertCentre(WALL_SOUTH, 0.5, 0.5, 0.05);
		assertCentre(WALL_WEST, 0.95, 0.5, 0.5);
		assertCentre(WALL_NORTH, 0.5, 0.5, 0.95);
		assertCentre(WALL_EAST, 0.05, 0.5, 0.5);
		for (int type = 1; type <= 4; type++) {
			assertCentre(new PortalPlane(PortalPlane.FLOOR, type, false), 0.5, 0.05, 0.5);
			assertCentre(new PortalPlane(PortalPlane.CEILING, type, false), 0.5, 0.95, 0.5);
		}
	}

	private static void assertCentre(PortalPlane plane, double x, double y, double z) {
		assertArrayEquals(new double[] {x, y, z}, PortalViewCamera.centre(plane), 1.0E-9, plane.toString());
	}

	@Test
	void theOpenSideIsTheOneThePortalFaces() {
		assertOpenSide(WALL_SOUTH, 0, 0, 1);
		assertOpenSide(WALL_WEST, -1, 0, 0);
		assertOpenSide(WALL_NORTH, 0, 0, -1);
		assertOpenSide(WALL_EAST, 1, 0, 0);
		assertOpenSide(FLOOR, 0, 1, 0);
		assertOpenSide(CEILING, 0, -1, 0);
	}

	/** Eyes in the portal's own cell and three blocks out are in front; one in the supporting block is not. */
	private static void assertOpenSide(PortalPlane plane, int stepX, int stepY, int stepZ) {
		assertTrue(inFront(plane, 0, stepX, stepY, stepZ), plane + " own cell");
		assertTrue(inFront(plane, 3, stepX, stepY, stepZ), plane + " open side");
		assertFalse(inFront(plane, -1, stepX, stepY, stepZ), plane + " supporting block");
	}

	private static boolean inFront(PortalPlane plane, int steps, int stepX, int stepY, int stepZ) {
		return PortalViewCamera.inFront(plane, 10, -20, 30, 10.5 + steps * stepX, -19.5 + steps * stepY, 30.5 + steps * stepZ);
	}

	@Test
	void theLevelsAreTheOriginalsSizeAHalfAndAQuarter() {
		int[][] sizes = {{683, 1355}, {342, 678}, {171, 339}};
		for (int level = 0; level < sizes.length; level++) {
			assertEquals(sizes[level][0], PortalViewCamera.imageWidth(level));
			assertEquals(sizes[level][1], PortalViewCamera.imageHeight(level));
		}
	}

	/** The distance at which a portal is {@code pixels} tall on a screen seen at 70 degrees. */
	private static double distanceFor(double pixels, int screenHeight) {
		return screenHeight / (pixels * Math.tan(Math.toRadians(35.0)));
	}

	private static int imageLevel(double pixels, int screenHeight, int current) {
		return PortalViewCamera.imageLevel(distanceFor(pixels, screenHeight), 70.0, screenHeight, current);
	}

	@Test
	void theImageGrowsAsSoonAsThePortalIsTallerThanIt() {
		for (int screen : new int[] {1080, 480}) {
			assertEquals(2, imageLevel(338.0, screen, 2));
			assertEquals(1, imageLevel(340.0, screen, 2));
			assertEquals(1, imageLevel(677.0, screen, 1));
			assertEquals(0, imageLevel(679.0, screen, 1));
			assertEquals(0, imageLevel(679.0, screen, 2));
		}
	}

	@Test
	void theImageShrinksOnlyBelowFourFifthsOfTheSmallerOne() {
		for (int screen : new int[] {1080, 480}) {
			assertEquals(0, imageLevel(0.8 * 678.0 + 1.0, screen, 0));
			assertEquals(1, imageLevel(0.8 * 678.0 - 1.0, screen, 0));
			assertEquals(1, imageLevel(0.8 * 339.0 + 1.0, screen, 1));
			assertEquals(2, imageLevel(0.8 * 339.0 - 1.0, screen, 1));
			assertEquals(1, imageLevel(0.8 * 339.0 + 1.0, screen, 0));
			assertEquals(2, imageLevel(0.8 * 339.0 - 1.0, screen, 0));
		}
	}

	@Test
	void theImageIsNeverLargerThanTheOriginals() {
		for (int current = 0; current <= 2; current++) {
			assertEquals(0, imageLevel(5000.0, 1080, current));
			assertEquals(0, PortalViewCamera.imageLevel(0.0, 70.0, 1080, current));
		}
	}
}
