package com.goodoldtimes.logisticspipes.request;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * What a provider offers from the inventories beside it, and where it takes each item from.
 * Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 */
public final class ProviderRule {
	/** Ticks between two sendings of a provider. */
	public static final int SEND_PERIOD = 6;

	/**
	 * One slot of an inventory.
	 *
	 * @param item  what it holds; null when empty
	 * @param count how many; 0 when empty
	 */
	public record Slot<K>(@Nullable K item, int count) {
		/** An empty slot. An inventory's list keeps them: the modes go by slot position. */
		public static <K> Slot<K> empty() {
			return new Slot<>(null, 0);
		}
	}

	private ProviderRule() {
	}

	/**
	 * What the provider can still promise, per item, in the order the items are found.
	 *
	 * @param inventories every slot, empty ones too, of each inventory beside the provider
	 * @param filter      the marked items; empty lets everything through
	 * @param exclude     true offers all but the marked items, false only them
	 * @param reserved    what accepted orders still have to send, over all the inventories
	 * @return only items with at least 1 to offer
	 */
	public static <K> Map<K, Integer> available(List<List<Slot<K>>> inventories, ExtractionMode mode, Set<K> filter,
			boolean exclude, Map<K, Integer> reserved) {
		Map<K, Integer> offered = new LinkedHashMap<>();
		for (List<Slot<K>> slots : inventories) {
			for (int index = 0; index < slots.size(); index++) {
				K item = slots.get(index).item();
				int count = visible(slots, index, mode);
				if (item != null && count > 0 && (filter.isEmpty() || filter.contains(item) != exclude)) {
					offered.merge(item, count, Integer::sum);
				}
			}
		}
		offered.replaceAll((item, count) -> count - reserved.getOrDefault(item, 0));
		offered.values().removeIf(count -> count < 1);
		return offered;
	}

	/**
	 * The slot the next item is taken from.
	 *
	 * @param slots every slot of one inventory, empty ones too
	 * @return the index in {@code slots}, or -1 when the mode leaves nothing of that item to take
	 */
	public static <K> int takeFrom(List<Slot<K>> slots, ExtractionMode mode, K item) {
		for (int index = 0; index < slots.size(); index++) {
			if (item.equals(slots.get(index).item()) && visible(slots, index, mode) > 0) {
				return index;
			}
		}
		return -1;
	}

	/** How many items of a slot the mode lets go. */
	private static <K> int visible(List<Slot<K>> slots, int index, ExtractionMode mode) {
		if (mode.hides(index, slots.size())) {
			return 0;
		}
		int count = slots.get(index).count();
		return mode == ExtractionMode.LEAVE_ONE ? count - 1 : count;
	}
}
