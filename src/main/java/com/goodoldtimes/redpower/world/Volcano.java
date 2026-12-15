package com.goodoldtimes.redpower.world;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

/**
 * One volcano of RedPower 2.0pr5b2's world generation, as a rule over an abstract world and dice: no
 * Minecraft class, so the unit tests drive it with a map and scripted rolls. From a still lava block
 * a chimney of lava cased in basalt rises to the surface; then the crater rises block by block, and
 * from each height a layer of basalt flows down over the terrain until the budget ends. The rolls
 * follow the original in order.
 */
public final class Volcano {
	/** The crater's strength is this plus a draw of {@value #HEAD_DRAW} values. */
	public static final int MIN_HEAD = 3;
	public static final int HEAD_DRAW = 4;
	/** The strength a block that fell a step is raised to is a draw of this many values. */
	public static final int SPREAD_DRAW = 3;
	/** One draw per block decides, a bit per side, which neighbours lose 1 of strength. */
	public static final int LOSS_DRAW = 16;

	/** West, east, north, south: the side of each bit of the loss draw. */
	private static final int[][] SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

	/** The world the rule reads and writes; implemented over the level by the feature, by a map in the test. */
	public interface World {
		/** A lava source. */
		boolean isStillLava(int x, int y, int z);

		/**
		 * Where the search for the ground of a column starts going down: the height just above its
		 * highest block that is not air. The rule itself skips the replaceable blocks below it.
		 */
		int surface(int x, int z);

		/** Air, water, logs, leaves, vines, snow layer, ice, any plant. */
		boolean isReplaceable(int x, int y, int z);

		/** Logs, leaves, vines. */
		boolean isTreePart(int x, int y, int z);

		boolean isSnowLayer(int x, int y, int z);

		/** Whether the cone may reach this column; the rule reads and writes no slope column outside. */
		boolean inReach(int x, int z);

		/** Lowest height of the world: the search for the ground stops there. */
		int bottom();

		/** Highest Y the crater may reach; one last lava block closes it just above. */
		int top();

		/** Puts a lava source there. */
		void setLava(int x, int y, int z);

		void setBasalt(int x, int y, int z);

		/** Puts air there. */
		void clear(int x, int y, int z);

		/** Makes the lava there flow. */
		void tickLava(int x, int y, int z);
	}

	/** The rolls. */
	public interface Dice {
		int nextInt(int bound);
	}

	private record Column(int x, int z) {
	}

	/** A column to cover, reached from a block at height {@code y}. */
	private record Step(Column column, int y) {
	}

	private final World world;
	private final Dice dice;
	private final Queue<Step> queue = new ArrayDeque<>();
	/** Highest strength each column was queued with in the current layer. */
	private final Map<Column, Integer> strengths = new HashMap<>();

	private Volcano(World world, Dice dice) {
		this.world = world;
		this.dice = dice;
	}

	/**
	 * Places a volcano whose cone has at most {@code budget} blocks (the chimney is free) over the
	 * lava at {@code (x, y, z)}. False, with nothing written, when that block is not still lava.
	 */
	public static boolean place(World world, Dice dice, int x, int y, int z, int budget) {
		if (!world.isStillLava(x, y, z)) {
			return false;
		}
		new Volcano(world, dice).erupt(x, y, z, budget);
		return true;
	}

	private void erupt(int x, int y, int z, int budget) {
		int ground = ground(x, z);
		int crater = y;
		for (; crater < ground; crater++) {
			world.setLava(x, crater, z);
			for (int[] side : SIDES) {
				world.setBasalt(x + side[0], crater, z + side[1]);
			}
		}

		int head = MIN_HEAD + dice.nextInt(HEAD_DRAW);
		int spread = dice.nextInt(SPREAD_DRAW);
		int left = budget;
		while (left > 0) {
			if (queue.isEmpty()) {
				world.setLava(x, crater, z);
				strengths.clear();
				queueSides(x, crater, z, head);
				crater++;
				if (crater > world.top()) {
					break;
				}
			} else if (cover(queue.remove(), spread)) {
				left--;
			}
		}

		world.setLava(x, crater, z);
		for (int n = crater; n > ground && world.isStillLava(x, n, z); n--) {
			world.tickLava(x, n, z);
		}
	}

	/** Covers the ground of a queued column with basalt, unless it is out of reach or higher than the step. */
	private boolean cover(Step step, int spread) {
		int x = step.column().x();
		int z = step.column().z();
		if (!world.inReach(x, z)) {
			return false;
		}
		int y = ground(x, z);
		if (y > step.y() || !world.isReplaceable(x, y, z)) {
			return false;
		}
		eatTree(x, y, z);
		world.setBasalt(x, y, z);
		int strength = strengths.get(step.column());
		queueSides(x, y, z, step.y() > y ? Math.max(strength, spread) : strength);
		return true;
	}

	/** Height just above the highest block of the column that is not replaceable. */
	private int ground(int x, int z) {
		int y = world.surface(x, z);
		while (y > world.bottom() && world.isReplaceable(x, y - 1, z)) {
			y--;
		}
		return y;
	}

	private void queueSides(int x, int y, int z, int strength) {
		int loss = dice.nextInt(LOSS_DRAW);
		for (int i = 0; i < SIDES.length; i++) {
			Column column = new Column(x + SIDES[i][0], z + SIDES[i][1]);
			int passed = (loss & 1 << i) != 0 ? strength - 1 : strength;
			if (passed > strengths.getOrDefault(column, 0)) {
				strengths.put(column, passed);
				queue.add(new Step(column, y));
			}
		}
	}

	/** Clears the tree from here upward, or only the snow layer here. */
	private void eatTree(int x, int y, int z) {
		if (world.isSnowLayer(x, y, z)) {
			world.clear(x, y, z);
			return;
		}
		for (int n = y; world.isTreePart(x, n, z); n++) {
			world.clear(x, n, z);
		}
	}
}
