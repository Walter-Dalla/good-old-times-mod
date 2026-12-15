package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.logisticspipes.logic.OrderList.Entry;
import com.goodoldtimes.logisticspipes.logic.OrderList.Filter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The list of the order screen; the texts come from stepping the original's statements. */
class OrderListTest {
	private static final Entry<Integer> STOCKED = new Entry<>(1, 12, false);
	private static final Entry<Integer> CRAFTED = new Entry<>(2, 0, true);
	private static final Entry<Integer> STOCKED_AND_CRAFTED = new Entry<>(3, 5, true);
	private static final List<Entry<Integer>> MIXED = List.of(STOCKED_AND_CRAFTED, STOCKED, CRAFTED);

	@Test
	void sortsByTheComparator() {
		assertEquals(List.of(STOCKED, CRAFTED, STOCKED_AND_CRAFTED), list(MIXED, Filter.BOTH).page(0));
		assertEquals(List.of(STOCKED_AND_CRAFTED, CRAFTED, STOCKED),
				new OrderList<>(MIXED, Comparator.<Integer>reverseOrder(), Filter.BOTH).page(0));
	}

	@Test
	void seventyPerPage() {
		assertEquals(70, OrderList.PAGE);
		assertEquals(1, stocked(70).pages());
		assertEquals(2, stocked(71).pages());
		assertEquals(2, stocked(140).pages());
		OrderList<Integer> list = stocked(141);
		assertEquals(3, list.pages());
		assertEquals(70, list.page(0).size());
		assertEquals(70, list.page(1).getFirst().item());
		assertEquals(List.of(new Entry<>(140, 1, false)), list.page(2));
	}

	@Test
	void pagePastTheEndIsTheLast() {
		OrderList<Integer> list = stocked(71);
		assertEquals(list.page(1), list.page(5));
		assertEquals(list.page(0), list.page(-1));
	}

	@Test
	void emptyListHasOnePage() {
		assertEquals(1, stocked(0).pages());
		assertEquals(List.of(), stocked(0).page(0));
	}

	@Test
	void craftFilterKeepsCraftable() {
		assertEquals(List.of(CRAFTED, new Entry<>(3, 0, true)), list(MIXED, Filter.CRAFT).page(0));
	}

	@Test
	void supplyFilterKeepsStocked() {
		assertEquals(List.of(STOCKED, STOCKED_AND_CRAFTED), list(MIXED, Filter.SUPPLY).page(0));
	}

	@Test
	void filterButtonGoesRoundTheThree() {
		assertEquals(Filter.CRAFT, Filter.BOTH.next());
		assertEquals(Filter.SUPPLY, Filter.CRAFT.next());
		assertEquals(Filter.BOTH, Filter.SUPPLY.next());
	}

	@Test
	void countTextAbbreviates() {
		assertEquals("0", OrderList.countText(0));
		assertEquals("", OrderList.countText(1));
		assertEquals("2", OrderList.countText(2));
		assertEquals("999", OrderList.countText(999));
		assertEquals("1K", OrderList.countText(1000));
		assertEquals("1K", OrderList.countText(1500));
		assertEquals("999K", OrderList.countText(999999));
		assertEquals("1M", OrderList.countText(1000000));
	}

	@Test
	void amountNeverBelowOne() {
		assertEquals(1, OrderList.step(1, -1));
		assertEquals(1, OrderList.step(10, -10));
		assertEquals(1, OrderList.step(11, -10));
		assertEquals(2, OrderList.step(12, -10));
		assertEquals(2, OrderList.step(1, 1));
		assertEquals(11, OrderList.step(1, 10));
		assertEquals(Integer.MAX_VALUE, OrderList.step(Integer.MAX_VALUE, 10));
	}

	private static OrderList<Integer> list(List<Entry<Integer>> entries, Filter filter) {
		return new OrderList<>(entries, Comparator.<Integer>naturalOrder(), filter);
	}

	private static OrderList<Integer> stocked(int items) {
		return list(IntStream.range(0, items).mapToObj(item -> new Entry<>(item, 1, false)).toList(), Filter.BOTH);
	}
}
