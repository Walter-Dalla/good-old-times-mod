package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Land marks: linking along the axes, the box, breaking, signal lines, save and load. */
class MarkerLinksTest {
	/** A world of land marks, each holding a group. */
	private static final class World implements MarkerLinks.Marks {
		private final Map<Cell, MarkerLinks> marks = new HashMap<>();

		World place(int x, int y, int z) {
			marks.put(new Cell(x, y, z), new MarkerLinks());
			return this;
		}

		void remove(Cell cell) {
			marks.remove(cell);
		}

		@Override
		public boolean isMark(Cell cell) {
			return marks.containsKey(cell);
		}

		@Override
		public MarkerLinks group(Cell cell) {
			return marks.get(cell);
		}

		@Override
		public void setGroup(Cell cell, MarkerLinks group) {
			marks.put(cell, group);
		}
	}

	private static final Cell A = new Cell(0, 64, 0);

	@Test
	void aNewMarkIsInNoGroup() {
		MarkerLinks group = new MarkerLinks();
		assertFalse(group.isSet());
		assertNull(group.origin());
		for (int n = 0; n < MarkerLinks.AXES; n++) {
			assertFalse(group.hasAxis(n));
		}
		assertNull(group.box());
	}

	@Test
	void threeMarksMakeTheBoxOfTheExample() {
		World world = new World().place(0, 64, 0).place(10, 64, 0).place(0, 64, 7);
		assertTrue(MarkerLinks.tryConnection(world, A));
		MarkerLinks group = world.group(A);
		assertEquals(A, group.origin());
		assertEquals(new Cell(10, 64, 0), group.axis(0));
		assertFalse(group.hasAxis(1));
		assertEquals(new Cell(0, 64, 7), group.axis(2));
		assertEquals(new Box(0, 64, 0, 10, 64, 7), group.box());
		assertSame(group, world.group(new Cell(10, 64, 0)));
		assertSame(group, world.group(new Cell(0, 64, 7)));
		assertEquals(new Box(0, 64, 0, 10, 64, 7), MarkerLinks.area(world, new Cell(0, 64, 7)));
	}

	@Test
	void anAxisMarkOnTheNegativeSideGivesTheLowerBound() {
		World world = new World().place(0, 64, 0).place(-5, 64, 0).place(0, 60, 0);
		MarkerLinks.tryConnection(world, A);
		assertEquals(new Box(-5, 60, 0, 0, 64, 0), world.group(A).box());
	}

	@Test
	void theNearestMarkWinsAndThePositiveSideFirstAtTheSameDistance() {
		World near = new World().place(0, 64, 0).place(-2, 64, 0).place(5, 64, 0);
		MarkerLinks.tryConnection(near, A);
		assertEquals(new Cell(-2, 64, 0), near.group(A).axis(0));

		World tie = new World().place(0, 64, 0).place(-3, 64, 0).place(3, 64, 0);
		MarkerLinks.tryConnection(tie, A);
		assertEquals(new Cell(3, 64, 0), tie.group(A).axis(0));
	}

	@Test
	void theReachIs63Blocks() {
		World inReach = new World().place(0, 64, 0).place(63, 64, 0);
		assertTrue(MarkerLinks.tryConnection(inReach, A));
		World outOfReach = new World().place(0, 64, 0).place(64, 64, 0).place(-64, 64, 0);
		assertFalse(MarkerLinks.tryConnection(outOfReach, A));
		assertFalse(outOfReach.group(A).isSet());
	}

	@Test
	void aMarkInAnotherGroupIsSkippedAndTheSearchGoesOn() {
		World world = new World().place(5, 64, 0).place(5, 64, 8);
		MarkerLinks.tryConnection(world, new Cell(5, 64, 0));
		world.place(0, 64, 0).place(0, 64, 3).place(-9, 64, 0);
		assertTrue(MarkerLinks.linkTo(world, A, new Cell(0, 64, 3), 2));
		// on x, A meets the grouped mark (5, 64, 0) first: refused, the search goes on to (-9, 64, 0)
		assertTrue(MarkerLinks.scanAxis(world, A, 0));
		assertEquals(new Cell(-9, 64, 0), world.group(A).axis(0));
		assertEquals(new Box(-9, 64, 0, 0, 64, 3), world.group(A).box());
		assertFalse(world.group(new Cell(5, 64, 0)).hasAxis(0));
	}

	@Test
	void bothGroupedRefuse() {
		World world = new World().place(0, 64, 0).place(0, 64, 4).place(8, 64, 0).place(8, 64, 4);
		assertTrue(MarkerLinks.linkTo(world, A, new Cell(0, 64, 4), 2));
		assertTrue(MarkerLinks.linkTo(world, new Cell(8, 64, 0), new Cell(8, 64, 4), 2));
		assertFalse(MarkerLinks.linkTo(world, A, new Cell(8, 64, 0), 0));
		assertFalse(world.group(A).hasAxis(0));
	}

	@Test
	void aFreeMarkClickedJoinsTheGroupItFinds() {
		World world = new World().place(0, 64, 0).place(10, 64, 0).place(0, 70, 0);
		MarkerLinks.tryConnection(world, A);
		MarkerLinks group = world.group(A);
		assertEquals(new Cell(0, 70, 0), group.axis(1));
		World late = new World().place(0, 64, 0).place(10, 64, 0);
		MarkerLinks.tryConnection(late, A);
		late.place(0, 64, 9);
		// the new mark finds A on its z axis: it joins A's group as the z mark
		assertTrue(MarkerLinks.tryConnection(late, new Cell(0, 64, 9)));
		assertSame(late.group(A), late.group(new Cell(0, 64, 9)));
		assertEquals(new Box(0, 64, 0, 10, 64, 9), late.group(A).box());
	}

