package com.goodoldtimes.logisticspipes.routing;

/**
 * How strongly a pipe wants an item it accepts. The order is the rule: a later constant wins over
 * an earlier one, however far its pipe is.
 */
public enum SinkPriority {
	/** An item sink with the default route on, taking what nobody else wants. */
	DEFAULT_ROUTE,
	TERMINUS,
	/** An item sink that lists the item, or a polymorphic sink whose inventory already holds it. */
	ITEM_SINK,
	PASSIVE_SUPPLIER
}
