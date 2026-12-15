package com.goodoldtimes.client.enderstorage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.enderstorage.EnderButtons;
import com.goodoldtimes.enderstorage.EnderFrequency;
import org.junit.jupiter.api.Test;

/** The ender chest renderer's numbers against the 1.2.5 EnderStorage renderer. */
class EnderChestGeometryTest {
	private static final float EPSILON = 1e-5F;

	@Test
	void pearlVerticesLieOnOneSphere() {
		assertEquals(12, EnderChestGeometry.PEARL_VERTICES.length);
		float radius = length(EnderChestGeometry.PEARL_VERTICES[0]);
		assertEquals(Math.sqrt(1.0 + 1.618034 * 1.618034) * 0.05, radius, EPSILON);
		for (float[] v : EnderChestGeometry.PEARL_VERTICES) {
			assertEquals(radius, length(v), EPSILON);
		}
	}

	@Test
	void pearlHasTwentyTrianglesAndFivePerVertex() {
		assertEquals(20, EnderChestGeometry.PEARL_TRIANGLES.length);
		assertEquals(20, EnderChestGeometry.PEARL_UV.length);
		int[] uses = new int[12];
		for (int[] t : EnderChestGeometry.PEARL_TRIANGLES) {
			assertEquals(3, t.length);
			assertTrue(t[0] != t[1] && t[1] != t[2] && t[0] != t[2], "repeated vertex");
			for (int index : t) {
				uses[index]++;
			}
		}
		for (int vertex = 0; vertex < 12; vertex++) {
			assertEquals(5, uses[vertex], "triangles at vertex " + vertex);
		}
	}

	@Test
	void pearlTrianglesFaceOutwards() {
		float[][] v = EnderChestGeometry.PEARL_VERTICES;
		for (int[] t : EnderChestGeometry.PEARL_TRIANGLES) {
			float[] n = EnderChestGeometry.normal(v[t[0]], v[t[1]], v[t[2]]);
			float[] centroid = new float[3];
			for (int i = 0; i < 3; i++) {
				centroid[i] = v[t[0]][i] + v[t[1]][i] + v[t[2]][i];
			}
			assertTrue(dot(n, centroid) > 0.0F, "inward triangle");
		}
	}

	@Test
	void pearlTextureBandsByRow() {
		assertArrayEquals(new float[] {0.5F, 0.0F, 0.0F, 0.25F, 1.0F, 0.25F}, EnderChestGeometry.PEARL_UV[0]);
		assertArrayEquals(new float[] {0.5F, 0.25F, 0.0F, 0.75F, 1.0F, 0.75F}, EnderChestGeometry.PEARL_UV[5]);
		assertArrayEquals(new float[] {0.5F, 0.75F, 0.0F, 0.25F, 1.0F, 0.25F}, EnderChestGeometry.PEARL_UV[10]);
		assertArrayEquals(new float[] {0.5F, 1.0F, 0.0F, 0.75F, 1.0F, 0.75F}, EnderChestGeometry.PEARL_UV[19]);
	}

	@Test
	void pearlBobsAndSpins() {
		assertEquals(0.0F, EnderChestGeometry.pearlBob(0L, 0.0F), EPSILON);
		assertEquals(0.1F, EnderChestGeometry.pearlBob(12L, 0.5F), EPSILON);
		assertEquals(-0.1F, EnderChestGeometry.pearlBob(37L, 0.5F), EPSILON);
		assertEquals(0.0F, EnderChestGeometry.pearlBob(50L, 0.0F), EPSILON);
		assertEquals(1.5F, EnderChestGeometry.pearlSpin(4L, 0.5F), EPSILON);
		assertEquals((float) Math.atan(0.618033984452737), EnderChestGeometry.PEARL_TILT, EPSILON);
	}

	@Test
	void pearlRisesAsTheLidOpens() {
		assertEquals(0.25F, EnderChestGeometry.pearlCentreY(0.0F, 0.0), EPSILON);
		double open = -Math.PI / 2.0;
		assertEquals(0.25 - open * 0.637 * 0.75, EnderChestGeometry.pearlCentreY(0.0F, open), EPSILON);
		assertTrue(EnderChestGeometry.pearlCentreY(0.0F, open) > EnderChestGeometry.pearlCentreY(0.0F, -0.5));
		// The bob is in the flipped model space: a positive bob lowers the pearl in the world.
		assertEquals(0.15F, EnderChestGeometry.pearlCentreY(12.5F, 0.0), EPSILON);
	}

