package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.factory.DigKind;
import com.goodoldtimes.buildcraft.factory.QuarryArea;
import com.goodoldtimes.buildcraft.factory.QuarryFrameBuild;
import com.goodoldtimes.buildcraft.silicon.PowerAverage;
import org.junit.jupiter.api.Test;

/**
 * The quarry renderer's boxes against the 1.2.5 mechanical arm and striped box lasers, the
 * expected numbers stepped from the reference statements (arm construction, position update and
 * laser box) in jshell.
 */
class QuarryRenderGeometryTest {
	private static final double EPSILON = 1e-9;
	/** 14 x 6 x 9, so a swap of x and z shows. */
	private static final QuarryArea BOX = new QuarryArea(1, 64, -5, 14, 69, 3);
	private static final int QUARRY_Y = 64;

	@Test
	void theArmFollowsTheHead() {
		double[][] arm = QuarryRenderGeometry.arm(BOX, QUARRY_Y, 5.3, 40.0, -2.1);
		assertArrayEquals(new double[] {1.75, 69.25, -1.85, 14.25, 69.75, -1.35}, arm[QuarryRenderGeometry.X_BEAM], EPSILON);
		assertArrayEquals(new double[] {5.55, 69.25, -4.25, 6.05, 69.75, 3.25}, arm[QuarryRenderGeometry.Z_BEAM], EPSILON);
		assertArrayEquals(new double[] {5.55, 41.0, -1.85, 6.05, 69.25, -1.35}, arm[QuarryRenderGeometry.UPRIGHT], EPSILON);
		assertArrayEquals(new double[] {5.7, 40.0, -1.7, 5.9, 41.0, -1.5}, arm[QuarryRenderGeometry.HEAD], EPSILON);
	}

	@Test
	void theUprightIsEmptyWhenTheHeadIsUnderTheBeams() {
		double[] upright = QuarryRenderGeometry.arm(BOX, QUARRY_Y, 5.3, 68.75, -2.1)[QuarryRenderGeometry.UPRIGHT];
		assertEquals(upright[1], upright[4], EPSILON);
		assertTrue(QuarryRenderGeometry.pieces(upright).isEmpty());
	}

	@Test
	void theOutlineJoinsTheCentresOfTheCornerBlocks() {
		double[][] expected = {
			{1.5, 64.45, -4.55, 14.5, 64.55, -4.45},
			{1.5, 64.45, 3.45, 14.5, 64.55, 3.55},
			{1.5, 69.45, -4.55, 14.5, 69.55, -4.45},
			{1.5, 69.45, 3.45, 14.5, 69.55, 3.55},
			{1.45, 64.5, -4.55, 1.55, 69.5, -4.45},
			{1.45, 64.5, 3.45, 1.55, 69.5, 3.55},
			{14.45, 64.5, -4.55, 14.55, 69.5, -4.45},
			{14.45, 64.5, 3.45, 14.55, 69.5, 3.55},
			{1.45, 64.45, -4.5, 1.55, 64.55, 3.5},
			{1.45, 69.45, -4.5, 1.55, 69.55, 3.5},
			{14.45, 64.45, -4.5, 14.55, 64.55, 3.5},
			{14.45, 69.45, -4.5, 14.55, 69.55, 3.5},
		};
		double[][] outline = QuarryRenderGeometry.outline(BOX);
		assertEquals(12, outline.length);
		for (int i = 0; i < expected.length; i++) {
			assertArrayEquals(expected[i], outline[i], EPSILON, "edge " + i);
		}
	}

	@Test
	void piecesAreAtMostOneBlockFromTheLowCorner() {
		List<double[]> pieces = QuarryRenderGeometry.pieces(new double[] {0.25, -2.5, 0.25, 0.75, 0.0, 0.75});
		assertEquals(3, pieces.size());
		assertArrayEquals(new double[] {0.25, -2.5, 0.25, 0.75, -1.5, 0.75}, pieces.get(0), EPSILON);
		assertArrayEquals(new double[] {0.25, -1.5, 0.25, 0.75, -0.5, 0.75}, pieces.get(1), EPSILON);
		assertArrayEquals(new double[] {0.25, -0.5, 0.25, 0.75, 0.0, 0.75}, pieces.get(2), EPSILON);
		assertEquals(13 * 1 * 1, QuarryRenderGeometry.pieces(QuarryRenderGeometry.outline(BOX)[0]).size());
	}

