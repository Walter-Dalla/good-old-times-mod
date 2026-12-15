package com.goodoldtimes.logisticspipes.logic;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/** How many of each item the network had over the last minutes. Kept in memory only. */
public final class StatsHistory<K> {
	/** Ticks between two samples. */
	public static final int PERIOD = 1200;
	/** Samples kept. */
	public static final int SAMPLES = 20;

	private final Deque<Map<K, Integer>> samples = new ArrayDeque<>();

	/** Adds a sample, forgetting the oldest one when there are too many. */
	public void sample(Map<K, Integer> availableNow) {
		samples.addLast(Map.copyOf(availableNow));
		if (samples.size() > SAMPLES) {
			samples.removeFirst();
		}
	}

	/** The count of an item in each sample taken, the oldest first; 0 where the item was absent. */
	public List<Integer> series(K item) {
		return samples.stream().map(sample -> sample.getOrDefault(item, 0)).toList();
	}

	/** The highest count of an item in the samples, 0 when it is in none. */
	public int max(K item) {
		return series(item).stream().mapToInt(Integer::intValue).max().orElse(0);
	}
}
