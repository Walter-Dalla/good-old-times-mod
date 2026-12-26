package com.goodoldtimes.redpower.machine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * The items on their way through one tube, and the counter that shares them out. That is all a tube saves of its flow.
 * No Minecraft class.
 */
public final class TubeFlow<P, S> {
	private final List<TubeItem<S>> items = new ArrayList<>();
	private int lastDir;

	/** The travelling items in the order in which they are moved; not to be changed through this list. */
	public List<TubeItem<S>> items() {
		return Collections.unmodifiableList(items);
	}

	/** The side, 0-5, that the next item with a choice leaves by for free. */
	public int lastDir() {
		return lastDir;
	}

	/** Puts back what was saved, in place of what is here. */
	public void restore(Collection<TubeItem<S>> saved, int lastDir) {
		items.clear();
		items.addAll(saved);
		this.lastDir = lastDir;
	}

	/** Takes an item in, with no test, at the face of this tube that its side names. */
	public void add(TubeItem<S> item) {
		item.progress = 0;
		item.scheduled = false;
		items.add(item);
	}

	/** The tube is gone: empties it. The stacks of these items are to be dropped, but for the empty ones. */
	public List<TubeItem<S>> removed() {
		List<TubeItem<S>> left = List.copyOf(items);
		items.clear();
		return left;
	}

	/**
	 * One tick. Every item moves, and those at the centre choose their way, before any is delivered: they see the
	 * inventories as they were.
	 *
	 * @return whether an item reached the centre or an end, so that who watches has to be told
	 */
	public boolean tick(TubeWorld<P, S> world, P cell) {
		if (items.isEmpty()) {
			return false;
		}
		int joined = TubeRouter.connections(world, cell);
		boolean changed = false;
		List<TubeItem<S>> arrived = new ArrayList<>();
		for (Iterator<TubeItem<S>> all = items.iterator(); all.hasNext();) {
			TubeItem<S> item = all.next();
			if (!item.advance()) {
				continue;
			}
			changed = true;
			if (item.scheduled) {
				all.remove();
				arrived.add(item);
			} else {
				item.scheduled = true;
				item.progress = 0;
				lastDir = TubeRouter.turn(world, cell, joined, item, lastDir);
			}
		}
		for (TubeItem<S> item : arrived) {
			deliver(world, cell, joined, item);
		}
		return changed;
	}

	private void deliver(TubeWorld<P, S> world, P cell, int joined, TubeItem<S> item) {
		if (joined == 0) {
			world.throwUp(cell, item.stack);
			return;
		}
		if ((joined >> item.side & 1) == 0) {
			// Back at the centre on the next tick, as if it had come in by the lowest joined side.
			item.side = Integer.numberOfTrailingZeros(joined);
			item.progress = TubeItem.HALF;
			item.scheduled = false;
			items.add(item);
			return;
		}
		P beyond = world.beyond(cell, item.side);
		int facing = item.side ^ 1;
		if (world.routes(beyond)) {
			item.side = facing;
			world.hand(beyond, item);
		} else if (!world.enter(beyond, facing, item.mode, item) && !world.fill(beyond, facing, item.stack)) {
			// Refused: its side stays, and at the centre counts as the one it came in by.
			item.mode = TubeItem.RETURNING;
			add(item);
		}
	}
}
