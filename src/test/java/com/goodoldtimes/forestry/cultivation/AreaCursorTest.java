package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The walk over an area, with no game: its order, what a pass looks at, what a reload keeps. */
class AreaCursorTest {
	private static List<Integer> cell(AreaCursor cursor) {
		return List.of(cursor.x(), cursor.y(), cursor.z());
	}

	/** Every cell one pass looks at, advancing before each look. */
	private static List<List<Integer>> pass(AreaCursor cursor) {
		List<List<Integer>> looks = new ArrayList<>();
		while (!cursor.finished()) {
			cursor.advance();
			looks.add(cell(cursor));
		}
		return looks;
	}

	@Test
	void advancesZThenXThenY() {
		AreaCursor cursor = new AreaCursor(2, 2, 3);
		assertEquals(List.of(0, 0, 0), cell(cursor));
		assertEquals(List.of(
				List.of(0, 0, 1), List.of(0, 0, 2),
				List.of(1, 0, 0), List.of(1, 0, 1), List.of(1, 0, 2),
				List.of(0, 1, 0), List.of(0, 1, 1), List.of(0, 1, 2),
				List.of(1, 1, 0), List.of(1, 1, 1), List.of(1, 1, 2),
				List.of(0, 1, 0)), pass(cursor));
	}

	@Test
	void startCornerIsNeverLookedAt() {
		AreaCursor cursor = new AreaCursor(21, 13, 21);
		assertFalse(pass(cursor).contains(List.of(0, 0, 0)));
		cursor.reset();
		assertFalse(cursor.finished());
		assertEquals(List.of(0, 0, 0), cell(cursor));
		assertFalse(pass(cursor).contains(List.of(0, 0, 0)), "nor in the next pass");
	}

	@Test
	void lastLookRepeatsTheTopCorner() {
		AreaCursor cursor = new AreaCursor(21, 13, 21);
		List<List<Integer>> looks = pass(cursor);
		assertTrue(cursor.finished());
		assertEquals(List.of(0, 12, 0), looks.getLast());
		assertEquals(2, looks.stream().filter(List.of(0, 12, 0)::equals).count());
	}

	/** All the cells but the start corner, and one of them twice. */
	@Test
	void cellsLookedAtInOnePass() {
		HashSet<List<Integer>> expected = new HashSet<>();
		int cells = 0;
		for (int y = 0; y < 13; y++) {
			for (int x = 0; x < 21; x++) {
				for (int z = 0; z < 21; z++) {
					expected.add(List.of(x, y, z));
					cells++;
				}
			}
		}
		expected.remove(List.of(0, 0, 0));
		List<List<Integer>> looks = pass(new AreaCursor(21, 13, 21));
		assertEquals(cells, looks.size());
		assertEquals(5733, looks.size());
		assertEquals(expected, new HashSet<>(looks));
	}

	@Test
	void loadRestoresTheWalk() {
		AreaCursor walked = new AreaCursor(3, 2, 3);
		for (int i = 0; i < 7; i++) {
			walked.advance();
		}
		AreaCursor.Saved saved = walked.save();
		AreaCursor loaded = new AreaCursor(3, 2, 3);
		loaded.load(saved.x(), saved.y(), saved.z(), saved.finished());
		assertEquals(pass(walked), pass(loaded), "it goes on from the saved cell");

		AreaCursor.Saved end = walked.save();
		assertEquals(new AreaCursor.Saved(0, 1, 0, true), end);
		AreaCursor over = new AreaCursor(3, 2, 3);
		over.load(end.x(), end.y(), end.z(), end.finished());
		assertTrue(over.finished(), "a finished pass is still finished");
	}
}
