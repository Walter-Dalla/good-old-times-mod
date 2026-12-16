package com.goodoldtimes.logisticspipes;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The orders a pipe accepted and has not sent whole, the oldest first. Saves {@code orders}, a list
 * of {@code item}, {@code count} still to send and {@code destination}, in the order they are
 * served. Whoever changes the queue tells the pipe's host.
 */
final class OrderQueue {
	private static final String ORDERS_TAG = "orders";
	private static final String ITEM_TAG = "item";
	private static final String COUNT_TAG = "count";
	private static final String DESTINATION_TAG = "destination";

	/** An accepted order, with what is left of it to send. */
	record Order(ItemKey item, int count, UUID destination) {
	}

	private final Deque<Order> orders = new ArrayDeque<>();

	boolean isEmpty() {
		return orders.isEmpty();
	}

	void add(ItemKey item, int count, UUID destination) {
		orders.addLast(new Order(item, count, destination));
	}

	/** Takes the oldest order out; null for none. */
	@Nullable Order poll() {
		return orders.poll();
	}

	/** Puts an order that was taken out back in front, with what is left of it; with nothing left it is done. */
	void putBack(Order order, int left) {
		if (left > 0) {
			orders.addFirst(new Order(order.item(), left, order.destination()));
		}
	}

	/** How many of each item are still to be sent. */
	Map<ItemKey, Integer> counts() {
		Map<ItemKey, Integer> counts = new HashMap<>();
		for (Order order : orders) {
			counts.merge(order.item(), order.count(), Integer::sum);
		}
		return counts;
	}

	/** Writes the list beside the other keys of the logic. */
	void save(ValueOutput output) {
		ValueOutput.ValueOutputList list = output.childrenList(ORDERS_TAG);
		for (Order order : orders) {
			ValueOutput entry = list.addChild();
			entry.store(ITEM_TAG, ItemKey.CODEC, order.item());
			entry.putInt(COUNT_TAG, order.count());
			entry.store(DESTINATION_TAG, UUIDUtil.CODEC, order.destination());
		}
	}

	/** An order that cannot be read whole is left out. */
	void load(ValueInput input) {
		orders.clear();
		for (ValueInput entry : input.childrenListOrEmpty(ORDERS_TAG)) {
			ItemKey item = entry.read(ITEM_TAG, ItemKey.CODEC).orElse(null);
			UUID destination = entry.read(DESTINATION_TAG, UUIDUtil.CODEC).orElse(null);
			int count = entry.getIntOr(COUNT_TAG, 0);
			if (item != null && destination != null && count > 0) {
				add(item, count, destination);
			}
		}
	}
}
