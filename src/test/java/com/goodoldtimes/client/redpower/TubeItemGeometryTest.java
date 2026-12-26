package com.goodoldtimes.client.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.client.redpower.TubeItemGeometry.Offset;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The places of the copies were printed by the statements of the original's item renderer, run in jshell. */
class TubeItemGeometryTest {
	private static final float NEAR = 1.0E-6F;

	private static void assertOffsets(float[][] expected, Offset[] offsets) {
		assertEquals(expected.length, offsets.length);
		for (int copy = 0; copy < expected.length; copy++) {
			assertEquals(expected[copy][0], offsets[copy].x(), NEAR, "x of copy " + copy);
			assertEquals(expected[copy][1], offsets[copy].y(), NEAR, "y of copy " + copy);
			assertEquals(expected[copy][2], offsets[copy].z(), NEAR, "z of copy " + copy);
		}
	}

	@Test
	void copiesGrowWithTheStack() {
		Map.of(1, 1, 2, 2, 5, 2, 6, 3, 20, 3, 21, 4, 64, 4)
				.forEach((count, copies) -> assertEquals(copies, TubeItemGeometry.copies(count), "a stack of " + count));
	}

	/** An item on the ground is lowered by 0.125 for its eyes and raised by 0.1 for its bobbing; a flat one is drawn 0.125 above its foot. */
	@Test
	void heightsAreTheOnesOfTheOriginal() {
		assertEquals(-0.125F + 0.1F, TubeItemGeometry.rise(false, true), NEAR, "a block");
		assertEquals(-0.125F + 0.1F + 0.125F, TubeItemGeometry.rise(true, true), NEAR, "a torch");
		assertEquals(-0.125F - 0.1F + 0.1F + 0.125F, TubeItemGeometry.rise(true, false), NEAR, "an ingot");
	}

	@Test
	void copiesAreScatteredAsInTheOriginal() {
		assertOffsets(new float[][] {{0, 0, 0}}, TubeItemGeometry.scatter(1, false));
		assertOffsets(new float[][] {{0, 0, 0}, {0.09614952F, 0.03322325F, -0.024650097F}, {-0.0034343482F, 0.10247526F, 0.18185799F},
				{-0.035586834F, -0.11134388F, 0.09017193F}}, TubeItemGeometry.scatter(4, false));
		assertOffsets(new float[][] {{0, 0, 0}, {0.07211214F, 0.024917437F, -0.018487573F}, {-0.0025757612F, 0.07685645F, 0.1363935F},
				{-0.026690127F, -0.08350792F, 0.06762895F}}, TubeItemGeometry.scatter(4, true));
	}
}
