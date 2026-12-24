package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import com.goodoldtimes.client.forestry.PlanterGeometry.Face;
import com.goodoldtimes.client.forestry.PlanterGeometry.FaceUv;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The shape of the apiarist's chest and the places of its screen. */
class ApiaristChestGeometryTest {
	/** The box fills the block whichever way it is turned, and its top, which has the latch, is on the side of the facing. */
	@ParameterizedTest
	@CsvSource({"WEST, 0, 0, 0, 1, 16, 16, 0", "NORTH, 0, 0, 0, 16, 16, 1, 90", "EAST, 15, 0, 0, 16, 16, 16, 180", "SOUTH, 0, 0, 15, 16, 16, 16, 270"})
	void theLatchIsOnTheSideOfTheFacing(Facing facing, float x0, float y0, float z0, float x1, float y1, float z1, float turn) {
		assertArrayEquals(ApiaristChestGeometry.BOX, BioGeneratorGeometry.box(ApiaristChestGeometry.BOX, facing));
		float[] top = {0, 15, 0, 16, 16, 16};
		assertArrayEquals(new float[] {x0, y0, z0, x1, y1, z1}, BioGeneratorGeometry.box(top, facing));
		float[] combSide = {15, 0, 0, 16, 16, 16};
		assertArrayEquals(new float[] {0, 15, 0, 16, 16, 16}, BioGeneratorGeometry.box(combSide, facing));
		assertEquals(turn, ApiaristChestGeometry.turnDegrees(facing));
		assertEquals(90.0F, ApiaristChestGeometry.laidDegrees());
	}

	/** The item: comb on top, latch to the east, and the lid of every side, the narrow part of the sheet, above. */
	@Test
	void itemFacesOfTheSheet() {
		assertEquals(new FaceUv(32, 16, 48, 32, 90), sorted(ApiaristChestGeometry.itemFace(Face.UP)));
		assertEquals(new FaceUv(0, 16, 16, 32, 90), sorted(ApiaristChestGeometry.itemFace(Face.DOWN)));
		assertEquals(new FaceUv(32, 0, 48, 16, 90), sorted(ApiaristChestGeometry.itemFace(Face.EAST)));
		assertEquals(new FaceUv(16, 0, 32, 16, 90), sorted(ApiaristChestGeometry.itemFace(Face.WEST)));
		assertEquals(new FaceUv(48, 16, 64, 32, 90), sorted(ApiaristChestGeometry.itemFace(Face.NORTH)));
		assertEquals(new FaceUv(16, 16, 32, 32, 90), sorted(ApiaristChestGeometry.itemFace(Face.SOUTH)));
		// turned by 90, the first corner of the rectangle is the top right one: the lid is at the high end of the
		// latch side, and at the low end of the north one, where the sheet runs the other way
		assertEquals(48, ApiaristChestGeometry.itemFace(Face.EAST).u0());
		assertEquals(48, ApiaristChestGeometry.itemFace(Face.NORTH).u0());
	}

	private static FaceUv sorted(FaceUv uv) {
		return new FaceUv(Math.min(uv.u0(), uv.u1()), Math.min(uv.v0(), uv.v1()), Math.max(uv.u0(), uv.u1()), Math.max(uv.v0(), uv.v1()),
				uv.rotation());
	}
}
