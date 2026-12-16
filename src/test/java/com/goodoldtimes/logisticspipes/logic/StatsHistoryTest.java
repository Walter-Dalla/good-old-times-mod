package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The samples behind the history screen. */
class StatsHistoryTest {
	private final StatsHistory<String> history = new StatsHistory<>();

	@Test
	void keepsTheLastTwenty() {
		for (int count = 1; count <= 20; count++) {
			history.sample(Map.of("stone", count));
		}
		assertEquals(IntStream.rangeClosed(1, 20).boxed().toList(), history.series("stone"));
		history.sample(Map.of("stone", 21));
		assertEquals(IntStream.rangeClosed(2, 21).boxed().toList(), history.series("stone"));
	}

	@Test
	void absentItemCountsZero() {
		history.sample(Map.of("stone", 5));
		history.sample(Map.of("dirt", 3));
		assertEquals(List.of(5, 0), history.series("stone"));
		assertEquals(List.of(0, 3), history.series("dirt"));
		assertEquals(List.of(0, 0), history.series("sand"));
	}

	@Test
	void seriesIsOldestFirst() {
		assertEquals(List.of(), history.series("stone"));
		history.sample(Map.of("stone", 7));
		history.sample(Map.of("stone", 2));
		history.sample(Map.of("stone", 9));
		assertEquals(List.of(7, 2, 9), history.series("stone"));
		assertEquals(9, history.max("stone"));
	}

	@Test
	void maxOfAnUnknownItemIsZero() {
		assertEquals(0, history.max("stone"));
		history.sample(Map.of("dirt", 3));
		assertEquals(0, history.max("stone"));
	}

	@Test
	void sampleIsACopy() {
		Map<String, Integer> available = new HashMap<>(Map.of("stone", 4));
		history.sample(available);
		available.put("stone", 40);
		assertEquals(List.of(4), history.series("stone"));
	}
}
