package com.goodoldtimes.logisticspipes.routing;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.logisticspipes.routing.SinkChooser.Assigned;
import com.goodoldtimes.logisticspipes.routing.SinkChooser.Candidate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SinkChooserTest {
	private static final UUID NEAR = new UUID(0, 1);
	private static final UUID MIDDLE = new UUID(0, 2);
	private static final UUID FAR = new UUID(0, 3);

	private static final SinkReply DEFAULT_ROUTE = new SinkReply(SinkPriority.DEFAULT_ROUTE, true, 0);
	private static final SinkReply TERMINUS = new SinkReply(SinkPriority.TERMINUS, false, 0);
	private static final SinkReply ITEM_SINK = new SinkReply(SinkPriority.ITEM_SINK, false, 0);
	private static final SinkReply PASSIVE_SUPPLIER = new SinkReply(SinkPriority.PASSIVE_SUPPLIER, false, 16);

	@Test
	void higherClassWins() {
		assertArrayEquals(new SinkPriority[] {SinkPriority.DEFAULT_ROUTE, SinkPriority.TERMINUS,
				SinkPriority.ITEM_SINK, SinkPriority.PASSIVE_SUPPLIER}, SinkPriority.values());
		List<SinkReply> rising = List.of(DEFAULT_ROUTE, TERMINUS, ITEM_SINK, PASSIVE_SUPPLIER);
		for (int i = 1; i < rising.size(); i++) {
			SinkReply lower = rising.get(i - 1);
			SinkReply higher = rising.get(i);
			Assigned expected = new Assigned(FAR, higher, TransportMode.PASSIVE);
			assertEquals(expected, SinkChooser.best(List.of(wants(NEAR, lower), wants(FAR, higher))));
			assertEquals(expected, SinkChooser.best(List.of(wants(FAR, higher), wants(NEAR, lower))));
		}
	}

	@Test
	void nearestWinsATie() {
		assertEquals(new Assigned(MIDDLE, ITEM_SINK, TransportMode.PASSIVE),
				SinkChooser.best(List.of(wants(NEAR, TERMINUS), wants(MIDDLE, ITEM_SINK), wants(FAR, ITEM_SINK))));
	}

	@Test
	void disabledPipeIsSkipped() {
		assertEquals(new Assigned(FAR, TERMINUS, TransportMode.PASSIVE),
				SinkChooser.best(List.of(new Candidate(NEAR, false, PASSIVE_SUPPLIER), wants(FAR, TERMINUS))));
	}

	@Test
	void defaultRouteGivesDefaultMode() {
		assertEquals(new Assigned(NEAR, DEFAULT_ROUTE, TransportMode.DEFAULT),
				SinkChooser.best(List.of(wants(NEAR, DEFAULT_ROUTE))));
	}

	@Test
	void nobodyGivesNull() {
		assertNull(SinkChooser.best(List.of()));
		assertNull(SinkChooser.best(List.of(new Candidate(NEAR, true, null), new Candidate(FAR, false, ITEM_SINK))));
	}

	private static Candidate wants(UUID router, SinkReply reply) {
		return new Candidate(router, true, reply);
	}
}
