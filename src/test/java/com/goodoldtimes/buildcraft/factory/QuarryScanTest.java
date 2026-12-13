package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The quarry's search for its next block. */
class QuarryScanTest {
	/** Every cell at or below {@code top} is solid unless set otherwise; counts the reads. */
	private static final class World implements QuarryScan.Cells {
		final Map<Cell, DigKind> kinds = new HashMap<>();
		final int top;
		int reads;

		World(int top) {
			this.top = top;
		}

		@Override
		public DigKind kind(int x, int y, int z) {
			reads++;
			return kinds.getOrDefault(new Cell(x, y, z), y <= top ? DigKind.SOLID : DigKind.SOFT);
		}

		void dig(Cell cell) {
			kinds.put(cell, DigKind.SOFT);
		}
	}

	/** Digs every target in turn; the cells as dig-area indices x, y, z, the way the jshell prints them. */
	private static String digAll(QuarryScan scan, World world, QuarryArea area) {
		StringBuilder out = new StringBuilder();
		for (Cell cell = scan.next(world); cell != null; cell = scan.next(world)) {
			world.dig(cell);
			out.append(cell.x() - area.xMin() - 1).append(cell.y()).append(cell.z() - area.zMin() - 1).append(' ');
		}
		return out.toString().trim();
	}

	@Test
	void theSerpentineOfA3By3AreaFollowsTheOriginal() {
		// expected from a jshell stepping of the original's search loop, quarry at height 0, layers 3 to 1
		QuarryArea area = new QuarryArea(0, 0, 0, 4, 4, 4);
		assertEquals("232 231 230 130 131 132 032 031 030 020 021 022 122 121 120 220 221 222 "
				+ "212 211 210 110 111 112 012 011 010", digAll(new QuarryScan(area, 0, 1), new World(100), area));
	}

	@Test
	void negativeLayersKeepTheSerpentine() {
		// the same stepping with Math.floorMod parities, quarry at height -4, layers -1 to -2
		QuarryArea area = new QuarryArea(-20, -4, -30, -16, 0, -26);
		assertEquals("2-12 2-11 2-10 1-10 1-11 1-12 0-12 0-11 0-10 0-20 0-21 0-22 1-22 1-21 1-20 2-20 2-21 2-22",
				digAll(new QuarryScan(area, -4, -2), new World(100), area));
	}

	@Test
	void lavaClosesItsColumnAndWaterDoesNot() {
		QuarryArea area = new QuarryArea(0, 10, 0, 2, 14, 2);
		World world = new World(12);
		world.kinds.put(new Cell(1, 12, 1), DigKind.SOFT);
		QuarryScan scan = new QuarryScan(area, 10, 0);
		assertEquals(new Cell(1, 11, 1), scan.next(world));

		World lava = new World(12);
		lava.kinds.put(new Cell(1, 12, 1), DigKind.BLOCKING);
		assertNull(new QuarryScan(area, 10, 0).next(lava));
	}

	@Test
	void aTargetFoundBlockingOnArrivalClosesItsColumn() {
		QuarryArea area = new QuarryArea(0, 10, 0, 2, 14, 2);
		World world = new World(12);
		QuarryScan scan = new QuarryScan(area, 10, 11);
		Cell first = scan.next(world);
		assertEquals(new Cell(1, 12, 1), first);
		scan.markBlocking(first.x(), first.z());
		assertNull(scan.next(world));
	}

	@Test
	void noTargetReturnsNoneAndStaysDoneWithoutReading() {
		QuarryArea area = new QuarryArea(0, 10, 0, 4, 14, 4);
		World world = new World(-100);
		QuarryScan scan = new QuarryScan(area, 10, 0);
		assertNull(scan.next(world));
		int reads = world.reads;
		assertEquals(9 * 14, reads);
		assertNull(scan.next(world));
		assertEquals(reads, world.reads);
		assertTrue(scan.layer() < 0);
	}

	@Test
	void aWholeDigReadsLessThanTwiceItsCells() {
		QuarryArea area = QuarryArea.defaultBox(0, 60, 0, QuarryArea.Looking.POSITIVE_X);
		World world = new World(63);
		QuarryScan scan = new QuarryScan(area, 60, 0);
		int targets = 0;
		for (Cell cell = scan.next(world); cell != null; cell = scan.next(world)) {
			world.dig(cell);
			targets++;
		}
		int cells = 9 * 9 * 64;
		assertEquals(cells, targets);
		assertTrue(world.reads < 2 * cells, "reads " + world.reads);
	}

	@Test
	void aLoadedScanGoesOnWhereTheSavedOneStopped() {
		QuarryArea area = new QuarryArea(0, 0, 0, 4, 4, 4);
		World world = new World(100);
		world.kinds.put(new Cell(2, 3, 2), DigKind.BLOCKING);
		QuarryScan scan = new QuarryScan(area, 0, 1);
		for (int i = 0; i < 10; i++) {
			world.dig(scan.next(world));
		}
		QuarryScan loaded = new QuarryScan(area, 1, scan.layer(), scan.index(), scan.blockedColumns());
		World copy = new World(100);
		copy.kinds.putAll(world.kinds);
		assertEquals(digAll(scan, world, area), digAll(loaded, copy, area));
	}
}
