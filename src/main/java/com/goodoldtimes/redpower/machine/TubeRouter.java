package com.goodoldtimes.redpower.machine;

import java.util.Comparator;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;

/** Which tubes join, and where an item goes. No Minecraft class. */
public final class TubeRouter {
	/** The class of an unpainted tube and of every machine; a tube painted with colour n, 1-16, has class n. */
	public static final int PLAIN = 0;
	/** The class of an accelerator. */
	public static final int ACCELERATOR = 17;
	/** The class of an unpainted magtube; one painted with colour n has 18 + n. */
	public static final int MAGTUBE = 18;
	private static final int LAST = MAGTUBE + 16;
	/** What a search pays for each tube it goes through. */
	private static final int STEP = 2;

	/** How many tubes the last search went through, for the test of its cost. */
	static int crossedLast;

	private TubeRouter() {
	}

	/** Whether ports of these two classes join, in either order. */
	public static boolean compatible(int a, int b) {
		int low = Math.min(a, b);
		int high = Math.max(a, b);
		if (low == high || high == ACCELERATOR) {
			return true;
		}
		return high < ACCELERATOR ? low == PLAIN : low >= ACCELERATOR && low <= MAGTUBE && high <= LAST;
	}

	/** Whether a tube of this paint, 0 for none, takes from a machine an item of this colour in this mode, or lets a search through. */
	public static boolean accepts(int paint, int colour, int mode) {
		return mode == TubeItem.PUSHED && (colour == 0 || paint == 0 || colour == paint);
	}

	/** The joined sides of the port at a cell, as a mask; 0 where there is none. */
	public static <P, S> int connections(TubeWorld<P, S> world, P cell) {
		TubeWorld.Look<S> here = world.look(cell);
		int open = here.sides();
		if (open == 0) {
			return 0;
		}
		int own = here.tubeClass();
		int joined = 0;
		for (int side = 0; side < 6; side++) {
			if ((open >> side & 1) != 0 && joins(own, world.look(world.beyond(cell, side)), side ^ 1)) {
				joined |= 1 << side;
			}
		}
		return joined;
	}

	/** Either will do, so the port, which is cheap to ask, is asked first. */
	private static boolean joins(int own, TubeWorld.Look<?> beside, int facing) {
		int open = beside.sides();
		if ((open >> facing & 1) != 0 && compatible(own, beside.tubeClass())) {
			return true;
		}
		return compatible(own, PLAIN) && beside.showsSlot(facing);
	}

	/**
	 * The side by which an item reaches the destination of least weight, or -1 when there is none. Changes nothing.
	 *
	 * @param cell where the search starts; it need not be a tube
	 * @param sides the sides it may leave by, as a mask
	 * @param mode what the search looks for, which may not be the item's mode
	 * @param startDir the side it leaves by for free; it need not be one of the sides
	 */
	public static <P, S> int find(TubeWorld<P, S> world, P cell, int sides, TubeItem<S> item, int mode, int startDir) {
		return new Search<>(world, item, mode).from(cell, sides, startDir);
	}

	/**
	 * What the centre of a tube decides: the item gets its way out as its side, and maybe another mode.
	 *
	 * @param joined the joined sides of the tube
	 * @param lastDir the counter of the tube
	 * @return the counter from now on
	 */
	static <P, S> int turn(TubeWorld<P, S> world, P cell, int joined, TubeItem<S> item, int lastDir) {
		int exits = joined & ~(1 << item.side);
		if (exits == 0) {
			return lastDir;
		}
		if (Integer.bitCount(exits) == 1) {
			item.side = Integer.numberOfTrailingZeros(exits);
			return lastDir;
		}
		if (item.mode != TubeItem.CALLED) {
			item.mode = TubeItem.SEEKING;
		}
		int ahead = find(world, cell, exits, item, item.mode, lastDir);
		if (ahead >= 0) {
			item.side = ahead;
			return next(exits, lastDir);
		}
		int back = find(world, cell, joined, item, TubeItem.RETURNING, 0);
		if (back >= 0) {
			item.side = back;
			item.mode = TubeItem.RETURNING;
			return lastDir;
		}
		if (item.mode == TubeItem.CALLED) {
			int stop = find(world, cell, joined, item, TubeItem.SEEKING, 0);
			item.mode = TubeItem.SEEKING;
			if (stop >= 0) {
				item.side = stop;
				return lastDir;
			}
		}
		// Not always a joined side: the flow sees to that when the item gets there.
		item.side = lastDir;
		return next(exits, lastDir);
	}

	/** The exit above the counter, or the lowest one; a branch that leads nowhere has its turn too. */
	private static int next(int exits, int lastDir) {
		int above = exits & ~((2 << lastDir) - 1);
		return Integer.numberOfTrailingZeros(above != 0 ? above : exits);
	}

	/**
	 * A cell to look at.
	 *
	 * @param start the side by which the search left its own cell to get here
	 * @param entry the face of this cell it came in by
	 */
	private record Step<P>(P cell, int start, int entry, int weight, boolean destination) {
	}

	private static final class Search<P, S> {
		private final TubeWorld<P, S> world;
		private final TubeItem<S> item;
		private final int mode;
		private final Set<P> crossed = new HashSet<>();
		/** Between equal weights this queue's own order decides, and who wins a tie is part of the rule: no other queue will do. */
		private final Queue<Step<P>> queue = new PriorityQueue<>(Comparator.comparingInt(Step::weight));

		private Search(TubeWorld<P, S> world, TubeItem<S> item, int mode) {
			this.world = world;
			this.item = item;
			this.mode = mode;
		}

		private int from(P cell, int sides, int startDir) {
			for (int side = 0; side < 6; side++) {
				if ((sides >> side & 1) != 0) {
					P beyond = world.beyond(cell, side);
					reach(beyond, world.look(beyond), side, side ^ 1, side == startDir ? 0 : 1);
				}
			}
			crossedLast = 0;
			while (!queue.isEmpty()) {
				Step<P> step = queue.poll();
				if (step.destination) {
					return step.start;
				}
				crossedLast++;
				cross(step);
			}
			return -1;
		}

		/** Its {@link #connections}, each reached as soon as it is found, so that the cell beyond is looked at once. */
		private void cross(Step<P> step) {
			TubeWorld.Look<S> here = world.look(step.cell);
			int open = here.sides();
			int own = here.tubeClass();
			for (int side = 0; side < 6; side++) {
				if (side != step.entry && (open >> side & 1) != 0) {
					P beyond = world.beyond(step.cell, side);
					TubeWorld.Look<S> there = world.look(beyond);
					if (joins(own, there, side ^ 1)) {
						reach(beyond, there, step.start, side ^ 1, step.weight + STEP);
					}
				}
			}
		}

		private void reach(P cell, TubeWorld.Look<S> there, int start, int entry, int weight) {
			if (mode != TubeItem.CALLED && there.hasRoom(entry, item.stack)) {
				queue.add(new Step<>(cell, start, entry, weight, true));
			} else if (there.canEnter(entry, mode, item)) {
				queue.add(new Step<>(cell, start, entry, weight + there.weight(entry, mode), true));
			} else if (there.canEnter(entry, TubeItem.PUSHED, item) && there.routes() && crossed.add(cell)) {
				queue.add(new Step<>(cell, start, entry, weight + there.weight(entry, mode), false));
			}
		}
	}
}
