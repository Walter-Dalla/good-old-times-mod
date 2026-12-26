package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The search over maps drawn in letters. The sides expected are those the original answered to the same maps: the last
 * lines of the oracle case redpower-tube. That the rule equals the original in general is the case's work.
 */
class TubeRouterTest {
	private static final int DOWN = 0;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;

	private record Pair(int a, int b) {
	}

	/** The rows of the table of classes in docs/modpack/redpower-2-tubos.md. */
	@Test
	void compatibilityFollowsTheTable() {
		Set<Pair> joined = new HashSet<>();
		joined.add(new Pair(0, 17));
		joined.add(new Pair(17, 18));
		for (int colour = 1; colour <= 16; colour++) {
			joined.add(new Pair(0, colour));
			joined.add(new Pair(colour, 17));
			joined.add(new Pair(17, 18 + colour));
			joined.add(new Pair(18, 18 + colour));
		}
		for (int a = 0; a <= 34; a++) {
			for (int b = 0; b <= 34; b++) {
				boolean expected = a == b || joined.contains(new Pair(a, b)) || joined.contains(new Pair(b, a));
				assertEquals(expected, TubeRouter.compatible(a, b), a + " with " + b);
			}
		}
	}

	/** These names are in saved worlds. */
	@Test
	void savedNamesOfTheKindsStay() {
		assertEquals(List.of("pneumatic", "redstone", "restriction"), Arrays.stream(TubeKind.values()).map(TubeKind::id).toList());
		assertEquals(TubeKind.PNEUMATIC, TubeKind.byId("pneumatic"));
		assertEquals(TubeKind.REDSTONE, TubeKind.byId("redstone"));
		assertEquals(TubeKind.RESTRICTION, TubeKind.byId("restriction"));
		assertNull(TubeKind.byId("magnetic"));
	}

	@Test
	void restrictionTubeIsTheLastChoice() {
		assertEquals(NORTH, search(TubeItem.SEEKING, EAST,
				"+++C",
				"@RC "));
		assertEquals(EAST, search(TubeItem.SEEKING, DOWN,
				"+  ",
				"@RC"));
	}

	@Test
	void fullChestIsSkipped() {
		assertEquals(EAST, search(TubeItem.SEEKING, WEST, "F@++C"));
	}

	/** The start direction is free; the others tie, and the queue's own order decides. */
	@Test
	void tieIsWonAsTheOriginalHasIt() {
		assertEquals(EAST, search(TubeItem.SEEKING, SOUTH,
				" C ",
				"C@C",
				" + "));
		assertEquals(SOUTH, search(TubeItem.SEEKING, NORTH,
				" F ",
				"C@C",
				" C "));
		assertEquals(SOUTH, search(TubeItem.SEEKING, DOWN,
				"  C  ",
				"  +  ",
				"C+@+C",
				"  +  ",
				"  C  "));
	}

	@Test
	void lighterOfTwoReturnPortsWins() {
		assertEquals(EAST, search(TubeItem.RETURNING, DOWN, "5@+2"));
		assertEquals(WEST, search(TubeItem.RETURNING, DOWN, "4@+2"));
	}

	@Test
	void calledItemPassesAChest() {
		assertEquals(-1, search(TubeItem.CALLED, DOWN, "C@+C"));
		assertEquals(WEST, search(TubeItem.SEEKING, DOWN, "C@+C"));
	}

	/** Sixteen rows of tubes joined by thirty short lines, with a chest at the ends of the rows. */
	@Test
	void searchCostIsBounded() {
		measure("chests with room", 'C');
		measure("every chest full", 'F');
	}

	private static void measure(String what, char chest) {
		char[][] map = new char[46][62];
		for (char[] row : map) {
			Arrays.fill(row, ' ');
		}
		for (int row = 0; row < 16; row++) {
			int length = row < 12 ? 59 : 58;
			Arrays.fill(map[row * 3], 1, 1 + length, '+');
			map[row * 3][0] = chest;
			if (row < 4) {
				map[row * 3][1 + length] = chest;
			}
			for (int x : row == 15 ? new int[0] : row % 2 == 0 ? new int[] {10, 40} : new int[] {20, 50}) {
				map[row * 3 + 1][x] = '+';
				map[row * 3 + 2][x] = '+';
			}
		}
		Drawn world = new Drawn(Arrays.stream(map).map(String::new).toArray(String[]::new));
		List<Cell> tubes = world.tubes();
		assertEquals(1000, tubes.size());
		assertEquals(60, tubes.stream().filter(cell -> Integer.bitCount(TubeRouter.connections(world, cell)) > 2).count());
		assertEquals(20, world.room.size());

		Random random = new Random(1);
		int largest = 0;
		long all = 0;
		long nanos = 0;
		int searches = 200;
		for (int n = 0; n < searches; n++) {
			Cell from = tubes.get(random.nextInt(tubes.size()));
			int sides = TubeRouter.connections(world, from);
			TubeItem<Pile> item = new TubeItem<>(new Pile(1));
			long start = System.nanoTime();
			TubeRouter.find(world, from, sides, item, TubeItem.SEEKING, random.nextInt(6));
			nanos += System.nanoTime() - start;
			largest = Math.max(largest, TubeRouter.crossedLast);
			all += TubeRouter.crossedLast;
		}
		System.out.printf("%s: tubes crossed by a search, mean %.1f, largest %d; mean time %.3f ms%n", what, (double) all / searches, largest,
				nanos / 1e6 / searches);
		assertTrue(largest <= tubes.size(), "a tube is crossed once per search, but one crossed " + largest);
	}

