package com.goodoldtimes.client.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.wirelessredstone.MapOverlayGeometry.Corner;
import com.goodoldtimes.client.wirelessredstone.MapOverlayGeometry.Square;

/** The numbers come from the statements of the original, run apart. */
class MapOverlayGeometryTest {
	private static final float CLOSE = 1.0E-5F;

	@Test
	void theSpinGrowsWithTheTimeAndTheFrequency() {
		assertEquals(0.0F, MapOverlayGeometry.spin(0, 1));
		assertEquals(0.12940878F, MapOverlayGeometry.spin(20, 1), CLOSE);
		assertEquals(0.12940878F / 20, MapOverlayGeometry.spin(1, 1), CLOSE);
		assertEquals(18.8496F, MapOverlayGeometry.spin(20, 5000), 1.0E-4F);
	}

	@Test
	void theSpinStartsAgainEvery100000Ticks() {
		assertEquals(MapOverlayGeometry.spin(20, 700), MapOverlayGeometry.spin(100_020, 700));
		assertEquals(MapOverlayGeometry.spin(99_999, 700), MapOverlayGeometry.spin(12_000_099_999L, 700));
	}

	@Test
	void noFrequencyDoesNotSpin() {
		assertEquals(0.0F, MapOverlayGeometry.spin(12_345, 0));
	}

	@Test
	void theSquareStandsOnACornerAtAngleZero() {
		assertCorners(MapOverlayGeometry.corners(Square.OUTER, 64.0F, 10.0F, 0.0F),
				63.25F, 10.0F, 64.0F, 10.75F, 64.75F, 10.0F, 64.0F, 9.25F);
		assertCorners(MapOverlayGeometry.corners(Square.INNER, 64.0F, 10.0F, 0.0F),
				63.4F, 10.0F, 64.0F, 10.6F, 64.6F, 10.0F, 64.0F, 9.4F);
	}

	/** An eighth of a turn lays its sides along the edges of the map. */
	@Test
	void anEighthOfATurnLaysTheSquareFlat() {
		float half = 0.53033F;
		assertCorners(MapOverlayGeometry.corners(Square.OUTER, 0.0F, 0.0F, (float) (Math.PI / 4)),
				-half, half, half, half, half, -half, -half, -half);
	}

	@Test
	void theOuterSquareHasHalfTheBrightness() {
		assertEquals(0xFF7F0000, MapOverlayGeometry.shade(Square.OUTER, MapOverlayGeometry.NO_COLOUR));
		assertEquals(0xFFFF0000, MapOverlayGeometry.shade(Square.INNER, MapOverlayGeometry.NO_COLOUR));
		assertEquals(0xFF333441, MapOverlayGeometry.shade(Square.OUTER, 0xFF666983));
		assertEquals(0xFF6689D3, MapOverlayGeometry.shade(Square.INNER, 0xFF6689D3));
	}

	private static void assertCorners(Corner[] corners, float... expected) {
		assertEquals(expected.length, corners.length * 2);
		for (int i = 0; i < corners.length; i++) {
			assertEquals(expected[i * 2], corners[i].x(), CLOSE, "x of corner " + i);
			assertEquals(expected[i * 2 + 1], corners[i].z(), CLOSE, "z of corner " + i);
		}
	}
}
