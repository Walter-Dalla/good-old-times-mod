package com.goodoldtimes.logisticspipes.request;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.logisticspipes.request.ProviderRule.Slot;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProviderRuleTest {
	private static final String IRON = "iron";
	private static final String COBBLE = "cobble";

	/** Iron in the first slot, in a middle one and in the last. */
	private static final List<Slot<String>> CHEST = List.of(new Slot<>(IRON, 10), new Slot<>(COBBLE, 4),
			new Slot<>(IRON, 1), Slot.empty(), new Slot<>(IRON, 20));
	/** Empty first and last slots; iron only in the slots 3 and 4. */
	private static final List<Slot<String>> MIDDLE = List.of(Slot.empty(), new Slot<>(COBBLE, 8), Slot.empty(),
			new Slot<>(IRON, 5), new Slot<>(IRON, 6), Slot.empty());

	private static Map<String, Integer> offered(List<Slot<String>> slots, ExtractionMode mode) {
		return ProviderRule.available(List.of(slots), mode, Set.of(), false, Map.of());
	}

	@Test
	void normalOffersEverything() {
		assertEquals(Map.of(IRON, 31, COBBLE, 4), offered(CHEST, ExtractionMode.NORMAL));
	}

	@Test
	void leaveFirstHidesTheFirstSlot() {
		assertEquals(Map.of(IRON, 21, COBBLE, 4), offered(CHEST, ExtractionMode.LEAVE_FIRST));
	}

	@Test
	void leaveLastHidesTheLastSlot() {
		assertEquals(Map.of(IRON, 11, COBBLE, 4), offered(CHEST, ExtractionMode.LEAVE_LAST));
	}

	@Test
	void leaveFirstAndLastHidesBoth() {
		assertEquals(Map.of(IRON, 1, COBBLE, 4), offered(CHEST, ExtractionMode.LEAVE_FIRST_AND_LAST));
		// One slot is both the first and the last; no slot at all is no error.
		assertEquals(Map.of(), offered(List.of(new Slot<>(IRON, 9)), ExtractionMode.LEAVE_FIRST_AND_LAST));
		assertEquals(Map.of(), offered(List.of(), ExtractionMode.LEAVE_FIRST_AND_LAST));
	}

	@Test
	void leaveOneKeepsOneOfEveryStack() {
		assertEquals(Map.of(IRON, 28, COBBLE, 3), offered(CHEST, ExtractionMode.LEAVE_ONE));
		assertEquals(Map.of(), offered(List.of(new Slot<>(IRON, 1)), ExtractionMode.LEAVE_ONE));
	}

	@Test
	void theModesFollowEachOtherInACycle() {
		assertEquals(ExtractionMode.LEAVE_FIRST, ExtractionMode.NORMAL.next());
		assertEquals(ExtractionMode.LEAVE_LAST, ExtractionMode.LEAVE_FIRST.next());
		assertEquals(ExtractionMode.LEAVE_FIRST_AND_LAST, ExtractionMode.LEAVE_LAST.next());
		assertEquals(ExtractionMode.LEAVE_ONE, ExtractionMode.LEAVE_FIRST_AND_LAST.next());
		assertEquals(ExtractionMode.NORMAL, ExtractionMode.LEAVE_ONE.next());
	}

	@Test
	void leaveFirstHidesTheSlotNotTheStack() {
		assertEquals(11, offered(MIDDLE, ExtractionMode.LEAVE_FIRST).get(IRON));
		assertEquals(3, ProviderRule.takeFrom(MIDDLE, ExtractionMode.LEAVE_FIRST, IRON));
	}

	@Test
	void emptySlotsKeepTheirPlace() {
		// The hidden slots are the empty ones at the ends, so nothing is held back.
		assertEquals(Map.of(IRON, 11, COBBLE, 8), offered(MIDDLE, ExtractionMode.LEAVE_FIRST_AND_LAST));
		assertEquals(3, ProviderRule.takeFrom(MIDDLE, ExtractionMode.LEAVE_FIRST_AND_LAST, IRON));
	}

	@Test
	void emptyFilterProvidesEverything() {
		Map<String, Integer> all = Map.of(IRON, 31, COBBLE, 4);
		assertEquals(all, ProviderRule.available(List.of(CHEST), ExtractionMode.NORMAL, Set.of(), false, Map.of()));
		assertEquals(all, ProviderRule.available(List.of(CHEST), ExtractionMode.NORMAL, Set.of(), true, Map.of()));
	}

	@Test
	void includeKeepsOnlyTheListed() {
		assertEquals(Map.of(COBBLE, 4),
				ProviderRule.available(List.of(CHEST), ExtractionMode.NORMAL, Set.of(COBBLE), false, Map.of()));
	}

	@Test
	void excludeRemovesTheListed() {
		assertEquals(Map.of(IRON, 31),
				ProviderRule.available(List.of(CHEST), ExtractionMode.NORMAL, Set.of(COBBLE), true, Map.of()));
	}

	@Test
	void reservedIsSubtractedOnceFromTheSum() {
		// Each inventory loses its own first slot: 21 + 11 iron, then 12 reserved.
		assertEquals(Map.of(IRON, 20, COBBLE, 12), ProviderRule.available(List.of(CHEST, MIDDLE),
				ExtractionMode.LEAVE_FIRST, Set.of(), false, Map.of(IRON, 12)));
	}

	@Test
	void itemFullyReservedIsAbsent() {
		assertEquals(Map.of(IRON, 31), ProviderRule.available(List.of(CHEST), ExtractionMode.NORMAL, Set.of(), false,
				Map.of(COBBLE, 4)));
		assertEquals(Map.of(IRON, 31), ProviderRule.available(List.of(CHEST), ExtractionMode.NORMAL, Set.of(), false,
				Map.of(COBBLE, 9)));
	}

	@Test
	void takeFromRespectsTheMode() {
		assertEquals(0, ProviderRule.takeFrom(CHEST, ExtractionMode.NORMAL, IRON));
		assertEquals(2, ProviderRule.takeFrom(CHEST, ExtractionMode.LEAVE_FIRST, IRON));
		assertEquals(0, ProviderRule.takeFrom(CHEST, ExtractionMode.LEAVE_LAST, IRON));
		assertEquals(2, ProviderRule.takeFrom(CHEST, ExtractionMode.LEAVE_FIRST_AND_LAST, IRON));
		assertEquals(0, ProviderRule.takeFrom(CHEST, ExtractionMode.LEAVE_ONE, IRON));
		List<Slot<String>> single = List.of(new Slot<>(IRON, 1), new Slot<>(IRON, 2));
		assertEquals(1, ProviderRule.takeFrom(single, ExtractionMode.LEAVE_ONE, IRON));
		assertEquals(-1, ProviderRule.takeFrom(single.subList(0, 1), ExtractionMode.LEAVE_ONE, IRON));
		assertEquals(-1, ProviderRule.takeFrom(CHEST, ExtractionMode.NORMAL, "gold"));
	}
}
