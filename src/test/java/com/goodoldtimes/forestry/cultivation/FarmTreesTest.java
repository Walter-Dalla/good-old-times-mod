package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.FarmTrees.Cell;
import com.goodoldtimes.forestry.cultivation.FarmTrees.What;
import com.goodoldtimes.forestry.cultivation.GermlingRule.Mushroom;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

/** The farm's trees and mushrooms, with no game: room, ground, shape, resin holes. */
class FarmTreesTest {
	private static final String HUMUS = "good-old-times:humus";
	private static final String BOG_EARTH = "good-old-times:bog_earth";
	private static final String MYCELIUM = "minecraft:mycelium";
	private static final String STONE = "minecraft:stone";
	private static final Set<What> HOLES = Set.of(What.HOLE_NORTH, What.HOLE_SOUTH, What.HOLE_WEST, What.HOLE_EAST);

	/** The germling's surroundings: air but for the ground and what a test puts there. */
	private static final class Field implements FarmTrees.Space {
		private final Map<List<Integer>, String> blocks = new HashMap<>();
		private int top = 100;

		Field(String ground) {
			put(0, -1, 0, ground);
		}

		Field put(int dx, int dy, int dz, String block) {
			blocks.put(List.of(dx, dy, dz), block);
			return this;
		}

		@Override
		public String blockAt(int dx, int dy, int dz) {
			return dy > top ? null : blocks.getOrDefault(List.of(dx, dy, dz), "minecraft:air");
		}

		@Override
		public boolean isSolid(int dx, int dy, int dz) {
			return STONE.equals(blockAt(dx, dy, dz));
		}
	}

	/** Draws for a trunk of this height, every random corner grown, no resin hole. */
	private static IntUnaryOperator trunkOf(int height) {
		return bound -> bound == 3 ? height - 4 : bound - 1;
	}

	/** Draws for a rubber trunk of six blocks: {@code rolls} for the holes, from the bottom up, and always this side. */
	private static IntUnaryOperator holes(int side, int... rolls) {
		int[] next = {0};
		return bound -> switch (bound) {
			case 3 -> 2;
			case 100 -> next[0] < rolls.length ? rolls[next[0]++] : 99;
			case 4 -> side;
			default -> 0;
		};
	}

	private static What at(List<Cell> cells, int dx, int dy, int dz) {
		return cells.stream().filter(cell -> cell.dx() == dx && cell.dy() == dy && cell.dz() == dz)
				.map(Cell::what).findFirst().orElse(null);
	}

	private static long count(List<Cell> cells, What what) {
		return cells.stream().filter(cell -> cell.what() == what).count();
	}

	private static List<What> trunk(List<Cell> cells, int height) {
		return java.util.stream.IntStream.range(0, height).mapToObj(dy -> at(cells, 0, dy, 0)).toList();
	}

	@Test
	void trunkHeightFourToSix() {
		for (int height = 4; height <= 6; height++) {
			List<Cell> tree = FarmTrees.tree(new Field(HUMUS), trunkOf(height));
			assertEquals(height, count(tree, What.OAK_LOG));
			assertEquals(What.OAK_LOG, at(tree, 0, height - 1, 0));
			assertEquals(What.OAK_LEAVES, at(tree, 0, height, 0));
			List<Cell> rubber = FarmTrees.rubberTree(new Field(HUMUS), trunkOf(height));
			assertEquals(height, count(rubber, What.RUBBER_WOOD));
			assertEquals(What.RUBBER_LEAVES, at(rubber, 0, height, 0));
		}
	}

	/** Layers of 5 x 5, 5 x 5, 3 x 3 and 3 x 3, less the trunk in the first three. */
	@Test
	void leavesFillTheTopFourLayersWithRandomCorners() {
		List<Cell> full = FarmTrees.tree(new Field(HUMUS), trunkOf(4));
		assertEquals(24 + 24 + 8 + 5, count(full, What.OAK_LEAVES), "the top layer never has corners");
		List<Cell> bare = FarmTrees.tree(new Field(HUMUS), bound -> 0);
		assertEquals(20 + 20 + 4 + 5, count(bare, What.OAK_LEAVES));
		assertEquals(What.OAK_LEAVES, at(full, 2, 1, 2));
		assertEquals(What.OAK_LEAVES, at(full, 2, 2, 2));
		assertEquals(What.OAK_LEAVES, at(full, 1, 3, 1));
		assertEquals(null, at(full, 1, 4, 1));
		assertEquals(null, at(bare, 2, 1, 2));
	}

