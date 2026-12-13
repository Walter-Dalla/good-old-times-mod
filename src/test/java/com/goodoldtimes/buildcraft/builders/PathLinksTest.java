package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Path marks: the radius search, the two links, the path, removal, save and load. */
class PathLinksTest {
	/** A world of path marks. */
	private static final class World implements PathLinks.PathMarks {
		private final Map<Cell, PathLinks> marks = new HashMap<>();

		PathLinks place(int x, int y, int z) {
			PathLinks mark = new PathLinks(new Cell(x, y, z));
			marks.put(mark.self(), mark);
			return mark;
		}

		@Override
		public PathLinks at(Cell cell) {
			return marks.get(cell);
		}
	}

	/**
	 * The cube of a radius as the reference builds it: x, then y, then z rising, then a stable sort by
	 * squared distance.
	 */
	private static List<Cell> referenceOrder(int radius) {
		List<Cell> cells = new ArrayList<>();
		for (int x = -radius; x <= radius; x++) {
			for (int y = -radius; y <= radius; y++) {
				for (int z = -radius; z <= radius; z++) {
					cells.add(new Cell(x, y, z));
				}
			}
		}
		cells.sort(Comparator.comparingInt(c -> c.x() * c.x() + c.y() * c.y() + c.z() * c.z()));
		return cells;
	}

	/** Ticks until the search ends; fails past the longest search. */
	private static Cell searchUntilDone(PathLinks mark, World world) {
		for (int t = 0; t < 3000 && mark.searching(); t++) {
			Cell linked = mark.tick(world);
			if (linked != null) {
				return linked;
			}
		}
		assertFalse(mark.searching());
		return null;
	}

	@Test
	void theRadiusOrderIsTheReferenceOrder() {
		for (int radius : new int[] { 1, 3, 6 }) {
			PathLinks.RadiusOrder order = new PathLinks.RadiusOrder(radius);
			List<Cell> walked = new ArrayList<>();
			for (Cell c = order.next(); c != null; c = order.next()) {
				walked.add(c);
			}
			assertEquals(referenceOrder(radius), walked, "radius " + radius);
		}
	}

	@Test
	void theFullSearchWalks2146689Cells() {
		PathLinks.RadiusOrder order = new PathLinks.RadiusOrder(PathLinks.SEARCH_SIZE);
		int count = 0;
		Cell last = null;
		for (Cell c = order.next(); c != null; c = order.next()) {
			count++;
			last = c;
		}
		assertEquals(129 * 129 * 129, count);
		assertEquals(new Cell(64, 64, 64), last);
	}

	@Test
	void aSearchWithNoPartnerEndsAfter2147Ticks() {
		World world = new World();
		PathLinks alone = world.place(0, 64, 0);
		assertTrue(alone.tryConnection());
		int ticks = 0;
		while (alone.searching()) {
			assertNull(alone.tick(world));
			ticks++;
		}
		assertEquals(2147, ticks);
	}

	@Test
	void theSearchLooksAt1000CellsPerTick() {
		Cell partner = new Cell(10, 0, 0);
		int index = referenceOrder(10).indexOf(partner);
		int expectedTick = index / PathLinks.CELLS_PER_TICK + 1;
		World world = new World();
		PathLinks mark = world.place(0, 64, 0);
		world.place(10, 64, 0);
		mark.tryConnection();
		int tick = 0;
		Cell linked = null;
		while (linked == null && mark.searching()) {
			linked = mark.tick(world);
			tick++;
		}
		assertEquals(new Cell(10, 64, 0), linked);
		assertEquals(expectedTick, tick);
		assertTrue(expectedTick > 1);
	}

	@Test
	void threeMarksInARowMakeOnePathInWalkingOrder() {
		World world = new World();
		PathLinks a = world.place(0, 64, 0);
		PathLinks b = world.place(5, 64, 0);
		PathLinks c = world.place(10, 64, 0);
		a.tryConnection();
		assertEquals(b.self(), searchUntilDone(a, world));
		c.tryConnection();
		assertEquals(b.self(), searchUntilDone(c, world));
		assertEquals(a.self(), b.link(0));
		assertEquals(c.self(), b.link(1));
		assertTrue(b.isFullyConnected());
		assertEquals(List.of(a.self(), b.self(), c.self()), a.path(world));
		assertEquals(List.of(c.self(), b.self(), a.self()), c.path(world));
		// from the middle only the first link's side is walked
		assertEquals(List.of(b.self(), a.self()), b.path(world));
	}