	private static int search(int mode, int startDir, String... rows) {
		Drawn world = new Drawn(rows);
		return TubeRouter.find(world, world.centre, TubeRouter.connections(world, world.centre), new TubeItem<>(new Pile(1)), mode, startDir);
	}

	record Cell(int x, int y, int z) {
	}

	static final class Pile {
		int count;

		Pile(int count) {
			this.count = count;
		}
	}

	/**
	 * A map seen from above, north up; one letter a cell. '+' tube, 'R' restriction tube, 'a' tube painted with colour 1, 'C' empty
	 * chest, 'F' full chest, 'o' chest with room for one item, a digit = a machine that takes an item back in mode 2, with as many
	 * waiting. '@' is a tube too: the one the test speaks of. The oracle case redpower-tube reads the same letters.
	 */
	static class Drawn implements TubeWorld<Cell, Pile> {
		private final Map<Cell, Character> cells = new LinkedHashMap<>();
		/** How many items each chest still takes. */
		final Map<Cell, Integer> room = new HashMap<>();
		Cell centre;

		Drawn(String... rows) {
			for (int z = 0; z < rows.length; z++) {
				for (int x = 0; x < rows[z].length(); x++) {
					char letter = rows[z].charAt(x);
					Cell cell = new Cell(x, 0, z);
					if (letter != ' ') {
						cells.put(cell, letter);
					}
					if ("CFo".indexOf(letter) >= 0) {
						room.put(cell, letter == 'C' ? 27 * 64 : letter == 'o' ? 1 : 0);
					}
					centre = letter == '@' ? cell : centre;
				}
			}
		}

		/** The tubes, row by row. */
		List<Cell> tubes() {
			return cells.keySet().stream().filter(this::routes).toList();
		}

		private char letter(Cell cell) {
			return cells.getOrDefault(cell, ' ');
		}

		private boolean machine(Cell cell) {
			return Character.isDigit(letter(cell));
		}

		private int paint(Cell cell) {
			return letter(cell) == 'a' ? 1 : 0;
		}

		@Override
		public Cell beyond(Cell cell, int side) {
			return switch (side) {
				case DOWN -> new Cell(cell.x, cell.y - 1, cell.z);
				case 1 -> new Cell(cell.x, cell.y + 1, cell.z);
				case NORTH -> new Cell(cell.x, cell.y, cell.z - 1);
				case SOUTH -> new Cell(cell.x, cell.y, cell.z + 1);
				case WEST -> new Cell(cell.x - 1, cell.y, cell.z);
				default -> new Cell(cell.x + 1, cell.y, cell.z);
			};
		}

		@Override
		public int sides(Cell cell) {
			return routes(cell) || machine(cell) ? 63 : 0;
		}

		@Override
		public int tubeClass(Cell cell) {
			return paint(cell);
		}

		@Override
		public boolean routes(Cell cell) {
			return "+R@a".indexOf(letter(cell)) >= 0;
		}

		@Override
		public boolean canEnter(Cell cell, int side, int mode, TubeItem<Pile> item) {
			return routes(cell) ? TubeRouter.accepts(paint(cell), item.colour, mode) : machine(cell) && mode == TubeItem.RETURNING;
		}

		@Override
		public boolean enter(Cell cell, int side, int mode, TubeItem<Pile> item) {
			return machine(cell) && mode == TubeItem.RETURNING;
		}

		@Override
		public int weight(Cell cell, int side, int mode) {
			TubeKind kind = letter(cell) == 'R' ? TubeKind.RESTRICTION : TubeKind.PNEUMATIC;
			return machine(cell) ? letter(cell) - '0' : kind.weight();
		}

		@Override
		public boolean showsSlot(Cell cell, int side) {
			return room.containsKey(cell);
		}

		@Override
		public boolean hasRoom(Cell cell, int side, Pile stack) {
			return room.getOrDefault(cell, 0) > 0;
		}

		@Override
		public boolean fill(Cell cell, int side, Pile stack) {
			int taken = Math.min(stack.count, room.getOrDefault(cell, 0));
			stack.count -= taken;
			room.computeIfPresent(cell, (at, left) -> left - taken);
			return stack.count == 0;
		}

		@Override
		public void hand(Cell cell, TubeItem<Pile> item) {
			throw new AssertionError("a search hands nothing");
		}

		@Override
		public void throwUp(Cell cell, Pile stack) {
			throw new AssertionError("a search throws nothing");
		}
	}
}
