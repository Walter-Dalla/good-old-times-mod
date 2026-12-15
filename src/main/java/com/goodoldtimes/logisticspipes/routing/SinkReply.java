package com.goodoldtimes.logisticspipes.routing;

/**
 * The answer of a pipe that accepts an item.
 *
 * @param priority  how strongly it wants the item
 * @param isDefault whether it takes the item only as a default route
 * @param maxItems  the most items it takes at once, 0 for no limit
 */
public record SinkReply(SinkPriority priority, boolean isDefault, int maxItems) {
}