	@Test
	void aFullyLinkedMarkRefusesAFourthOne() {
		World world = new World();
		PathLinks a = world.place(0, 64, 0);
		PathLinks b = world.place(5, 64, 0);
		PathLinks c = world.place(10, 64, 0);
		a.tryConnection();
		searchUntilDone(a, world);
		c.tryConnection();
		searchUntilDone(c, world);
		assertFalse(b.tryConnection());
		// the fourth mark is nearest to b (3 away), but b is fully linked: it links to a instead
		PathLinks d = world.place(5, 64, 3);
		d.tryConnection();
		assertEquals(a.self(), searchUntilDone(d, world));
		assertFalse(b.isLinkedTo(d.self()));
		assertEquals(d.self(), a.link(1));
	}

	@Test
	void aMarkAlreadyLinkedIsSkipped() {
		World world = new World();
		PathLinks a = world.place(0, 64, 0);
		PathLinks b = world.place(2, 64, 0);
		PathLinks c = world.place(0, 64, 9);
		a.tryConnection();
		searchUntilDone(a, world);
		assertTrue(a.isLinkedTo(b.self()));
		a.tryConnection();
		assertEquals(c.self(), searchUntilDone(a, world));
		assertTrue(a.isFullyConnected());
		assertFalse(a.tryConnection());
	}

	@Test
	void aMarkFilledDuringItsOwnSearchStillLinksTheOneItFinds() {
		World world = new World();
		PathLinks a = world.place(0, 64, 0);
		PathLinks b = world.place(0, 64, 2);
		PathLinks c = world.place(0, 64, -2);
		PathLinks d = world.place(0, 64, 5);
		assertTrue(a.tryConnection());
		// before a's search runs, b and c link to a and fill it
		b.tryConnection();
		assertEquals(a.self(), searchUntilDone(b, world));
		c.tryConnection();
		assertEquals(a.self(), searchUntilDone(c, world));
		assertTrue(a.isFullyConnected());
		// a skips b and c (already linked) and finds d: d keeps the link, a has no room for it
		assertEquals(d.self(), searchUntilDone(a, world));
		assertEquals(b.self(), a.link(0));
		assertEquals(c.self(), a.link(1));
		assertFalse(a.isLinkedTo(d.self()));
		assertEquals(a.self(), d.link(0));
		assertNull(d.link(1));
	}

	@Test
	void aClickDuringASearchStartsNoOther() {
		World world = new World();
		PathLinks a = world.place(0, 64, 0);
		assertTrue(a.tryConnection());
		assertFalse(a.tryConnection());
	}

	@Test
	void removalUnlinksBothNeighbours() {
		World world = new World();
		PathLinks a = world.place(0, 64, 0);
		PathLinks b = world.place(5, 64, 0);
		PathLinks c = world.place(10, 64, 0);
		a.tryConnection();
		searchUntilDone(a, world);
		c.tryConnection();
		searchUntilDone(c, world);
		b.remove(world);
		assertNull(a.link(0));
		assertNull(c.link(0));
		assertNull(b.link(0));
		assertNull(b.link(1));
		assertEquals(List.of(a.self()), a.path(world));
	}

	@Test
	void savedLinksAreRestoredOnLoadWithoutDuplicates() {
		World world = new World();
		PathLinks a = world.place(0, 64, 0);
		PathLinks b = world.place(5, 64, 0);
		PathLinks c = world.place(10, 64, 0);
		a.tryConnection();
		searchUntilDone(a, world);
		c.tryConnection();
		searchUntilDone(c, world);

		World loaded = new World();
		PathLinks la = loaded.place(0, 64, 0);
		PathLinks lb = loaded.place(5, 64, 0);
		PathLinks lc = loaded.place(10, 64, 0);
		la.restore(loaded, a.link(0), a.link(1));
		lb.restore(loaded, b.link(0), b.link(1));
		lc.restore(loaded, c.link(0), c.link(1));
		assertEquals(a.self(), lb.link(0));
		assertEquals(c.self(), lb.link(1));
		assertNull(la.link(1));
		assertNull(lc.link(1));
		assertEquals(List.of(la.self(), lb.self(), lc.self()), la.path(loaded));
	}

	@Test
	void aSavedLinkToAMarkThatIsGoneIsSkipped() {
		World loaded = new World();
		PathLinks a = loaded.place(0, 64, 0);
		a.restore(loaded, new Cell(5, 64, 0), null);
		assertNull(a.link(0));
	}
}