	@Test
	void aMarkJoiningAGroupTakesTheAxisFromTheOneThere() {
		World world = new World().place(0, 64, 0).place(10, 64, 0);
		MarkerLinks.tryConnection(world, A);
		world.place(-4, 64, 0);
		// the new mark finds A on x and takes the x axis of the group
		assertTrue(MarkerLinks.tryConnection(world, new Cell(-4, 64, 0)));
		assertEquals(new Cell(-4, 64, 0), world.group(A).axis(0));
		assertEquals(new Box(-4, 64, 0, 0, 64, 0), world.group(A).box());
	}

	@Test
	void theReplacedAxisMarkStaysHeldByTheOldGroupWhenItDissolves() {
		World world = new World().place(0, 64, 0).place(10, 64, 0);
		MarkerLinks.tryConnection(world, A);
		world.place(-4, 64, 0);
		MarkerLinks.tryConnection(world, new Cell(-4, 64, 0));
		Cell replaced = new Cell(10, 64, 0);
		assertSame(world.group(A), world.group(replaced));
		// breaking the origin frees only the marks the group still lists; the replaced one keeps it
		assertEquals(List.of(new Cell(-4, 64, 0)), MarkerLinks.destroy(world, A));
		assertTrue(world.group(replaced).isSet());
		assertFalse(world.group(new Cell(-4, 64, 0)).isSet());
	}

	@Test
	void breakingAnyMarkDissolvesTheWholeGroup() {
		World world = new World().place(0, 64, 0).place(10, 64, 0).place(0, 64, 7);
		MarkerLinks.tryConnection(world, A);
		Cell broken = new Cell(0, 64, 7);
		List<Cell> freed = MarkerLinks.destroy(world, broken);
		world.remove(broken);
		assertEquals(List.of(new Cell(10, 64, 0), A), freed);
		assertFalse(world.group(A).isSet());
		assertFalse(world.group(new Cell(10, 64, 0)).isSet());

		World again = new World().place(0, 64, 0).place(10, 64, 0).place(0, 64, 7);
		MarkerLinks.tryConnection(again, A);
		assertEquals(List.of(new Cell(10, 64, 0), new Cell(0, 64, 7)), MarkerLinks.destroy(again, A));
		assertFalse(again.group(new Cell(0, 64, 7)).isSet());
	}

	@Test
	void breakingAFreeMarkChangesNothing() {
		World world = new World().place(0, 64, 0);
		assertEquals(List.of(), MarkerLinks.destroy(world, A));
	}

	@Test
	void signalLinesShowOnTheAxesWithNoMark() {
		MarkerLinks free = new MarkerLinks();
		for (int n = 0; n < MarkerLinks.AXES; n++) {
			assertTrue(free.showsSignal(n));
		}
		World world = new World().place(0, 64, 0).place(10, 64, 0);
		MarkerLinks.tryConnection(world, A);
		MarkerLinks group = world.group(A);
		assertFalse(group.showsSignal(0));
		assertTrue(group.showsSignal(1));
		assertTrue(group.showsSignal(2));
		assertEquals(new Box(0, 64, 0, 63, 64, 0), MarkerLinks.signalLine(A, 0, true));
		assertEquals(new Box(0, 1, 0, 0, 64, 0), MarkerLinks.signalLine(A, 1, false));
		assertEquals(64, MarkerLinks.signalLine(A, 2, false).sizeZ());
	}

	@Test
	void aFreeMarkOffersItsOwnBlock() {
		World world = new World().place(3, 4, 5);
		assertEquals(Box.of(3, 4, 5), MarkerLinks.area(world, new Cell(3, 4, 5)));
	}

	@Test
	void onlyTheOriginSavesAndItRelinksOnLoad() {
		World world = new World().place(0, 64, 0).place(10, 64, 0).place(0, 64, 7);
		MarkerLinks.tryConnection(world, A);
		MarkerLinks group = world.group(A);
		assertTrue(group.savesAt(A));
		assertFalse(group.savesAt(new Cell(10, 64, 0)));
		Cell[] saved = { group.axis(0), group.axis(1), group.axis(2) };

		World loaded = new World().place(0, 64, 0).place(10, 64, 0).place(0, 64, 7);
		MarkerLinks.relink(loaded, A, saved);
		assertEquals(new Box(0, 64, 0, 10, 64, 7), loaded.group(A).box());
		assertSame(loaded.group(A), loaded.group(new Cell(10, 64, 0)));
	}

	@Test
	void aSavedAxisMarkThatIsGoneIsSkippedOnLoad() {
		World loaded = new World().place(0, 64, 0).place(0, 64, 7);
		MarkerLinks.relink(loaded, A, new Cell[] { new Cell(10, 64, 0), null, new Cell(0, 64, 7) });
		MarkerLinks group = loaded.group(A);
		assertFalse(group.hasAxis(0));
		assertEquals(new Box(0, 64, 0, 0, 64, 7), group.box());
	}

	@Test
	void boxSizes() {
		Box box = new Box(0, 64, 0, 10, 64, 7);
		assertEquals(11, box.sizeX());
		assertEquals(1, box.sizeY());
		assertEquals(8, box.sizeZ());
		assertTrue(box.contains(10, 64, 7));
		assertFalse(box.contains(11, 64, 7));
	}
}