	@Test
	void treeChecksOneAroundTheTrunkAndTwoAroundTheTop() {
		IntUnaryOperator four = trunkOf(4);
		assertFalse(FarmTrees.tree(new Field(HUMUS).put(1, 0, 0, STONE), four).isEmpty(), "beside the germling");
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.tree(new Field(HUMUS).put(1, 1, 1, STONE), four));
		assertFalse(FarmTrees.tree(new Field(HUMUS).put(2, 2, 0, STONE), four).isEmpty());
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.tree(new Field(HUMUS).put(2, 3, 2, STONE), four));
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.tree(new Field(HUMUS).put(2, 5, 2, STONE), four));
		assertFalse(FarmTrees.tree(new Field(HUMUS).put(0, 6, 0, STONE), four).isEmpty());
		assertFalse(FarmTrees.tree(new Field(HUMUS).put(3, 3, 0, STONE), four).isEmpty());
	}

	@Test
	void leavesOutsideTheCheckedBoxSpareSolidBlocksOnly() {
		List<Cell> tree = FarmTrees.tree(new Field(HUMUS).put(2, 2, 0, STONE).put(-2, 2, 0, "minecraft:torch"), trunkOf(4));
		assertEquals(null, at(tree, 2, 2, 0));
		assertEquals(What.OAK_LEAVES, at(tree, -2, 2, 0));
	}

	@Test
	void growsThroughItsOwnLeavesOnly() {
		Field birch = new Field(HUMUS).put(1, 3, 0, "minecraft:birch_leaves").put(0, 2, 0, "minecraft:birch_leaves");
		List<Cell> tree = FarmTrees.tree(birch, trunkOf(4));
		assertEquals(What.OAK_LOG, at(tree, 0, 2, 0), "the trunk replaces leaves");
		assertEquals(null, at(tree, 1, 3, 0), "the leaves stay as they were");
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.rubberTree(birch, trunkOf(4)));
		Field rubber = new Field(HUMUS).put(1, 3, 0, "good-old-times:rubber_leaves");
		assertFalse(FarmTrees.rubberTree(rubber, trunkOf(4)).isEmpty());
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.tree(rubber, trunkOf(4)));
	}

	@Test
	void nothingGrowsPastTheTopOfTheWorld() {
		Field field = new Field(HUMUS);
		field.top = 5;
		assertFalse(FarmTrees.tree(field, trunkOf(4)).isEmpty());
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.tree(field, trunkOf(5)));
		Field low = new Field(MYCELIUM);
		low.top = 2;
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.mushroom(low, Mushroom.BROWN));
	}

	@Test
	void humusBelowBecomesSand() {
		assertEquals(What.SAND, at(FarmTrees.tree(new Field(HUMUS), trunkOf(4)), 0, -1, 0));
		assertEquals(What.SAND, at(FarmTrees.rubberTree(new Field(HUMUS), trunkOf(4)), 0, -1, 0));
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.tree(new Field(MYCELIUM), trunkOf(4)), "no tree on mycelium");
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.rubberTree(new Field("minecraft:dirt"), trunkOf(4)));
	}

	@Test
	void bogEarthBelowBecomesSandToo() {
		assertEquals(What.SAND, at(FarmTrees.tree(new Field(BOG_EARTH), trunkOf(4)), 0, -1, 0));
		assertEquals(What.SAND, at(FarmTrees.rubberTree(new Field(BOG_EARTH), trunkOf(4)), 0, -1, 0));
	}

	/** A hole opens on rolls of 0 to 25, then 0 to 15, then 0 to 5, each out of 100. */
	@Test
	void rubberResinChancesAreTwentySixSixteenSix() {
		assertEquals(26, rollsThatOpenAHoleAfter());
		assertEquals(16, rollsThatOpenAHoleAfter(0));
		assertEquals(6, rollsThatOpenAHoleAfter(0, 0));
	}

	/** How many of the 100 rolls open a hole on the trunk block that comes after those rolls. */
	private static int rollsThatOpenAHoleAfter(int... before) {
		int open = 0;
		for (int roll = 0; roll < 100; roll++) {
			int[] rolls = java.util.Arrays.copyOf(before, before.length + 1);
			rolls[before.length] = roll;
			List<Cell> tree = FarmTrees.rubberTree(new Field(HUMUS), holes(0, rolls));
			open += HOLES.contains(at(tree, 0, before.length, 0)) ? 1 : 0;
		}
		return open;
	}

	@Test
	void noFourthHole() {
		List<Cell> tree = FarmTrees.rubberTree(new Field(HUMUS), holes(0, 0, 0, 0, 0, 0, 0));
		assertEquals(List.of(What.HOLE_NORTH, What.HOLE_NORTH, What.HOLE_NORTH,
				What.RUBBER_WOOD, What.RUBBER_WOOD, What.RUBBER_WOOD), trunk(tree, 6));
	}

	@Test
	void rubberTrunkOutsideHolesHasNoResin() {
		List<Cell> tree = FarmTrees.rubberTree(new Field(HUMUS), holes(3, 99, 25, 16, 15, 6, 5));
		assertEquals(List.of(What.RUBBER_WOOD, What.HOLE_EAST, What.RUBBER_WOOD,
				What.HOLE_EAST, What.RUBBER_WOOD, What.HOLE_EAST), trunk(tree, 6));
	}

	@Test
	void aHoleOpensOnAnyOfTheFourSides() {
		What[] sides = {What.HOLE_NORTH, What.HOLE_SOUTH, What.HOLE_WEST, What.HOLE_EAST};
		for (int side = 0; side < 4; side++) {
			assertEquals(sides[side], at(FarmTrees.rubberTree(new Field(HUMUS), holes(side, 0)), 0, 0, 0));
		}
	}

	@Test
	void mushroomNeedsSevenBySeven() {
		for (int dy = 1; dy <= 3; dy++) {
			assertEquals(FarmTrees.NO_ROOM, FarmTrees.mushroom(new Field(MYCELIUM).put(3, dy, -3, STONE), Mushroom.BROWN));
			assertFalse(FarmTrees.mushroom(new Field(MYCELIUM).put(4, dy, 0, STONE), Mushroom.BROWN).isEmpty());
		}
		assertFalse(FarmTrees.mushroom(new Field(MYCELIUM).put(3, 0, -3, STONE), Mushroom.BROWN).isEmpty(), "its own layer");
		assertFalse(FarmTrees.mushroom(new Field(MYCELIUM).put(1, 0, 0, STONE), Mushroom.BROWN).isEmpty(), "right beside it");
		assertFalse(FarmTrees.mushroom(new Field(MYCELIUM).put(0, 4, 0, STONE), Mushroom.BROWN).isEmpty(), "a fifth layer");
	}

	@Test
	void myceliumBelowBecomesDirt() {
		assertEquals(What.DIRT, at(FarmTrees.mushroom(new Field(MYCELIUM), Mushroom.BROWN), 0, -1, 0));
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.mushroom(new Field(HUMUS), Mushroom.BROWN));
		assertEquals(FarmTrees.NO_ROOM, FarmTrees.mushroom(new Field(BOG_EARTH), Mushroom.RED));
	}

	@Test
	void mushroomIsTwoOfStemUnderASmallCap() {
		List<Cell> brown = FarmTrees.mushroom(new Field(MYCELIUM), Mushroom.BROWN);
		assertEquals(1 + 2 + 9, brown.size());
		assertEquals(9, count(brown, What.BROWN_CAP));
		assertEquals(List.of(What.MUSHROOM_STEM, What.MUSHROOM_STEM, What.BROWN_CAP), trunk(brown, 3));
		List<Cell> red = FarmTrees.mushroom(new Field(MYCELIUM), Mushroom.RED);
		assertEquals(1 + 2 + 9 + 8, red.size());
		assertEquals(9 + 8, count(red, What.RED_CAP));
		assertEquals(List.of(What.MUSHROOM_STEM, What.MUSHROOM_STEM, What.RED_CAP), trunk(red, 3));
		assertEquals(What.RED_CAP, at(red, 1, 1, 0), "the red one has a ring one layer lower");
	}

	@Test
	void mushroomLeavesTheLeavesInItsShape() {
		Field field = new Field(MYCELIUM).put(1, 2, 0, "minecraft:oak_leaves").put(0, 1, 0, "minecraft:oak_leaves");
		List<Cell> cells = FarmTrees.mushroom(field, Mushroom.BROWN);
		assertEquals(null, at(cells, 1, 2, 0));
		assertEquals(null, at(cells, 0, 1, 0));
		assertEquals(What.MUSHROOM_STEM, at(cells, 0, 0, 0));
	}

	@Test
	void eachCellIsWrittenOnce() {
		List<Cell> tree = FarmTrees.tree(new Field(HUMUS), trunkOf(6));
		assertEquals(tree.size(), tree.stream().map(cell -> List.of(cell.dx(), cell.dy(), cell.dz())).distinct().count());
		assertNotEquals(0, tree.size());
		assertTrue(tree.stream().allMatch(cell -> cell.dy() <= 6));
	}
}
