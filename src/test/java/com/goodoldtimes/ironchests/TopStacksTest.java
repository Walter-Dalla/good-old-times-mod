package com.goodoldtimes.ironchests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ironchests.TopStacks.Entry;

class TopStacksTest {
	private static Entry<String> e(String key, int count) {
		return new Entry<>(key, count);
	}

	@Test
	void emptyContentGivesEmptyList() {
		assertTrue(TopStacks.<String>of(List.of()).isEmpty());
	}

	@Test
	void emptySlotsAreSkipped() {
		List<Entry<String>> content = new ArrayList<>();
		content.add(e(null, 0));
		content.add(e("stone", 0));
		content.add(e(null, 5));
		assertTrue(TopStacks.of(content).isEmpty());
	}

	@Test
	void countsOfTheSameKeyAreSummedOverSlots() {
		List<Entry<String>> top = TopStacks.of(List.of(e("stone", 64), e("dirt", 10), e("stone", 64), e("stone", 3)));
		assertEquals(List.of(e("stone", 131), e("dirt", 10)), top);
	}

	@Test
	void sortedByTotalCountDescending() {
		List<Entry<String>> top = TopStacks.of(List.of(e("a", 1), e("b", 30), e("c", 7), e("b", 5), e("d", 12)));
		assertEquals(List.of(e("b", 35), e("d", 12), e("c", 7), e("a", 1)), top);
	}

	@Test
	void tiesKeepSlotOrderOfFirstAppearance() {
		List<Entry<String>> top = TopStacks.of(List.of(e("x", 4), e("y", 8), e("z", 2), e("x", 4), e("w", 8), e("z", 6)));
		assertEquals(List.of(e("x", 8), e("y", 8), e("z", 8), e("w", 8)), top);
	}

	@Test
	void cutAtEight() {
		List<Entry<String>> content = new ArrayList<>();
		for (int i = 1; i <= 12; i++) {
			content.add(e("k" + i, i));
		}
		List<Entry<String>> top = TopStacks.of(content);
		assertEquals(TopStacks.MAX, top.size());
		assertEquals(8, top.size());
		List<Entry<String>> expected = new ArrayList<>();
		for (int i = 12; i >= 5; i--) {
			expected.add(e("k" + i, i));
		}
		assertEquals(expected, top);
	}

	@Test
	void cutAtEightKeepsTheFirstOfATieAtTheBoundary() {
		List<Entry<String>> content = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			content.add(e("t" + i, 5));
		}
		List<Entry<String>> top = TopStacks.of(content);
		assertEquals(8, top.size());
		for (int i = 0; i < 8; i++) {
			assertEquals("t" + i, top.get(i).key());
		}
	}
}
