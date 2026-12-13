package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * The filter of the diamond pipe, free of any game class: six rows of nine slots, one row per
 * face in face order (down, up, north, south, west, east). The slots are ghosts: each holds a
 * copy of what the player showed, nothing is taken from the player and nothing drops.
 *
 * @param <T> what a slot holds; the caller says when it is the same item as a travelling stack
 */
public final class DiamondFilter<T> {
	/** Slots in the row of one face. */
	public static final int ROW = 9;
	/** All the slots, six rows. */
	public static final int SIZE = ROW * MjSide.values().length;

	private final Object[] slots = new Object[SIZE];

	/** The slot {@code column} (0 to 8) of the row of {@code face}; null when empty. */
	public T get(MjSide face, int column) {
		return get(index(face, column));
	}

	/** Slot by its index, 0 to 53, row after row. */
	@SuppressWarnings("unchecked")
	public T get(int index) {
		return (T) slots[index];
	}

	/** Puts a ghost copy in a slot, or empties it with null. */
	public void set(MjSide face, int column, T ghost) {
		set(index(face, column), ghost);
	}

	public void set(int index, T ghost) {
		slots[index] = ghost;
	}

	public static int index(MjSide face, int column) {
		return face.ordinal() * ROW + column;
	}

	/**
	 * Narrows the open exits for {@code stack}. A face whose row holds the item enters once per
	 * slot that holds it, so a row holding it twice has twice the chance in the pipe's random
	 * choice. When no row of the open exits holds the item, the exits whose row is empty are
	 * the choice. A row with other items only is closed to it.
	 *
	 * @param sameItem whether a slot and the stack are the same item
	 */
	public List<MjSide> narrow(List<MjSide> exits, T stack, BiPredicate<T, T> sameItem) {
		List<MjSide> matching = new ArrayList<>();
		List<MjSide> empty = new ArrayList<>();
		for (MjSide face : exits) {
			boolean anyFilter = false;
			for (int column = 0; column < ROW; column++) {
				T ghost = get(face, column);
				if (ghost == null) {
					continue;
				}
				anyFilter = true;
				if (sameItem.test(ghost, stack)) {
					matching.add(face);
				}
			}
			if (!anyFilter) {
				empty.add(face);
			}
		}
		return matching.isEmpty() ? empty : matching;
	}
}
