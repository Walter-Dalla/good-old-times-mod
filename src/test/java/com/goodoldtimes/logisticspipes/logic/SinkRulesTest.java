package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.logisticspipes.routing.SinkPriority;
import com.goodoldtimes.logisticspipes.routing.SinkReply;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SinkRulesTest {
	private static final String IRON = "iron";
	private static final String COBBLE = "cobble";
	private static final SinkReply ITEM_SINK = new SinkReply(SinkPriority.ITEM_SINK, false, 0);
	private static final SinkReply PASSIVE_SUPPLIER = new SinkReply(SinkPriority.PASSIVE_SUPPLIER, false, 0);

	@Test
	void filteredItemIsAnItemSink() {
		assertEquals(ITEM_SINK, SinkRules.itemSink(Set.of(IRON), false, IRON));
		// The list comes before the default route.
		assertEquals(ITEM_SINK, SinkRules.itemSink(Set.of(IRON), true, IRON));
	}

	@Test
	void defaultRouteTakesTheRestAsDefault() {
		SinkReply byDefault = new SinkReply(SinkPriority.DEFAULT_ROUTE, true, 0);
		assertEquals(byDefault, SinkRules.itemSink(Set.of(IRON), true, COBBLE));
		assertEquals(byDefault, SinkRules.itemSink(Set.of(), true, COBBLE));
	}

	@Test
	void withoutDefaultRouteTheRestIsRefused() {
		assertNull(SinkRules.itemSink(Set.of(IRON), false, COBBLE));
		assertNull(SinkRules.itemSink(Set.of(), false, COBBLE));
	}

	@Test
	void terminusOnlyItsList() {
		assertEquals(new SinkReply(SinkPriority.TERMINUS, false, 0), SinkRules.terminus(Set.of(IRON), IRON));
		assertNull(SinkRules.terminus(Set.of(IRON), COBBLE));
	}

	@Test
	void polymorphicFollowsTheInventory() {
		assertEquals(ITEM_SINK, SinkRules.polymorphic(Set.of(IRON), IRON));
		assertNull(SinkRules.polymorphic(Set.of(IRON), COBBLE));
		assertNull(SinkRules.polymorphic(Set.of(), IRON));
	}

	@Test
	void passiveSupplierStopsAtTheCount() {
		Map<String, Integer> wanted = Map.of(IRON, 16);
		assertEquals(PASSIVE_SUPPLIER, SinkRules.passiveSupplier(wanted, Map.of(), IRON));
		assertEquals(PASSIVE_SUPPLIER, SinkRules.passiveSupplier(wanted, Map.of(IRON, 15), IRON));
		assertNull(SinkRules.passiveSupplier(wanted, Map.of(IRON, 16), IRON));
		assertNull(SinkRules.passiveSupplier(wanted, Map.of(IRON, 17), IRON));
	}

	@Test
	void passiveSupplierIgnoresUnlistedItems() {
		assertNull(SinkRules.passiveSupplier(Map.of(IRON, 16), Map.of(), COBBLE));
		assertNull(SinkRules.passiveSupplier(Map.of(IRON, 16), Map.of(COBBLE, 3), COBBLE));
	}
}
