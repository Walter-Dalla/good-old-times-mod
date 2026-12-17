package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.Blueprint.Cell;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The walk over a small blueprint; order and end read in StructureConstruction.advanceStep. */
class BlueprintTest {
	/** Two by two by two, from (-1, 5, -1), with the cells of a layer all different. */
	private static final Blueprint SMALL = new Blueprint(2, 2, -1, 5,
			(x, z) -> x == 0 ? z == 0 ? Cell.GROUND : Cell.WATER : z == 0 ? Cell.PLANT : Cell.CLEAR);

	private static String show(Blueprint.Walk walk) {
		return walk.x() + "," + walk.y() + "," + walk.z() + " " + walk.cell();
	}

	@Test
	void looksThenAdvancesZThenXThenY() {
		Blueprint.Walk walk = SMALL.walk();
		List<String> seen = new ArrayList<>();
		while (!walk.finished()) {
			seen.add(show(walk));
			walk.advance();
		}
		assertEquals(List.of(
				"-1,5,-1 GROUND", "-1,5,0 WATER", "0,5,-1 PLANT", "0,5,0 CLEAR",
				"-1,6,-1 GROUND", "-1,6,0 WATER", "0,6,-1 PLANT", "0,6,0 CLEAR"), seen);
	}

	@Test
	void finishedAtTheLastCell() {
		Blueprint.Walk walk = SMALL.walk();
		for (int i = 0; i < 7; i++) {
			walk.advance();
		}
		assertEquals("0,6,0 CLEAR", show(walk));
		assertFalse(walk.finished());
		walk.advance();
		assertTrue(walk.finished());
		walk.reset();
		assertFalse(walk.finished());
		assertEquals("-1,5,-1 GROUND", show(walk));
	}

	@Test
	void loadRestoresTheCursor() {
		Blueprint.Walk walk = SMALL.walk();
		for (int i = 0; i < 6; i++) {
			walk.advance();
		}
		assertEquals(new AreaCursor.Saved(1, 1, 0, false), walk.save());
		Blueprint.Walk loaded = SMALL.walk();
		loaded.load(walk.save());
		assertEquals("0,6,-1 PLANT", show(loaded));
		loaded.advance();
		loaded.advance();
		assertTrue(loaded.finished());
		Blueprint.Walk ended = SMALL.walk();
		ended.load(loaded.save());
		assertTrue(ended.finished());
	}

	@Test
	void positionOutsideTheBoxIsIgnoredAndWalksBackIn() {
		Blueprint.Walk walk = SMALL.walk();
		walk.load(new AreaCursor.Saved(0, 0, 9, false));
		assertEquals(Cell.IGNORE, walk.cell());
		walk.advance();
		assertEquals("0,5,-1 PLANT", show(walk));
	}
}