	@Test
	void theRobotStaysInsideTheFrameAndMovesSmoothly() {
		double half = QuarryRenderGeometry.ROBOT / 2;
		double[] last = QuarryRenderGeometry.robot(BOX, 42L, 0.0);
		for (int tick = 0; tick <= 5000; tick++) {
			double[] at = QuarryRenderGeometry.robot(BOX, 42L, tick);
			assertTrue(at[0] - half >= BOX.xMin() + 1 - EPSILON && at[0] + half <= BOX.xMax() + EPSILON, "x at " + tick);
			assertTrue(at[1] - half >= BOX.yMin() + 1 - EPSILON && at[1] + half <= BOX.yMax() + EPSILON, "y at " + tick);
			assertTrue(at[2] - half >= BOX.zMin() + 1 - EPSILON && at[2] + half <= BOX.zMax() + EPSILON, "z at " + tick);
			for (int axis = 0; axis < 3; axis++) {
				assertTrue(Math.abs(at[axis] - last[axis]) <= QuarryRenderGeometry.ROBOT_SPEED + EPSILON, "step at " + tick);
			}
			last = at;
		}
	}

	/** The robot's model is as wide as the path rules take it, centred, on the corner of its 64 x 32 sheet. */
	@Test
	void theRobotIsTheOriginalBox() {
		assertEquals(QuarryRenderGeometry.ROBOT * 16, 8.0, EPSILON);
		RefineryRendererTest.assertBox(BuilderRenderer.robotBox(), 0, 0, new float[] {-4, -4, -4}, new float[] {8, 8, 8});
	}

	/** One frame action every 18 ticks (25 MJ, so 1.39 MJ a tick) keeps the laser at its weakest texture; twice that does not. */
	@Test
	void theRobotsLaserStaysAtItsWeakestOnAFewEngines() {
		assertEquals(1, strongestLaser(18));
		assertTrue(strongestLaser(9) > 1);
	}

	/** The highest energy laser texture number of a frame phase in empty air whose store gets the MJ of one action every {@code period} ticks. */
	private static int strongestLaser(int period) {
		QuarryFrameBuild.Cells air = new QuarryFrameBuild.Cells() {
			@Override
			public DigKind kind(int x, int y, int z) {
				return DigKind.SOFT;
			}

			@Override
			public boolean isFrame(int x, int y, int z) {
				return false;
			}

			@Override
			public boolean isAir(int x, int y, int z) {
				return true;
			}
		};
		QuarryFrameBuild build = new QuarryFrameBuild(BOX);
		MjBuffer store = new MjBuffer(25, 25, 25, 7000, 0, 1);
		PowerAverage average = new PowerAverage();
		int strongest = 0;
		for (int tick = 0; !build.done(); tick++) {
			if (tick % period == 0) {
				store.setStored(store.stored() + QuarryFrameBuild.ACTION_ENERGY);
			}
			store.tick(tick, () -> build.work(store, air));
			build.tick(air);
			average.push(RobotBeamGeometry.power(build.queued().size()));
			strongest = Math.max(strongest, RobotBeamGeometry.level(average.mean()));
		}
		return strongest;
	}

	@Test
	void theRobotsPathDependsOnlyOnTheSeedAndTheTime() {
		assertArrayEquals(QuarryRenderGeometry.robot(BOX, 7L, 123.5), QuarryRenderGeometry.robot(BOX, 7L, 123.5), 0.0);
		assertNotEquals(QuarryRenderGeometry.robot(BOX, 7L, 123.5)[0], QuarryRenderGeometry.robot(BOX, 8L, 123.5)[0]);
	}
}