	@Test
	void buttonVerticesAreTheClosedBoxCorners() {
		for (int button = 0; button < EnderFrequency.BUTTONS; button++) {
			float[][] v = EnderChestGeometry.buttonVertices(button);
			assertEquals(8, v.length);
			double[] box = EnderButtons.box(button, 0, 0.0F);
			assertArrayEquals(new float[] {(float) box[0], (float) box[1], (float) box[2]}, v[4], EPSILON);
			assertArrayEquals(new float[] {(float) box[3], (float) box[4], (float) box[5]}, v[2], EPSILON);
			// Two pixels wide, one high, four deep, on top of the closed lid.
			assertEquals(0.125F, v[1][0] - v[0][0], EPSILON);
			assertEquals(0.0625F, v[3][1] - v[0][1], EPSILON);
			assertEquals(0.25F, v[0][2] - v[4][2], EPSILON);
			assertEquals(0.875F, v[0][1], EPSILON);
		}
		assertEquals(0.25F, EnderChestGeometry.buttonVertices(0)[0][0], EPSILON);
		assertEquals(0.4375F, EnderChestGeometry.buttonVertices(1)[0][0], EPSILON);
		assertEquals(0.625F, EnderChestGeometry.buttonVertices(2)[0][0], EPSILON);
	}

	@Test
	void buttonFacesFaceOutwardsAndTheTopIsUp() {
		float[][] v = EnderChestGeometry.buttonVertices(1);
		float[] centre = {(v[4][0] + v[2][0]) / 2, (v[4][1] + v[2][1]) / 2, (v[4][2] + v[2][2]) / 2};
		for (int[] face : EnderChestGeometry.BUTTON_FACES) {
			float[] n = EnderChestGeometry.normal(v[face[0]], v[face[1]], v[face[2]]);
			float[] out = {v[face[0]][0] - centre[0], v[face[0]][1] - centre[1], v[face[0]][2] - centre[2]};
			assertTrue(dot(n, out) > 0.0F, "inward face");
		}
		int[] top = EnderChestGeometry.BUTTON_FACES[0];
		assertArrayEquals(new float[] {0.0F, 1.0F, 0.0F}, EnderChestGeometry.normal(v[top[0]], v[top[1]], v[top[2]]), EPSILON);
	}

	@Test
	void buttonTextureCellsByColour() {
		assertArrayEquals(new float[] {0.0F, 0.0F}, EnderChestGeometry.buttonCell(0), EPSILON);
		assertArrayEquals(new float[] {0.25F, 0.25F}, EnderChestGeometry.buttonCell(5), EPSILON);
		assertArrayEquals(new float[] {0.75F, 0.75F}, EnderChestGeometry.buttonCell(15), EPSILON);
		float[][] top = EnderChestGeometry.buttonUv(5)[0];
		assertArrayEquals(new float[] {0.25F + 0.0938F, 0.25F + 0.0625F}, top[0], EPSILON);
		assertArrayEquals(new float[] {0.25F + 0.1562F, 0.25F + 0.1875F}, top[2], EPSILON);
		assertEquals(5, EnderChestGeometry.buttonUv(5).length);
	}

	@Test
	void portalSquareInsideTheChest() {
		float[][] square = EnderChestGeometry.portalSquare();
		assertEquals(4, square.length);
		for (float[] corner : square) {
			assertEquals(0.626F, corner[1], EPSILON);
			assertTrue(corner[0] == 0.188F || corner[0] == 0.812F);
			assertTrue(corner[2] == 0.188F || corner[2] == 0.812F);
		}
		assertArrayEquals(new float[] {0.0F, 1.0F, 0.0F}, EnderChestGeometry.normal(square[0], square[1], square[2]), EPSILON);
	}

	private static float length(float[] v) {
		return (float) Math.sqrt(dot(v, v));
	}

	private static float dot(float[] a, float[] b) {
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}
}
