package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.builders.Blueprint.Box;
import com.goodoldtimes.buildcraft.builders.Blueprint.Kind;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

/** The blueprint model: cells, anchor, left turns, the box at a position and equality. */
class BlueprintTest {
	/** A cell named by where it was captured, with the left turns it has been given. */
	private record Cell(String name, int turns) {
		Cell(String name) {
			this(name, 0);
		}
	}

	private static final UnaryOperator<Cell> TURN = c -> new Cell(c.name(), c.turns() + 1);

	/** A 2 x 1 x 3 blueprint whose cell (x, 0, z) is named "x,z", anchored at (1, 0, 2). */
	private static Blueprint<Cell> labelled() {
		Blueprint<Cell> bpt = Blueprint.captureBlueprint(2, 1, 3, (x, y, z) -> new Cell(x + "," + z));
		bpt.setAnchor(1, 0, 2);
		return bpt;
	}

	@Test
	void aNewBlueprintIsEmptyAndAnchoredAtItsCorner() {
		Blueprint<Cell> bpt = new Blueprint<>(Kind.BLUEPRINT, 2, 3, 4);
		assertEquals(Kind.BLUEPRINT, bpt.kind());
		assertEquals(0, bpt.anchorX());
		assertEquals(0, bpt.anchorY());
		assertEquals(0, bpt.anchorZ());
		assertNull(bpt.name());
		assertNull(bpt.get(1, 2, 3));
		assertThrows(IllegalArgumentException.class, () -> new Blueprint<>(Kind.TEMPLATE, 0, 1, 1));
		assertThrows(IndexOutOfBoundsException.class, () -> bpt.get(2, 0, 0));
	}

	@Test
	void anEmptyNameIsNoName() {
		Blueprint<Cell> bpt = labelled();
		bpt.setName("tower");
		assertEquals("tower", bpt.name());
		bpt.setName("");
		assertNull(bpt.name());
	}

	@Test
	void aLeftTurnSwapsTheSizesAndMovesEachCell() {
		Blueprint<Cell> bpt = labelled();
		bpt.rotateLeft(TURN);
		assertEquals(3, bpt.sizeX());
		assertEquals(1, bpt.sizeY());
		assertEquals(2, bpt.sizeZ());
		// The cell at (x, z) goes to (old z size - 1 - z, x).
		assertEquals("0,2", bpt.get(0, 0, 0).name());
		assertEquals("1,2", bpt.get(0, 0, 1).name());
		assertEquals("0,1", bpt.get(1, 0, 0).name());
		assertEquals("1,1", bpt.get(1, 0, 1).name());
		assertEquals("0,0", bpt.get(2, 0, 0).name());
		assertEquals("1,0", bpt.get(2, 0, 1).name());
		assertEquals(1, bpt.get(2, 0, 1).turns());
	}

	@Test
	void theAnchorFollowsItsCell() {
		Blueprint<Cell> bpt = labelled();
		assertEquals("1,2", bpt.get(1, 0, 2).name());
		bpt.rotateLeft(TURN);
		assertEquals(0, bpt.anchorX());
		assertEquals(0, bpt.anchorY());
		assertEquals(1, bpt.anchorZ());
		assertEquals("1,2", bpt.get(bpt.anchorX(), bpt.anchorY(), bpt.anchorZ()).name());
	}

	@Test
	void aLeftTurnCarriesPositiveXTowardPositiveZ() {
		// A row along +x from the anchor ends as a row along +z from it.
		Blueprint<Cell> bpt = Blueprint.captureBlueprint(3, 1, 1, (x, y, z) -> new Cell("" + x));
		bpt.rotateLeft(TURN);
		Box box = bpt.boxAt(0, 0, 0);
		assertEquals(new Box(0, 0, 0, 0, 0, 2), box);
		assertEquals("0", bpt.get(0, 0, 0).name());
		assertEquals("2", bpt.get(0, 0, 2).name());
	}

	@Test
	void nothingStaysNothingAndIsNotTurned() {
		Blueprint<Cell> bpt = new Blueprint<>(Kind.BLUEPRINT, 2, 1, 2);
		bpt.set(0, 0, 0, new Cell("a"));
		List<Cell> turned = new ArrayList<>();
		bpt.rotateLeft(c -> {
			turned.add(c);
			return c;
		});
		assertEquals(List.of(new Cell("a")), turned);
		assertEquals(new Cell("a"), bpt.get(1, 0, 0));
		assertNull(bpt.get(0, 0, 0));
	}

	@Test
	void fourLeftTurnsGiveTheSameBlueprint() {
		Blueprint<Cell> bpt = labelled();
		bpt.rotateLeft(4, c -> c);
		assertEquals(labelled(), bpt);
	}

