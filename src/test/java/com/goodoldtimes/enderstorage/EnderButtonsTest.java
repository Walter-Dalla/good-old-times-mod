package com.goodoldtimes.enderstorage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Expected boxes stepped from the reference statements in jshell. */
class EnderButtonsTest {
	private static final double TOLERANCE = 1e-4;

	@Test
	void closedFacingSouth() {
		assertArrayEquals(new double[] {0.25, 0.875, 0.375, 0.375, 0.9375, 0.625}, EnderButtons.box(0, 0, 0.0F), TOLERANCE);
		assertArrayEquals(new double[] {0.4375, 0.875, 0.375, 0.5625, 0.9375, 0.625}, EnderButtons.box(1, 0, 0.0F), TOLERANCE);
		assertArrayEquals(new double[] {0.625, 0.875, 0.375, 0.75, 0.9375, 0.625}, EnderButtons.box(2, 0, 0.0F), TOLERANCE);
	}

	@Test
	void closedTurned() {
		assertArrayEquals(new double[] {0.375, 0.875, 0.25, 0.625, 0.9375, 0.375}, EnderButtons.box(0, 1, 0.0F), TOLERANCE);
		assertArrayEquals(new double[] {0.625, 0.875, 0.375, 0.75, 0.9375, 0.625}, EnderButtons.box(0, 2, 0.0F), TOLERANCE);
		assertArrayEquals(new double[] {0.25, 0.875, 0.375, 0.375, 0.9375, 0.625}, EnderButtons.box(2, 2, 0.0F), TOLERANCE);
		assertArrayEquals(new double[] {0.375, 0.875, 0.625, 0.625, 0.9375, 0.75}, EnderButtons.box(0, 3, 0.0F), TOLERANCE);
	}

	@Test
	void openLid() {
		assertArrayEquals(new double[] {0.25, 0.875, -0.3125, 0.375, 1.125, -0.25}, EnderButtons.box(0, 0, 1.0F), TOLERANCE);
		assertArrayEquals(new double[] {0.25, 0.942155, -0.244328, 0.375, 1.175158, -0.134256}, EnderButtons.box(0, 0, 0.5F), TOLERANCE);
		assertArrayEquals(new double[] {1.25, 0.875, 0.25, 1.3125, 1.125, 0.375}, EnderButtons.box(0, 1, 1.0F), TOLERANCE);
	}

	@Test
	void verticalSegmentThroughEachClosedButtonHitsIt() {
		for (int turns = 0; turns < 4; turns++) {
			for (int button = 0; button < EnderFrequency.BUTTONS; button++) {
				double[] b = EnderButtons.box(button, turns, 0.0F);
				double x = (b[0] + b[3]) / 2;
				double z = (b[2] + b[5]) / 2;
				assertEquals(button, EnderButtons.hit(new double[] {x, 2.0, z}, new double[] {x, 0.5, z}, turns, 0.0F),
					"button " + button + ", turns " + turns);
			}
		}
	}

	@Test
	void segmentBetweenTwoButtonsMisses() {
		assertEquals(-1, EnderButtons.hit(new double[] {0.40625, 2.0, 0.5}, new double[] {0.40625, 0.5, 0.5}, 0, 0.0F));
		assertEquals(-1, EnderButtons.hit(new double[] {0.59375, 2.0, 0.5}, new double[] {0.59375, 0.5, 0.5}, 0, 0.0F));
		assertEquals(-1, EnderButtons.hit(new double[] {0.3125, 2.0, 0.2}, new double[] {0.3125, 0.5, 0.2}, 0, 0.0F));
	}

	@Test
	void nearestButtonToTheEyeWins() {
		assertEquals(2, EnderButtons.hit(new double[] {1.0, 0.9, 0.5}, new double[] {0.0, 0.9, 0.5}, 0, 0.0F));
		assertEquals(0, EnderButtons.hit(new double[] {0.0, 0.9, 0.5}, new double[] {1.0, 0.9, 0.5}, 0, 0.0F));
	}

	@Test
	void openLidMovesTheButtonsAway() {
		assertEquals(-1, EnderButtons.hit(new double[] {0.3125, 2.0, 0.5}, new double[] {0.3125, 0.5, 0.5}, 0, 1.0F));
	}

	@Test
	void unknownButtonIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> EnderButtons.box(3, 0, 0.0F));
	}
}
