package com.goodoldtimes.logisticspipes.logic;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** The items the order screen offers under one filter, sorted and cut into pages. */
public final class OrderList<K> {
	public static final int COLUMNS = 10;
	public static final int ROWS = 7;
	/** Entries on one page. */
	public static final int PAGE = COLUMNS * ROWS;

	private static final int THOUSAND = 1_000;
	private static final int MILLION = 1_000_000;

	private final List<Entry<K>> entries;

	/**
	 * @param entries what the network offers, each item once
	 * @param order   the order of the items on the screen
	 */
	public OrderList(Collection<Entry<K>> entries, Comparator<K> order, Filter filter) {
		this.entries = entries.stream()
				.filter(filter::keeps)
				.map(filter::shown)
				.sorted(Comparator.comparing(Entry::item, order))
				.toList();
	}

	/** How many pages there are, at least 1. */
	public int pages() {
		return Math.max(1, Math.ceilDiv(entries.size(), PAGE));
	}

	/** The entries of a page, counted from 0; an index past either end gives the page at that end. */
	public List<Entry<K>> page(int index) {
		int first = Math.clamp(index, 0, pages() - 1) * PAGE;
		return entries.subList(first, Math.min(first + PAGE, entries.size()));
	}

	/** The short text drawn under an item: nothing for a single one, whole thousands as K, whole millions as M. */
	public static String countText(int count) {
		if (count == 1) {
			return "";
		}
		if (count < THOUSAND) {
			return Integer.toString(count);
		}
		return count < MILLION ? count / THOUSAND + "K" : count / MILLION + "M";
	}

	/** The amount to order after a button or the wheel changed it, never below 1. */
	public static int step(int amount, int delta) {
		return (int) Math.clamp((long) amount + delta, 1, Integer.MAX_VALUE);
	}

	/**
	 * An item of the network.
	 *
	 * @param available how many are in stock
	 * @param craftable whether the network knows how to make it
	 */
	public record Entry<K>(K item, int available, boolean craftable) {
	}

	/** Which items the screen shows; the constants follow the cycle of the button. */
	public enum Filter {
		BOTH,
		/** Only what can be made. The stock is not consulted, so every count is 0. */
		CRAFT,
		/** Only what is in stock. */
		SUPPLY;

		/** The filter the button switches to. */
		public Filter next() {
			return values()[(ordinal() + 1) % values().length];
		}

		private boolean keeps(Entry<?> entry) {
			return switch (this) {
				case BOTH -> true;
				case CRAFT -> entry.craftable();
				case SUPPLY -> entry.available() > 0;
			};
		}

		private <K> Entry<K> shown(Entry<K> entry) {
			return this == CRAFT ? new Entry<>(entry.item(), 0, true) : entry;
		}
	}
}
