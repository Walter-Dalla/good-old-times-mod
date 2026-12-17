package com.goodoldtimes.forestry.cultivation;

import com.goodoldtimes.forestry.cultivation.GermlingRule.Mushroom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/**
 * What grows from a farm germling, with no game class: a tree, a rubber tree or a small mushroom.
 * Each generator answers the cells to write, or {@link #NO_ROOM} when nothing can grow. Offsets
 * are from the germling's own cell, which counts as empty and is never read.
 */
public final class FarmTrees {
	/** The answer when the plant does not fit or the ground is wrong: no cell to write. */
	public static final List<Cell> NO_ROOM = List.of();

	/** Least blocks of a tree's trunk. */
	public static final int MIN_TRUNK = 4;
	/** The trunk draws 0 to this, less one, blocks more. */
	public static final int TRUNK_DRAW = 3;
	/** The first resin hole: a draw of 0 to 99 at or below this. */
	public static final int FIRST_HOLE_CHANCE = 25;
	/** The hole chance falls by this much with each hole. */
	public static final int HOLE_CHANCE_STEP = 10;
	/** Blocks of a mushroom's stem. */
	public static final int MUSHROOM_STEM = 2;

	private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air");
	/** The four woods that the leaves block of 1.2.5 held. */
	private static final Set<String> LEAVES = Set.of("minecraft:oak_leaves", "minecraft:spruce_leaves",
			"minecraft:birch_leaves", "minecraft:jungle_leaves");
	private static final Set<String> RUBBER_LEAVES = Set.of("good-old-times:rubber_leaves");
	private static final Set<String> TREE_GROUND = Set.of("good-old-times:humus", "good-old-times:bog_earth");
	private static final String MYCELIUM = "minecraft:mycelium";

	private static final What[] HOLES = {What.HOLE_NORTH, What.HOLE_SOUTH, What.HOLE_WEST, What.HOLE_EAST};

	/** What is written in a cell. */
	public enum What {
		/** The spent ground of a tree. */
		SAND,
		/** The spent ground of a mushroom. */
		DIRT,
		OAK_LOG,
		OAK_LEAVES,
		/** Rubber wood without resin and without a hole. */
		RUBBER_WOOD,
		/** Rubber wood with a wet hole on its north side. */
		HOLE_NORTH,
		/** Rubber wood with a wet hole on its south side. */
		HOLE_SOUTH,
		/** Rubber wood with a wet hole on its west side. */
		HOLE_WEST,
		/** Rubber wood with a wet hole on its east side. */
		HOLE_EAST,
		RUBBER_LEAVES,
		MUSHROOM_STEM,
		/** Brown cap: skin on top and on the sides that face away from the stem. */
		BROWN_CAP,
		/** Red cap: skin on top and on the sides that face away from the stem. */
		RED_CAP
	}

	/** One block to write, at an offset from the germling. */
	public record Cell(int dx, int dy, int dz, What what) {
	}

	/** The blocks around the germling. */
	public interface Space {
		/** The id of the block at the offset, or null above or below the world. */
		String blockAt(int dx, int dy, int dz);

		/** Whether the block at the offset is a full opaque cube, which a plant never replaces. */
		boolean isSolid(int dx, int dy, int dz);
	}

	private record At(int dx, int dy, int dz) {
	}

	private FarmTrees() {
	}

	/** The tree of the sapling germling. */
	public static List<Cell> tree(Space space, IntUnaryOperator chance) {
		return tree(space, chance, LEAVES, What.OAK_LEAVES, () -> What.OAK_LOG);
	}

	/** The tree of the rubber germling: the same shape, with at most three resin holes in the trunk. */
	public static List<Cell> rubberTree(Space space, IntUnaryOperator chance) {
		return tree(space, chance, RUBBER_LEAVES, What.RUBBER_LEAVES, new RubberTrunk(chance));
	}

	/** Chooses the blocks of one trunk, from the bottom up. */
	private interface Trunk {
		What next();
	}

	private static final class RubberTrunk implements Trunk {
		private final IntUnaryOperator chance;
		private int holeChance = FIRST_HOLE_CHANCE;

		RubberTrunk(IntUnaryOperator chance) {
			this.chance = chance;
		}

