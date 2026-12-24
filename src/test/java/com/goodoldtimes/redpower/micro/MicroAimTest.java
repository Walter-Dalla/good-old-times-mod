package com.goodoldtimes.redpower.micro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.redpower.micro.MicroGeometry.Box;

class MicroAimTest {
	private static final int BOTTOM = 0;
	private static final int TOP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	/** The edge between the north and the west faces. */
	private static final int NORTH_WEST = 18;

	private static SortedMap<Integer, Box> boxes(Object... placesAndShapes) {
		SortedMap<Integer, Box> boxes = new TreeMap<>();
		for (int i = 0; i < placesAndShapes.length; i += 2) {
			int place = (int) placesAndShapes[i];
			boxes.put(place, MicroGeometry.bounds(place, Micro.Shape.parse((String) placesAndShapes[i + 1])));
		}
		return boxes;
	}

	@Test
	void theNearestPartIsHit() {
		SortedMap<Integer, Box> boxes = boxes(BOTTOM, "cover_2", TOP, "cover_1");
		assertEquals(new MicroAim.Hit(TOP, TOP, 0.5, 1, 0.5), MicroAim.aim(boxes, 0.5, 2, 0.5, 0, -4, 0));
		assertEquals(new MicroAim.Hit(BOTTOM, NORTH, 0.5, 0.125, 0), MicroAim.aim(boxes, 0.5, 0.125, -1, 0, 0, 2));
	}

	/** Both have their north side in the same plane, and the point is in both. */
	@Test
	void theLowerPlaceWinsATie() {
		SortedMap<Integer, Box> boxes = boxes(BOTTOM, "cover_2", NORTH_WEST, "strip_2");
		assertEquals(BOTTOM, MicroAim.aim(boxes, 0.125, 0.125, -1, 0, 0, 2).place());
		assertEquals(NORTH_WEST, MicroAim.aim(boxes, 0.125, 0.5, -1, 0, 0, 2).place());
		assertEquals(BOTTOM, MicroAim.clicked(boxes, NORTH, 0.125, 0.125, 0));
		assertEquals(NORTH_WEST, MicroAim.clicked(boxes, NORTH, 0.125, 0.5, 0));
	}

	@Test
	void aRayThatPassesOrStopsShortHitsNothing() {
		SortedMap<Integer, Box> boxes = boxes(BOTTOM, "cover_2");
		assertNull(MicroAim.aim(boxes, 0.5, 0.5, -1, 0, 0, 3), "over the cover");
		assertNull(MicroAim.aim(boxes, 0.5, 2, 0.5, 0, -1.7, 0), "short of the cover");
		assertNull(MicroAim.aim(boxes, 0.5, 2, 0.5, 0, 1, 0), "away from the cover");
		assertNull(MicroAim.aim(boxes(), 0.5, 2, 0.5, 0, -4, 0), "no part");
	}

	@Test
	void aRayFromInsideABoxHitsTheSideItLeavesBy() {
		SortedMap<Integer, Box> boxes = boxes(BOTTOM, "cover_4");
		assertEquals(new MicroAim.Hit(BOTTOM, SOUTH, 0.5, 0.25, 1), MicroAim.aim(boxes, 0.5, 0.25, 0.5, 0, 0, 2));
	}

	/** The client rounds the point; a point on another side of the part is not on the face clicked. */
	@Test
	void aClickFindsThePartOfItsFace() {
		SortedMap<Integer, Box> boxes = boxes(BOTTOM, "cover_1", WEST, "cover_1");
		assertEquals(BOTTOM, MicroAim.clicked(boxes, TOP, 0.5, 0.12500001, 0.5));
		assertEquals(WEST, MicroAim.clicked(boxes, 5, 0.125, 0.5, 0.5));
		assertEquals(-1, MicroAim.clicked(boxes, TOP, 0.5, 0.5, 0.5));
	}

	/** From each point of a face to the next one, a line is crossed exactly where the click starts to mean another place. */
	@Test
	void theLinesOfAFaceSplitItAsTheClickDoes() {
		for (Micro.Family family : Micro.Family.values()) {
			for (int face = 0; face < 6; face++) {
				for (int i = 0; i < 31; i++) {
					for (int j = 0; j < 31; j++) {
						// No point on a line, nor on a corner of two.
						double a = (i + 0.5) / 32;
						double b = (j + 0.3) / 32;
						assertSplit(family, face, a, b, a + 1.0 / 32, b);
						assertSplit(family, face, a, b, a, b + 1.0 / 32);
					}
				}
			}
		}
	}

	private static void assertSplit(Micro.Family family, int face, double a0, double b0, double a1, double b1) {
		boolean another = !tries(family, face, a0, b0).equals(tries(family, face, a1, b1));
		boolean crossed = MicroAim.faceRegions(family, face, 1).stream().anyMatch(line -> {
			double[] from = onFace(face, line.x0(), line.y0(), line.z0());
			double[] to = onFace(face, line.x1(), line.y1(), line.z1());
			return side(from, to, a0, b0) * side(from, to, a1, b1) < 0
					&& side(new double[] {a0, b0}, new double[] {a1, b1}, from[0], from[1]) * side(new double[] {a0, b0}, new double[] {a1, b1}, to[0], to[1]) < 0;
		});
		String where = family + " face " + face + " from " + a0 + " " + b0 + " to " + a1 + " " + b1;
		if (family == Micro.Family.COLUMN) {
			// Only the middle takes a column: the lines between the sides mean nothing for it.
			assertEquals(true, crossed || !another, where);
		} else {
			assertEquals(another, crossed, where);
		}
	}

	private static List<Micro.Try> tries(Micro.Family family, int face, double a, double b) {
		double depth = face & 1;
		return switch (face >> 1) {
			case 0 -> Micro.tries(family, face, a, depth, b, -1);
			case 1 -> Micro.tries(family, face, a, b, depth, -1);
			default -> Micro.tries(family, face, depth, a, b, -1);
		};
	}

	private static double[] onFace(int face, double x, double y, double z) {
		return switch (face >> 1) {
			case 0 -> new double[] {x, z};
			case 1 -> new double[] {x, y};
			default -> new double[] {y, z};
		};
	}

	/** Which side of the line from one point to the other a point is on, by its sign. */
	private static double side(double[] from, double[] to, double a, double b) {
		return (to[0] - from[0]) * (b - from[1]) - (to[1] - from[1]) * (a - from[0]);
	}
}
