package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.redpower.control.ExpanderLampGeometry.Corner;

class ExpanderLampGeometryTest {
	private static final float CLOSE = 1e-5F;

	/**
	 * Seen by who looks at the lamps from the north, south, west and east: the squares go from the left to the right, a
	 * little out of the block, each picture upright and turned to them.
	 */
	@ParameterizedTest
	@CsvSource({"0, -1", "0, 1", "-1, 0", "1, 0"})
	void squaresAreSeenFromTheFront(int frontX, int frontZ) {
		// The way to the right of who looks against the front.
		int rightX = frontZ;
		int rightZ = -frontX;
		for (int square = 0; square < 4; square++) {
			// Two pixels for each square, the first at 4 pixels from the left edge.
			float left = (4 + 2 * square) / 16F;
			float[][] seen = {{left, 5 / 16F}, {left, 3 / 16F}, {left + 2 / 16F, 3 / 16F}, {left + 2 / 16F, 5 / 16F}};
			// Of the value 9: the second picture of the second row.
			float[][] picture = {{114, 50}, {114, 52}, {116, 52}, {116, 50}};
			for (int index = 0; index < 4; index++) {
				Corner corner = ExpanderLampGeometry.corner(frontX, frontZ, square, 9, index);
				String what = "corner " + index + " of the square " + square;
				float x = corner.x() - 0.5F;
				float z = corner.z() - 0.5F;
				assertEquals(seen[index][0], 0.5F + x * rightX + z * rightZ, CLOSE, "from the left, " + what);
				assertEquals(seen[index][1], corner.y(), CLOSE, "height, " + what);
				assertEquals(0.5F + 0.04F / 16, x * frontX + z * frontZ, CLOSE, "out of the block, " + what);
				assertEquals(picture[index][0] / 256, corner.u(), CLOSE, "u, " + what);
				assertEquals(picture[index][1] / 256, corner.v(), CLOSE, "v, " + what);
			}
		}
	}
}
