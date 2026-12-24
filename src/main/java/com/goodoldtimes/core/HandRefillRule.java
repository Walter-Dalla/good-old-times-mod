package com.goodoldtimes.core;

import java.util.Arrays;

/**
 * Which stacks of the selected hotbar column go down one row when the stack in the hand ends, as in
 * RedPower 2: the nearest row first, stopping at the first that does not hold the same item.
 */
public final class HandRefillRule {
	/** Distance, in inventory slots, from the hotbar to each row above it in the same column, nearest first. */
	private static final int[] ROWS = {27, 18, 9};

	private HandRefillRule() {
	}

	/** Whether an action spent the stack in the hand: the hand is empty and the stack did not go to an equipment slot. */
	static boolean spent(boolean handEmptyAfter, boolean movedToEquipment) {
		return handEmptyAfter && !movedToEquipment;
	}

	/** The distance from the hotbar to each row above it, nearest first. */
	static int[] rows() {
		return ROWS.clone();
	}

	/**
	 * The rows that move, as distances from the hotbar and in the order they move: the first goes to
	 * the hand, each next one to the row before it. {@code sameInRowAbove} says, nearest row first,
	 * whether each of the three rows holds the item that ended.
	 */
	static int[] moves(boolean[] sameInRowAbove) {
		int count = 0;
		while (count < ROWS.length && sameInRowAbove[count]) {
			count++;
		}
		return Arrays.copyOf(ROWS, count);
	}
}
