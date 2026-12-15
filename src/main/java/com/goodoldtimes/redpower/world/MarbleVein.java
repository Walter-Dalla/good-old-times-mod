package com.goodoldtimes.redpower.world;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

/**
 * One marble vein of RedPower 2.0pr5b2's world generation, as a rule over an abstract world: no
 * Minecraft class, so the unit tests drive it with a map. From an air block it climbs to the first
 * stone, then spreads through stone breadth-first. A block passes on a reach one shorter than its
 * own, or the full {@value #REACH} when it touches air, so the vein follows cave walls and goes only
 * a few blocks into solid rock.
 */
public final class MarbleVein {
	/** Steps the vein goes through solid stone; renewed by a block that touches air. */
	public static final int REACH = 6;
	/**
	 * The climb to the first stone gives up at a block above this that is not stone, so the first
	 * stone is at most one higher. The spreading itself has no height limit.
	 */
	public static final int MAX_CLIMB_Y = 96;

	private static final int[][] SIDES = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};

	/**
	 * The world the rule reads and writes; implemented over the level by the feature, by a map in the
	 * test. Outside the area the feature may write, a block is neither air nor stone.
	 */
	public interface World {
		boolean isAir(int x, int y, int z);

		/** Stone the vein may replace; marble already placed is not. */
		boolean isStone(int x, int y, int z);

		void setMarble(int x, int y, int z);
	}

	private record Pos(int x, int y, int z) {
	}

	private record Step(Pos pos, int reach) {
	}

	private MarbleVein() {
	}

	/**
	 * Places a vein of at most {@code budget} blocks from {@code (x, y, z)}. False, with nothing
	 * written, when that block is not air or the climb finds no stone.
	 */
	public static boolean place(World world, int x, int y, int z, int budget) {
		if (!world.isAir(x, y, z)) {
			return false;
		}
		int start = y;
		while (!world.isStone(x, start, z)) {
			if (start > MAX_CLIMB_Y) {
				return false;
			}
			start++;
		}

		Queue<Step> queue = new ArrayDeque<>();
		Set<Pos> queued = new HashSet<>();
		Pos first = new Pos(x, start, z);
		queue.add(new Step(first, REACH));
		queued.add(first);
		int left = budget;
		while (left > 0 && !queue.isEmpty()) {
			Step step = queue.remove();
			Pos pos = step.pos();
			if (!world.isStone(pos.x(), pos.y(), pos.z())) {
				continue;
			}
			world.setMarble(pos.x(), pos.y(), pos.z());
			left--;
			if (step.reach() > 0) {
				int reach = touchesAir(world, pos) ? REACH : step.reach() - 1;
				for (int[] side : SIDES) {
					Pos next = beside(pos, side);
					if (queued.add(next)) {
						queue.add(new Step(next, reach));
					}
				}
			}
		}
		return true;
	}

	private static boolean touchesAir(World world, Pos pos) {
		for (int[] side : SIDES) {
			Pos next = beside(pos, side);
			if (world.isAir(next.x(), next.y(), next.z())) {
				return true;
			}
		}
		return false;
	}

	private static Pos beside(Pos pos, int[] side) {
		return new Pos(pos.x() + side[0], pos.y() + side[1], pos.z() + side[2]);
	}
}