		@Override
		public What next() {
			if (chance.applyAsInt(100) > holeChance) {
				return What.RUBBER_WOOD;
			}
			holeChance -= HOLE_CHANCE_STEP;
			return HOLES[chance.applyAsInt(HOLES.length)];
		}
	}

	private static List<Cell> tree(Space space, IntUnaryOperator chance, Set<String> ownLeaves, What leaves, Trunk trunk) {
		int height = MIN_TRUNK + chance.applyAsInt(TRUNK_DRAW);
		for (int dy = 0; dy <= height + 1; dy++) {
			int radius = dy == 0 ? 0 : dy >= height - 1 ? 2 : 1;
			if (!isFree(space, dy, radius, ownLeaves)) {
				return NO_ROOM;
			}
		}
		if (!isGround(space, TREE_GROUND::contains)) {
			return NO_ROOM;
		}
		Map<At, What> cells = new LinkedHashMap<>();
		cells.put(new At(0, -1, 0), What.SAND);
		for (int dy = height - 3; dy <= height; dy++) {
			int radius = dy >= height - 1 ? 1 : 2;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
					// The top layer never has corners.
					boolean grows = !corner || chance.applyAsInt(2) != 0 && dy != height;
					if (grows && isReplaced(space, dx, dy, dz)) {
						cells.put(new At(dx, dy, dz), leaves);
					}
				}
			}
		}
		for (int dy = 0; dy < height; dy++) {
			cells.put(new At(0, dy, 0), trunk.next());
		}
		return list(cells);
	}

	/** The mushroom of the mushroom germling. Leaves already in its shape stay in place of its blocks. */
	public static List<Cell> mushroom(Space space, Mushroom colour) {
		for (int dy = 0; dy <= MUSHROOM_STEM + 1; dy++) {
			if (!isFree(space, dy, dy == 0 ? 0 : 3, LEAVES)) {
				return NO_ROOM;
			}
		}
		if (!isGround(space, MYCELIUM::equals)) {
			return NO_ROOM;
		}
		Map<At, What> cells = new LinkedHashMap<>();
		cells.put(new At(0, -1, 0), What.DIRT);
		What cap = colour == Mushroom.RED ? What.RED_CAP : What.BROWN_CAP;
		int lowest = colour == Mushroom.RED ? MUSHROOM_STEM - 1 : MUSHROOM_STEM;
		for (int dy = lowest; dy <= MUSHROOM_STEM; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					boolean aroundTheStem = dy < MUSHROOM_STEM && dx == 0 && dz == 0;
					if (!aroundTheStem && isReplaced(space, dx, dy, dz)) {
						cells.put(new At(dx, dy, dz), cap);
					}
				}
			}
		}
		for (int dy = 0; dy < MUSHROOM_STEM; dy++) {
			if (isReplaced(space, 0, dy, 0)) {
				cells.put(new At(0, dy, 0), What.MUSHROOM_STEM);
			}
		}
		return list(cells);
	}

	/** Whether the square of one layer holds only air and these leaves, all inside the world. */
	private static boolean isFree(Space space, int dy, int radius, Set<String> leaves) {
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (isGermling(dx, dy, dz)) {
					continue;
				}
				String block = space.blockAt(dx, dy, dz);
				if (block == null || !AIR.contains(block) && !leaves.contains(block)) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean isGround(Space space, Predicate<String> ground) {
		String below = space.blockAt(0, -1, 0);
		return below != null && ground.test(below);
	}

	/** The plant takes the place of anything but full opaque cubes; the leaves of 1.2.5 counted as such. */
	private static boolean isReplaced(Space space, int dx, int dy, int dz) {
		return isGermling(dx, dy, dz) || !LEAVES.contains(space.blockAt(dx, dy, dz)) && !space.isSolid(dx, dy, dz);
	}

	private static boolean isGermling(int dx, int dy, int dz) {
		return dx == 0 && dy == 0 && dz == 0;
	}

	private static List<Cell> list(Map<At, What> cells) {
		List<Cell> list = new ArrayList<>(cells.size());
		cells.forEach((at, what) -> list.add(new Cell(at.dx, at.dy, at.dz, what)));
		return List.copyOf(list);
	}
}
