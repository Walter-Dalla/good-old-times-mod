package com.goodoldtimes.logisticspipes.logic;

import com.goodoldtimes.logisticspipes.routing.SinkPriority;
import com.goodoldtimes.logisticspipes.routing.SinkReply;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * What each module that only accepts items answers about one. Null is a refusal. None of them limits
 * the amount: in a chassis the limit is the room, set by {@link ChassisRule#sink}.
 * Spec: {@code docs/modpack/logistics-pipes-chassis.md}.
 */
public final class SinkRules {
	private static final int NO_LIMIT = 0;

	private SinkRules() {
	}

	/** The item sink, also the rule of the basic logistics pipe: its list, and the rest as a default route. */
	public static <K> @Nullable SinkReply itemSink(Set<K> filter, boolean defaultRoute, K item) {
		if (filter.contains(item)) {
			return new SinkReply(SinkPriority.ITEM_SINK, false, NO_LIMIT);
		}
		return defaultRoute ? new SinkReply(SinkPriority.DEFAULT_ROUTE, true, NO_LIMIT) : null;
	}

	/** The terminus: only its list. */
	public static <K> @Nullable SinkReply terminus(Set<K> filter, K item) {
		return filter.contains(item) ? new SinkReply(SinkPriority.TERMINUS, false, NO_LIMIT) : null;
	}

	/** The polymorphic item sink: whatever the pointed inventory already holds. */
	public static <K> @Nullable SinkReply polymorphic(Set<K> inInventory, K item) {
		return inInventory.contains(item) ? new SinkReply(SinkPriority.ITEM_SINK, false, NO_LIMIT) : null;
	}

	/**
	 * The passive supplier: a listed item while the inventory holds fewer than the listed count. The
	 * stack that fills the last gap is accepted whole, so the inventory may end above the count.
	 *
	 * @param wanted the count to keep of each listed item, repeated marks added up
	 * @param have   the counts in the pointed inventory
	 */
	public static <K> @Nullable SinkReply passiveSupplier(Map<K, Integer> wanted, Map<K, Integer> have, K item) {
		return wanted.getOrDefault(item, 0) > have.getOrDefault(item, 0)
				? new SinkReply(SinkPriority.PASSIVE_SUPPLIER, false, NO_LIMIT)
				: null;
	}
}
