package com.goodoldtimes.client.logisticspipes;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import org.junit.jupiter.api.Test;

/** The boxes over a logistics pipe: the routed arms and the beams of the route display. */
class LogisticsOverlayGeometryTest {
	/** 1/512 of a block. */
	private static final float GAP = 0.001953125F;
	private static final float EPSILON = 1.0E-6F;
	private static final float LOW = 0.248046875F;
	private static final float HIGH = 0.751953125F;

	/** The index of a face's axis in a box, and whether the face is on its low side. */
	private static int axis(MjSide face) {
		return switch (face) {
			case WEST, EAST -> 0;
			case DOWN, UP -> 1;
			case NORTH, SOUTH -> 2;
		};
	}

	private static boolean low(MjSide face) {
		return face == MjSide.WEST || face == MjSide.DOWN || face == MjSide.NORTH;
	}

	@Test
	void shellCoversTheArmOnEveryFace() {
		assertEquals(6, MjSide.values().length);
		assertArrayEquals(new float[] {LOW, GAP, LOW, HIGH, LOW, HIGH}, LogisticsOverlayGeometry.armShell(MjSide.DOWN));
		assertArrayEquals(new float[] {LOW, HIGH, LOW, HIGH, 1 - GAP, HIGH}, LogisticsOverlayGeometry.armShell(MjSide.UP));
		assertArrayEquals(new float[] {LOW, LOW, GAP, HIGH, HIGH, LOW}, LogisticsOverlayGeometry.armShell(MjSide.NORTH));
		assertArrayEquals(new float[] {LOW, LOW, HIGH, HIGH, HIGH, 1 - GAP}, LogisticsOverlayGeometry.armShell(MjSide.SOUTH));
		assertArrayEquals(new float[] {GAP, LOW, LOW, LOW, HIGH, HIGH}, LogisticsOverlayGeometry.armShell(MjSide.WEST));
		assertArrayEquals(new float[] {HIGH, LOW, LOW, 1 - GAP, HIGH, HIGH}, LogisticsOverlayGeometry.armShell(MjSide.EAST));
	}

	/** The outer end is inside the block, at most 1/512 from its face. */
	@Test
	void shellStopsAtTheBlockFace() {
		for (MjSide face : MjSide.values()) {
			float[] box = LogisticsOverlayGeometry.armShell(face);
			float left = low(face) ? box[axis(face)] : 1 - box[axis(face) + 3];
			assertTrue(left > 0 && left <= GAP, face + " ends " + left + " from the block's face");
		}
	}

	/** The inner end is outside the core (a quarter to three quarters), at most 1/512 from it. */
	@Test
	void shellDoesNotEnterTheCentre() {
		for (MjSide face : MjSide.values()) {
			float[] box = LogisticsOverlayGeometry.armShell(face);
			float left = low(face) ? 0.25F - box[axis(face) + 3] : box[axis(face)] - 0.75F;
			assertTrue(left > 0 && left <= GAP, face + " ends " + left + " from the core");
		}
	}

	@Test
	void segmentJoinsTwoCentres() {
		assertArrayEquals(new float[] {0.5F, 0.45F, 0.45F, 1.5F, 0.55F, 0.55F}, LogisticsOverlayGeometry.segment(new int[] {0, 0, 0}, new int[] {1, 0, 0}), EPSILON);
		assertArrayEquals(new float[] {-2.55F, 3.5F, 7.45F, -2.45F, 4.5F, 7.55F}, LogisticsOverlayGeometry.segment(new int[] {-3, 4, 7}, new int[] {-3, 3, 7}), EPSILON);
		assertArrayEquals(new float[] {0.45F, 0.45F, -0.5F, 0.55F, 0.55F, 0.5F}, LogisticsOverlayGeometry.segment(new int[] {0, 0, 0}, new int[] {0, 0, -1}), EPSILON);
	}

	/** A tenth of a block on the two axes across the beam, whichever way it goes. */
	@Test
	void segmentHasTheBeamThickness() {
		for (int axis = 0; axis < 3; axis++) {
			for (int step : new int[] {-1, 1}) {
				int[] to = new int[3];
				to[axis] = step;
				float[] box = LogisticsOverlayGeometry.segment(new int[3], to);
				for (int side = 0; side < 3; side++) {
					assertEquals(side == axis ? 1.0F : 0.1F, box[side + 3] - box[side], EPSILON, "axis " + axis + ", side " + side);
				}
			}
		}
	}
}
