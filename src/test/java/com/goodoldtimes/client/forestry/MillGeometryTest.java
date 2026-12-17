package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.client.forestry.PlanterGeometry.Box;
import com.goodoldtimes.client.forestry.PlanterGeometry.Face;
import com.goodoldtimes.client.forestry.PlanterGeometry.FaceUv;
import com.goodoldtimes.client.forestry.PlanterGeometry.Turn;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The mill's boxes and motion; numbers worked out from RenderMill with its one orientation, XNeg. */
class MillGeometryTest {
	private static final float EPSILON = 1e-5F;

	private static void assertBox(Box box, String part, float... corners) {
		assertEquals(part, box.part());
		assertArrayEquals(corners, box.corners(), part);
	}

	@Test
	void fiveBoxesInTheReferenceOrder() {
		List<Box> boxes = MillGeometry.boxes();
		assertEquals(5, boxes.size());
		assertBox(boxes.get(0), "pedestal", 0, 0, 0, 16, 1, 16);
		assertBox(boxes.get(1), "column", 6, 1, 6, 10, 16, 10);
		assertBox(boxes.get(2), "extension", 1, 8, 7, 15, 10, 9);
		assertBox(boxes.get(3), "blade1", 5, 3, 4, 6, 15, 12);
		assertBox(boxes.get(4), "blade2", 10, 3, 4, 11, 15, 12);
	}

	@Test
	void restBoxesNameTheSkinsOfAnEmptyMill() {
		assertEquals(List.of("pedestal", "column_0", "extension", "blade1", "blade2"),
				MillGeometry.restBoxes().stream().map(Box::part).toList());
		for (int i = 0; i < 5; i++) {
			assertArrayEquals(MillGeometry.boxes().get(i).corners(), MillGeometry.restBoxes().get(i).corners());
		}
	}

	@Test
	void columnSkinFollowsTheCharge() {
		for (int charge = 0; charge <= 7; charge++) {
			assertEquals("column_" + charge, MillGeometry.column(charge));
		}
		assertEquals("column_0", MillGeometry.column(-1));
		assertEquals("column_7", MillGeometry.column(8));
	}

	@Test
	void bladesAtRestAtHalfAndAtFullProgress() {
		assertEquals(0.0F, MillGeometry.bladeTravel(0.0F), EPSILON);
		assertEquals(1.995F, MillGeometry.bladeTravel(0.25F), EPSILON);
		assertEquals(3.99F, MillGeometry.bladeTravel(0.5F), EPSILON);
		assertEquals(1.995F, MillGeometry.bladeTravel(0.75F), EPSILON);
		assertEquals(0.0F, MillGeometry.bladeTravel(1.0F), EPSILON);
	}

	@Test
	void bladesMoveInOppositeSenses() {
		assertEquals(-1, MillGeometry.BLADE1_SENSE);
		assertEquals(1, MillGeometry.BLADE2_SENSE);
		// away from the column, and still inside the block at the farthest
		assertEquals(1.01F, MillGeometry.boxes().get(3).corners()[0] + MillGeometry.BLADE1_SENSE * MillGeometry.bladeTravel(0.5F), EPSILON);
		assertEquals(14.99F, MillGeometry.boxes().get(4).corners()[3] + MillGeometry.BLADE2_SENSE * MillGeometry.bladeTravel(0.5F), EPSILON);
	}

	/** The extension is laid as it is, with no turn, and the blades slide along it without leaving it. */
	@Test
	void extensionNeverMoves() {
		Box extension = MillGeometry.boxes().get(2);
		assertEquals(Turn.NONE, extension.turn());
		assertArrayEquals(extension.model(), extension.corners());
		for (int step = 0; step <= 100; step++) {
			float travel = MillGeometry.bladeTravel(step / 100.0F);
			assertTrue(MillGeometry.boxes().get(3).corners()[0] - travel >= extension.corners()[0], "west at " + step);
			assertTrue(MillGeometry.boxes().get(4).corners()[3] + travel <= extension.corners()[3], "east at " + step);
		}
	}

	@Test
	void drawnProgressAddsTwoUpdatesPerTick() {
		assertEquals(0.3F, MillGeometry.drawnProgress(0.3F, 0.01F, 0.0F), EPSILON);
		assertEquals(0.31F, MillGeometry.drawnProgress(0.3F, 0.01F, 0.5F), EPSILON);
		assertEquals(0.35F, MillGeometry.drawnProgress(0.3F, 0.025F, 1.0F), EPSILON);
		assertEquals(1.0F, MillGeometry.drawnProgress(0.99F, 0.02F, 1.0F));
	}

	/** The pedestal is turned a quarter about the vertical, so its top and bottom skins are too. */
	@Test
	void pedestalSkinTurnsWithIt() {
		Box pedestal = MillGeometry.boxes().getFirst();
		assertEquals(90, pedestal.turn().degreesAboutY());
		assertEquals(new FaceUv(48, 0, 32, 16, 90), PlanterGeometry.faceUv(pedestal, Face.UP));
		assertEquals(90, PlanterGeometry.faceUv(pedestal, Face.DOWN).rotation());
		// the low end of the model, the top of the skin, stays at the bottom
		assertEquals(new FaceUv(48, 17, 32, 16, 0), PlanterGeometry.faceUv(pedestal, Face.NORTH));
	}
}
