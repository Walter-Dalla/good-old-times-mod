package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The view's ellipse, disc and u, v against the numbers of the original's renderer. */
class PortalViewGeometryTest {
	private static final double EPSILON = 1e-5;
	/** The original's numbers: a 683 x 1355 image, 0.66 of a 1024 x 2048 sheet on 1 x 2 blocks, a 0.9 mask. */
	private static final double PIXELS_PER_BLOCK = 0.66 * 1024.0;
	private static final double HALF_WIDTH = 0.9 * 341.5 / PIXELS_PER_BLOCK;
	private static final double HALF_HEIGHT = 0.9 * 677.5 / PIXELS_PER_BLOCK;
	private static final double CENTRE_X = 341.5 / PIXELS_PER_BLOCK - 0.5;
	private static final double CENTRE_HEIGHT = 677.5 / PIXELS_PER_BLOCK - 1.0;

	/** Height above the line between the cells of a vertex's y. */
	private static double height(boolean topCell, float y) {
		return y + (topCell ? 0.5 : -0.5);
	}

	/** Distance from the ellipse's centre in ellipse units: 1 on its edge. */
	private static double units(double x, double height) {
		return Math.hypot((x - CENTRE_X) / HALF_WIDTH, (height - CENTRE_HEIGHT) / HALF_HEIGHT);
	}

	@Test
	void theEllipseHasTheOriginalsHalfAxesAndCentre() {
		assertEquals(0.455, HALF_WIDTH, 0.0005);
		assertEquals(0.902, HALF_HEIGHT, 0.0005);
		assertEquals(0.005, CENTRE_X, 0.0005);
		assertEquals(0.002, CENTRE_HEIGHT, 0.0005);
		double right = -1.0;
		double left = 1.0;
		double farthest = 0.0;
		for (boolean top : new boolean[] {true, false}) {
			float[] fan = PortalViewGeometry.ellipse(top);
			for (int i = 0; i < fan.length; i += 4) {
				right = Math.max(right, fan[i]);
				left = Math.min(left, fan[i]);
				farthest = Math.max(farthest, units(fan[i], height(top, fan[i + 1])));
			}
		}
		assertEquals(CENTRE_X + HALF_WIDTH, right, EPSILON);
		assertEquals(CENTRE_X - HALF_WIDTH, left, EPSILON);
		assertEquals(1.0, farthest, EPSILON);
		assertEquals(CENTRE_HEIGHT + HALF_HEIGHT * highestSine(), highest(), EPSILON);
	}

	/** No corner of a 50-slice fan is exactly at the top. */
	private static double highestSine() {
		return Math.max(Math.sin(2.0 * Math.PI * 12 / 50), Math.sin(2.0 * Math.PI * 13 / 50));
	}

	private static double highest() {
		double highest = -2.0;
		float[] fan = PortalViewGeometry.ellipse(true);
		for (int i = 0; i < fan.length; i += 4) {
			highest = Math.max(highest, height(true, fan[i + 1]));
		}
		return highest;
	}

	@Test
	void eachFanIsMadeOfQuadsInsideItsCell() {
		for (boolean top : new boolean[] {true, false}) {
			float[] ellipse = PortalViewGeometry.ellipse(top);
			float[] disc = PortalViewGeometry.disc(top);
			assertEquals(0, ellipse.length % 16);
			assertEquals(0, disc.length % 8);
			assertTrue(ellipse.length > 0 && disc.length > 0);
			for (int i = 0; i < ellipse.length; i += 4) {
				assertTrue(Math.abs(ellipse[i]) <= 0.5 && Math.abs(ellipse[i + 1]) <= 0.5 + 1e-7);
			}
			for (int i = 0; i < disc.length; i += 2) {
				assertTrue(Math.abs(disc[i]) <= 0.5 && Math.abs(disc[i + 1]) <= 0.5 + 1e-7);
			}
		}
	}

