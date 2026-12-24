package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.client.forestry.ApiaristChestGeometry.Place;
import com.goodoldtimes.client.forestry.ApiaristChestGeometry.Point;
import com.goodoldtimes.client.forestry.ApiaristChestGeometry.Rect;
import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import com.goodoldtimes.client.forestry.PlanterGeometry.Face;
import com.goodoldtimes.client.forestry.PlanterGeometry.FaceUv;

import java.util.HashSet;
import java.util.Set;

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

	@Test
	void everySlotHasItsPlace() {
		Set<Place> places = new HashSet<>();
		int slot = 0;
		for (int page = 0; page < 5; page++) {
			for (int row = 0; row < 5; row++) {
				for (int column = 0; column < 5; column++) {
					Place place = ApiaristChestGeometry.place(slot++);
					assertEquals(new Place(page, row, column, 100 + 18 * column, 21 + 18 * row), place);
					places.add(place);
				}
			}
		}
		assertEquals(125, places.size());
	}

	@Test
	void theEdgesOfThePages() {
		assertEquals(new Place(0, 0, 0, 100, 21), ApiaristChestGeometry.place(0));
		assertEquals(new Place(0, 4, 4, 172, 93), ApiaristChestGeometry.place(24));
		assertEquals(new Place(1, 0, 0, 100, 21), ApiaristChestGeometry.place(25));
		assertEquals(new Place(4, 4, 4, 172, 93), ApiaristChestGeometry.place(124));
	}

	@Test
	void buttonsOfTheOriginal() {
		assertEquals(new Rect(99, 7, 10, 12), ApiaristChestGeometry.PREVIOUS);
		assertEquals(new Rect(179, 7, 10, 12), ApiaristChestGeometry.NEXT);
	}

	@Test
	void pairingsGoInTwoRows() {
		assertEquals(new Point(8, 18), ApiaristChestGeometry.pairing(0));
		assertEquals(new Point(80, 18), ApiaristChestGeometry.pairing(4));
		assertEquals(new Point(8, 36), ApiaristChestGeometry.pairing(5));
		assertEquals(new Point(80, 36), ApiaristChestGeometry.pairing(9));
	}

	/** Chance, then the place of the mark on the sheet for a mutation not found and for a found one. */
	@ParameterizedTest
	@CsvSource({"4, 196, 0, 48", "5, 212, 0, 48", "9, 212, 0, 48", "10, 228, 0, 48", "11, 228, 0, 48", "12, 196, 16, 64", "14, 196, 16, 64",
			"15, 212, 16, 64", "19, 212, 16, 64", "20, 228, 16, 64", "100, 228, 16, 64"})
	void marksTellTheChance(int chance, int u, int unknownV, int foundV) {
		assertEquals(new Point(u, unknownV), ApiaristChestGeometry.mark(chance, false));
		assertEquals(new Point(u, foundV), ApiaristChestGeometry.mark(chance, true));
	}

	private static FaceUv sorted(FaceUv uv) {
		return new FaceUv(Math.min(uv.u0(), uv.u1()), Math.min(uv.v0(), uv.v1()), Math.max(uv.u0(), uv.u1()), Math.max(uv.v0(), uv.v1()),
				uv.rotation());
	}
}
