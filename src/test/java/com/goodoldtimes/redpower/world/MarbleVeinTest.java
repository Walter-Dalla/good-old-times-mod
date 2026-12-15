package com.goodoldtimes.redpower.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * The marble vein rule over synthetic worlds: every block is either air or stone, and the marble
 * placed is recorded. The expected counts and distances were stepped from the reference statements.
 */
class MarbleVeinTest {
	private static final int PLENTY = 1_000_000;
	private static final int Y = 40;

	record Pos(int x, int y, int z) {
	}

	interface Air {
		boolean at(int x, int y, int z);
	}

	/** Stone wherever {@code air} says no. */
	static final class StoneWorld implements MarbleVein.World {
		final Air air;
		final Set<Pos> marble = new LinkedHashSet<>();

		StoneWorld(Air air) {
			this.air = air;
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			return air.at(x, y, z);
		}

		@Override
		public boolean isStone(int x, int y, int z) {
			return !air.at(x, y, z) && !marble.contains(new Pos(x, y, z));
		}

		@Override
		public void setMarble(int x, int y, int z) {
			assertTrue(isStone(x, y, z), "marble replaces only stone");
			marble.add(new Pos(x, y, z));
		}

		/** Steps from the first marble to the farthest one. */
		int farthest() {
			Pos first = marble.iterator().next();
			return marble.stream().mapToInt(pos -> Math.abs(pos.x() - first.x()) + Math.abs(pos.y() - first.y())
					+ Math.abs(pos.z() - first.z())).max().orElseThrow();
		}

		int minY() {
			return marble.stream().mapToInt(Pos::y).min().orElseThrow();
		}

		int maxY() {
			return marble.stream().mapToInt(Pos::y).max().orElseThrow();
		}
	}

	private static StoneWorld cellAt(int cellY) {
		return new StoneWorld((x, y, z) -> x == 0 && y == cellY && z == 0);
	}

	@Test
	void originInStoneFailsAndWritesNothing() {
		StoneWorld world = new StoneWorld((x, y, z) -> false);
		assertFalse(MarbleVein.place(world, 0, Y, 0, PLENTY));
		assertTrue(world.marble.isEmpty());
	}

	@Test
	void oneAirCellInSolidStone() {
		StoneWorld world = cellAt(Y);
		assertTrue(MarbleVein.place(world, 0, Y, 0, PLENTY));
		assertEquals(new Pos(0, Y + 1, 0), world.marble.iterator().next());
		assertEquals(732, world.marble.size());
		assertEquals(9, world.farthest());
		assertEquals(32, world.minY());
		assertEquals(48, world.maxY());
	}

	@Test
	void budgetCountsOnlyMarble() {
		StoneWorld world = cellAt(Y);
		assertTrue(MarbleVein.place(world, 0, Y, 0, 50));
		assertEquals(50, world.marble.size());
		assertEquals(3, world.farthest());
		assertEquals(39, world.minY());
		assertEquals(44, world.maxY());
	}

	@Test
	void budgetZeroWritesNothing() {
		StoneWorld world = cellAt(Y);
		assertTrue(MarbleVein.place(world, 0, Y, 0, 0));
		assertTrue(world.marble.isEmpty());
	}

	@Test
	void veinFollowsATunnel() {
		StoneWorld world = new StoneWorld((x, y, z) -> x >= 0 && x <= 30 && y == Y && z == 0);
		assertTrue(MarbleVein.place(world, 0, Y, 0, PLENTY));
		assertEquals(5052, world.marble.size());
		assertEquals(39, world.farthest());
		assertEquals(37, world.marble.stream().mapToInt(Pos::x).max().orElseThrow());
	}

	@Test
	void climbAcceptsStoneUpToOneAboveTheLimit() {
		StoneWorld world = new StoneWorld((x, y, z) -> y < 97);
		assertTrue(MarbleVein.place(world, 0, 60, 0, 10));
		assertEquals(new Pos(0, 97, 0), world.marble.iterator().next());
		assertEquals(10, world.marble.size());
	}

	@Test
	void climbGivesUpAboveTheLimit() {
		StoneWorld world = new StoneWorld((x, y, z) -> y < 98);
		assertFalse(MarbleVein.place(world, 0, 60, 0, 10));
		assertTrue(world.marble.isEmpty());
	}

	@Test
	void spreadingHasNoHeightLimit() {
		StoneWorld world = cellAt(95);
		assertTrue(MarbleVein.place(world, 0, 95, 0, PLENTY));
		assertEquals(732, world.marble.size());
		assertEquals(103, world.maxY());
	}
}
