package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.logisticspipes.request.ProviderRule.Slot;
import com.goodoldtimes.logisticspipes.routing.SinkReply;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QuickSortRuleTest {
	/** Cobble in slot 3, iron in slot 5 and in the last one, the rest empty. */
	private static List<Slot<String>> inventory(int size) {
		List<Slot<String>> slots = new ArrayList<>(Collections.nCopies(size, Slot.empty()));
		slots.set(3, new Slot<>("cobble", 64));
		slots.set(5, new Slot<>("iron", 12));
		slots.set(size - 1, new Slot<>("iron", 64));
		return slots;
	}

	@Test
	void smallInventoryIsIgnored() {
		assertEquals(-1, QuickSortRule.pick(26, inventory(26), item -> true));
		assertEquals(3, QuickSortRule.pick(27, inventory(27), item -> true));
	}

	@Test
	void sendsTheFirstWantedStack() {
		assertEquals(5, QuickSortRule.pick(27, inventory(27), "iron"::equals));
		assertEquals(-1, QuickSortRule.pick(27, inventory(27), "gold"::equals));
	}

	@Test
	void defaultRouteAloneIsNotEnough() {
		// The network: an item sink that lists iron, with the default route on for everything else.
		assertEquals(5, QuickSortRule.pick(54, inventory(54), item -> wanted(Set.of("iron"), item)));
		assertEquals(-1, QuickSortRule.pick(54, inventory(54), item -> wanted(Set.of(), item)));
	}

	private static boolean wanted(Set<String> filter, String item) {
		SinkReply reply = SinkRules.itemSink(filter, true, item);
		return reply != null && !reply.isDefault();
	}

	@Test
	void sixTicksAfterASendOtherwiseOneHundred() {
		assertEquals(6, QuickSortRule.nextDelay(true));
		assertEquals(100, QuickSortRule.nextDelay(false));
	}
}
