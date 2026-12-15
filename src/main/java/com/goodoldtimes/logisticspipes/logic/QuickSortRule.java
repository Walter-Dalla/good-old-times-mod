package com.goodoldtimes.logisticspipes.logic;

import com.goodoldtimes.logisticspipes.request.ProviderRule.Slot;
import java.util.List;
import java.util.function.Predicate;

/**
 * When a quick sort module acts and which stack it sends, always a whole one.
 * Spec: {@code docs/modpack/logistics-pipes-chassis.md}.
 */
public final class QuickSortRule {
	/** Ticks until the next action when the last one sent nothing, and before the first. */
	public static final int PERIOD = 100;
	/** Ticks until the next action after one that sent a stack. */
	public static final int AFTER_SEND = 6;
	/** The fewest slots an inventory must have to be sorted. */
	public static final int MIN_SLOTS = 27;

	private QuickSortRule() {
	}

	/** Ticks until the next action, given whether this one sent a stack. */
	public static int nextDelay(boolean sent) {
		return sent ? AFTER_SEND : PERIOD;
	}

	/**
	 * The slot whose whole stack is sent.
	 *
	 * @param slotCount                how many slots the inventory has
	 * @param slotsInOrder             every slot of the inventory, empty ones too
	 * @param hasNonDefaultDestination whether another pipe of the network wants the item other than as a
	 *                                 default route
	 * @return the index in {@code slotsInOrder}, or -1 when the inventory is too small or nothing is wanted
	 */
	public static <K> int pick(int slotCount, List<Slot<K>> slotsInOrder, Predicate<K> hasNonDefaultDestination) {
		// The search is the extractor's; only the destinations that count differ.
		return slotCount < MIN_SLOTS ? -1 : ExtractorRule.pick(slotsInOrder, hasNonDefaultDestination);
	}
}