	@Test
	void theTwoHalvesCoverTheWholeEllipseAndFaceTheViewer() {
		double polygon = 50 / 2.0 * Math.sin(2.0 * Math.PI / 50);
		assertEquals(polygon * HALF_WIDTH * HALF_HEIGHT,
				signedArea(PortalViewGeometry.ellipse(true), 4) + signedArea(PortalViewGeometry.ellipse(false), 4), EPSILON);
		assertEquals(polygon * 0.47 * 0.9, signedArea(PortalViewGeometry.disc(true), 2) + signedArea(PortalViewGeometry.disc(false), 2), EPSILON);
	}

	/** Counterclockwise quads count positive. */
	private static double signedArea(float[] fan, int stride) {
		double twice = 0.0;
		for (int quad = 0; quad < fan.length; quad += 4 * stride) {
			for (int corner = 0; corner < 4; corner++) {
				int a = quad + corner * stride;
				int b = quad + (corner + 1) % 4 * stride;
				twice += fan[a] * fan[b + 1] - fan[b] * fan[a + 1];
			}
		}
		return twice / 2.0;
	}

	@Test
	void theImageIsShownOnceUprightAndNotMirrored() {
		float lowestOfTop = 2.0F;
		float highestOfBottom = -1.0F;
		for (boolean top : new boolean[] {true, false}) {
			float[] fan = PortalViewGeometry.ellipse(top);
			for (int i = 0; i < fan.length; i += 4) {
				float u = fan[i + 2];
				float v = fan[i + 3];
				assertTrue(u >= 0.0F && u <= 1.0F && v >= 0.0F && v <= 1.0F);
				assertEquals((fan[i] + 0.5) * PIXELS_PER_BLOCK / 683.0, u, EPSILON);
				assertEquals((height(top, fan[i + 1]) + 1.0) * PIXELS_PER_BLOCK / 1355.0, v, EPSILON);
				if (top) {
					lowestOfTop = Math.min(lowestOfTop, v);
				} else {
					highestOfBottom = Math.max(highestOfBottom, v);
				}
			}
		}
		assertEquals(lowestOfTop, highestOfBottom, 1e-7F);
	}

	@Test
	void theUnmaskedImageRunsOverTheTwoCells() {
		float[] top = PortalViewGeometry.wholeCell(true);
		float[] bottom = PortalViewGeometry.wholeCell(false);
		for (int i = 0; i < 8; i++) {
			assertTrue(top[i] >= 0.0F && top[i] <= 1.0F && bottom[i] >= 0.0F && bottom[i] <= 1.0F);
		}
		assertEquals(0.0F, bottom[3]);
		assertEquals(675.84 / 683.0, top[4], EPSILON);
		assertEquals(1351.68 / 1355.0, top[1], EPSILON);
		assertEquals(top[3], bottom[1], 1e-7F);
		assertEquals(top[5], bottom[7], 1e-7F);
	}

	@Test
	void theCellsCornersAreOutsideTheEllipse() {
		for (double x : new double[] {-0.5, 0.5}) {
			for (double height : new double[] {-1.0, 1.0}) {
				assertTrue(units(x, height) > 1.0);
			}
			assertTrue(units(x, 0.0) > 1.0);
		}
	}

	/**
	 * The disc is behind the whole image, but for the original's own sliver: its image is centred 0.0025
	 * of a block above the disc and is 0.0022 taller, so near the top it passes the disc's edge by up to
	 * 0.7% of the disc's half-axes.
	 */
	@Test
	void theDiscIsBehindTheEllipse() {
		assertTrue(HALF_WIDTH + CENTRE_X < 0.47);
		for (boolean top : new boolean[] {true, false}) {
			float[] fan = PortalViewGeometry.ellipse(top);
			for (int i = 0; i < fan.length; i += 4) {
				assertTrue(Math.hypot(fan[i] / 0.47, height(top, fan[i + 1]) / 0.9) <= 1.007, "outside at " + fan[i] + ", " + fan[i + 1]);
			}
		}
	}
}