	@Test
	void turnsByFacing() {
		// Fronts: west, north, east, south.
		assertEquals(0, Blueprint.buildLeftTurns(-1, 0));
		assertEquals(1, Blueprint.buildLeftTurns(0, -1));
		assertEquals(2, Blueprint.buildLeftTurns(1, 0));
		assertEquals(3, Blueprint.buildLeftTurns(0, 1));
		assertEquals(0, Blueprint.captureLeftTurns(-1, 0));
		assertEquals(3, Blueprint.captureLeftTurns(0, -1));
		assertEquals(2, Blueprint.captureLeftTurns(1, 0));
		assertEquals(1, Blueprint.captureLeftTurns(0, 1));
		assertThrows(IllegalArgumentException.class, () -> Blueprint.buildLeftTurns(1, 1));
		assertThrows(IllegalArgumentException.class, () -> Blueprint.captureLeftTurns(0, 0));
	}

	@Test
	void captureThenBuildWithTheSameFacingIsTheIdentity() {
		int[][] fronts = {{-1, 0}, {0, -1}, {1, 0}, {0, 1}};
		for (int[] front : fronts) {
			Blueprint<Cell> bpt = labelled();
			bpt.rotateLeft(Blueprint.captureLeftTurns(front[0], front[1]), TURN);
			bpt.rotateLeft(Blueprint.buildLeftTurns(front[0], front[1]), TURN);
			assertEquals(2, bpt.sizeX());
			assertEquals(3, bpt.sizeZ());
			assertEquals(1, bpt.anchorX());
			assertEquals(2, bpt.anchorZ());
			for (int x = 0; x < 2; x++) {
				for (int z = 0; z < 3; z++) {
					Cell cell = bpt.get(x, 0, z);
					assertEquals(x + "," + z, cell.name());
					assertEquals(0, cell.turns() % 4, "a cell is turned a whole number of times round");
				}
			}
		}
	}

	@Test
	void theAnchorIsTheTableMinusTheBoxMinimum() {
		Blueprint<Cell> bpt = labelled();
		bpt.anchorAtTable(10, 64, 5, 8, 63, 3);
		assertEquals(2, bpt.anchorX());
		assertEquals(1, bpt.anchorY());
		assertEquals(2, bpt.anchorZ());
	}

	@Test
	void theBoxAtAPositionPutsTheAnchorThere() {
		Blueprint<Cell> bpt = labelled();
		assertEquals(new Box(9, 64, 8, 10, 64, 10), bpt.boxAt(10, 64, 10));
	}

	@Test
	void templateMarksAreSwappedUnderPower() {
		assertTrue(Blueprint.templateMark(true, false));
		assertFalse(Blueprint.templateMark(false, false));
		assertFalse(Blueprint.templateMark(true, true));
		assertTrue(Blueprint.templateMark(false, true));

		Blueprint<Boolean> plain = Blueprint.captureTemplate(2, 2, 1, (x, y, z) -> y == 0, false);
		Blueprint<Boolean> powered = Blueprint.captureTemplate(2, 2, 1, (x, y, z) -> y == 0, true);
		assertEquals(Kind.TEMPLATE, plain.kind());
		for (int x = 0; x < 2; x++) {
			assertEquals(true, plain.get(x, 0, 0));
			assertEquals(false, plain.get(x, 1, 0));
			assertEquals(false, powered.get(x, 0, 0));
			assertEquals(true, powered.get(x, 1, 0));
		}
	}

	@Test
	void equalityIsByContent() {
		Blueprint<Cell> a = labelled();
		Blueprint<Cell> b = labelled();
		b.setName("other name");
		assertEquals(a, b);
		assertEquals(a.hashCode(), b.hashCode());

		b.setAnchor(0, 0, 0);
		assertNotEquals(a, b);

		Blueprint<Cell> c = labelled();
		c.set(0, 0, 0, null);
		assertNotEquals(a, c);
		assertNotEquals(c, a);

		Blueprint<Cell> d = labelled();
		d.set(0, 0, 0, new Cell("another"));
		assertNotEquals(a, d);

		Blueprint<Boolean> template = new Blueprint<>(Kind.TEMPLATE, 1, 1, 1);
		Blueprint<Boolean> blueprint = new Blueprint<>(Kind.BLUEPRINT, 1, 1, 1);
		assertNotEquals(template, blueprint);
	}

	@Test
	void aCopyIsIndependent() {
		Blueprint<Cell> a = labelled();
		a.setName("tower");
		Blueprint<Cell> copy = a.copy();
		assertEquals(a, copy);
		assertEquals("tower", copy.name());
		copy.rotateLeft(TURN);
		copy.set(0, 0, 0, null);
		assertEquals(labelled(), a);
	}
}
