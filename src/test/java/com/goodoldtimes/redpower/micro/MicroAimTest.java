package com.goodoldtimes.redpower.micro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
}
