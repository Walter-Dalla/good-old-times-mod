package com.goodoldtimes.logisticspipes.logic;

import com.goodoldtimes.logisticspipes.request.ProviderRule.Slot;
import java.util.List;
import java.util.function.Predicate;

/**
 * When an extractor module acts and which item it takes, always one per action.
 * Spec: {@code docs/modpack/logistics-pipes-chassis.md}.
 */
public final class ExtractorRule {
	/** Ticks between two actions of the extractor. */
	public static final int PERIOD = 100;
	/** Ticks between two actions of the extractor Mk2. */
	public static final int PERIOD_MK2 = 20;

	private ExtractorRule() {
	}

	/**
	 * The slot one item is taken from.
	 *
	 * @param slotsInOrder   every slot of the inventory seen from the module's side, empty ones too
	 * @param hasDestination whether another pipe of the network accepts the item, default routes included
	 * @return the index in {@code slotsInOrder}, or -1 when nothing has a destination
	 */
	public static <K> int pick(List<Slot<K>> slotsInOrder, Predicate<K> hasDestination) {
		for (int index = 0; index < slotsInOrder.size(); index++) {
			K item = slotsInOrder.get(index).item();
			if (item != null && hasDestination.test(item)) {
				return index;
			}
		}
		return -1;
	}
}
