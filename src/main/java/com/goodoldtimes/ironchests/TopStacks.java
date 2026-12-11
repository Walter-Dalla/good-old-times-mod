package com.goodoldtimes.ironchests;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the crystal chest shows through its glass: the most plentiful kinds of item it holds.
 * Counts of the same key are summed over all slots; the result is sorted by total count,
 * largest first, ties keeping the slot order of first appearance, and cut at {@link #MAX}.
 * Generic over the key so the rule is tested without the game.
 */
public final class TopStacks {
	/** At most this many kinds are shown. */
	public static final int MAX = 8;

	private TopStacks() {
	}

	/** One kind of item and how many of it the chest holds. */
	public record Entry<K>(K key, int count) {
	}

	/**
	 * @param content the chest content in slot order, as (key, count) pairs; empty slots
	 *                ({@code null} key or count below 1) are skipped
	 * @return at most {@link #MAX} entries, summed and sorted as described above
	 */
	public static <K> List<Entry<K>> of(Iterable<Entry<K>> content) {
		Map<K, Integer> totals = new LinkedHashMap<>();
		for (Entry<K> entry : content) {
			if (entry.key() != null && entry.count() > 0) {
				totals.merge(entry.key(), entry.count(), Integer::sum);
			}
		}
		List<Entry<K>> sorted = new ArrayList<>(totals.size());
		totals.forEach((key, count) -> sorted.add(new Entry<>(key, count)));
		// List.sort is stable: equal totals keep the order of first appearance.
		sorted.sort((a, b) -> Integer.compare(b.count(), a.count()));
		return List.copyOf(sorted.subList(0, Math.min(MAX, sorted.size())));
	}
}
