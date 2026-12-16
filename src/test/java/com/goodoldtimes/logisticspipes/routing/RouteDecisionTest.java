package com.goodoldtimes.logisticspipes.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.routing.SinkChooser.Assigned;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class RouteDecisionTest {
	private static final UUID HERE = new UUID(0, 1);
	private static final UUID EAST_PIPE = new UUID(0, 2);
	private static final UUID WEST_PIPE = new UUID(0, 3);
	private static final UUID SENDER = new UUID(0, 4);
	private static final UUID GONE = new UUID(0, 5);

	private static final Map<UUID, MjSide> EXITS = Map.of(EAST_PIPE, MjSide.EAST, WEST_PIPE, MjSide.WEST);

	private static final Routes<MjSide> ROUTES = new Routes<>() {
		@Override
		public List<UUID> byCost(UUID from) {
			return List.of(HERE, EAST_PIPE, WEST_PIPE);
		}

		@Override
		public @Nullable MjSide exit(UUID from, UUID to) {
			assertEquals(HERE, from);
			assertNotNull(to);
			return EXITS.get(to);
		}
	};

	@Test
	void noDestinationWithSourceHoldsThenDrops() {
		FakeSinks sinks = new FakeSinks(true, EAST_PIPE, EAST_PIPE);
		RoutedTag tag = new RoutedTag(SENDER, null, TransportMode.UNKNOWN, false);
		assertEquals(new RouteDecision.Hold<>(), decide(tag, sinks));
		tag.setDoNotBuffer(true);
		assertEquals(new RouteDecision.Drop<>(), decide(tag, sinks));
		assertEquals(List.of(), sinks.asked);
		assertTag(tag, SENDER, null, TransportMode.UNKNOWN, true);
	}

	@Test
	void freshItemGetsTheBestSink() {
		FakeSinks sinks = new FakeSinks(true, EAST_PIPE, null);
		RoutedTag tag = new RoutedTag();
		assertEquals(new RouteDecision.Exit<>(MjSide.EAST), decide(tag, sinks));
		assertEquals(List.of("assign"), sinks.asked);
		assertTag(tag, HERE, EAST_PIPE, TransportMode.PASSIVE, false);

		// The best sink may be the pipe the item is in.
		RoutedTag own = new RoutedTag();
		assertEquals(new RouteDecision.Deliver<>(), decide(own, new FakeSinks(true, HERE, null)));
		assertTag(own, HERE, HERE, TransportMode.PASSIVE, true);
	}

	@Test
	void unreachableDestinationIsReassigned() {
		FakeSinks sinks = new FakeSinks(true, WEST_PIPE, null);
		RoutedTag tag = new RoutedTag(SENDER, GONE, TransportMode.ACTIVE, false);
		assertEquals(new RouteDecision.Exit<>(MjSide.WEST), decide(tag, sinks));
		assertEquals(List.of("assign"), sinks.asked);
		assertTag(tag, HERE, WEST_PIPE, TransportMode.PASSIVE, false);
	}

	@Test
	void noSinkHoldsOnce() {
		RoutedTag fresh = new RoutedTag();
		assertEquals(new RouteDecision.Hold<>(), decide(fresh, new FakeSinks(true, null, null)));
		assertTag(fresh, HERE, null, TransportMode.UNKNOWN, false);

		RoutedTag lost = new RoutedTag(SENDER, GONE, TransportMode.ACTIVE, false);
		assertEquals(new RouteDecision.Hold<>(), decide(lost, new FakeSinks(true, null, null)));
		assertTag(lost, HERE, null, TransportMode.ACTIVE, false);
	}

	@Test
	void noSinkAfterWaitingDrops() {
		RoutedTag tag = new RoutedTag(null, null, TransportMode.UNKNOWN, true);
		assertEquals(new RouteDecision.Drop<>(), decide(tag, new FakeSinks(true, null, null)));
	}

	@Test
	void destinationHereDelivers() {
		FakeSinks sinks = new FakeSinks(true, EAST_PIPE, EAST_PIPE);
		RoutedTag tag = new RoutedTag(SENDER, HERE, TransportMode.ACTIVE, false);
		assertEquals(new RouteDecision.Deliver<>(), decide(tag, sinks));
		assertEquals(List.of("wanted"), sinks.asked);
		assertTag(tag, SENDER, HERE, TransportMode.ACTIVE, true);
	}

	@Test
	void destinationHereNotWantedGoesElsewhere() {
		FakeSinks sinks = new FakeSinks(false, HERE, WEST_PIPE);
		RoutedTag tag = new RoutedTag(SENDER, HERE, TransportMode.ACTIVE, false);
		assertEquals(new RouteDecision.Exit<>(MjSide.WEST), decide(tag, sinks));
		assertEquals(List.of("wanted", "assign elsewhere"), sinks.asked);
		assertTag(tag, HERE, WEST_PIPE, TransportMode.PASSIVE, false);

		RoutedTag unwanted = new RoutedTag(SENDER, HERE, TransportMode.ACTIVE, false);
		assertEquals(new RouteDecision.Hold<>(), decide(unwanted, new FakeSinks(false, HERE, null)));
		unwanted = new RoutedTag(SENDER, HERE, TransportMode.ACTIVE, true);
		assertEquals(new RouteDecision.Drop<>(), decide(unwanted, new FakeSinks(false, HERE, null)));
	}

	@Test
	void otherDestinationTakesTheRouteExit() {
		FakeSinks sinks = new FakeSinks(true, EAST_PIPE, EAST_PIPE);
		RoutedTag tag = new RoutedTag(SENDER, WEST_PIPE, TransportMode.ACTIVE, false);
		assertEquals(new RouteDecision.Exit<>(MjSide.WEST), decide(tag, sinks));
		assertEquals(List.of(), sinks.asked);
		assertTag(tag, SENDER, WEST_PIPE, TransportMode.ACTIVE, false);
	}

	@Test
	void copyIsIndependent() {
		RoutedTag tag = new RoutedTag(SENDER, WEST_PIPE, TransportMode.ACTIVE, true);
		RoutedTag copy = tag.copy();
		tag.setSource(null);
		tag.setDestination(null);
		tag.setMode(TransportMode.UNKNOWN);
		tag.setDoNotBuffer(false);
		assertTag(copy, SENDER, WEST_PIPE, TransportMode.ACTIVE, true);
	}

	@Test
	void tagsOfTheSameWayJoinWhateverTheSource() {
		RoutedTag tag = new RoutedTag(SENDER, WEST_PIPE, TransportMode.ACTIVE, false);
		assertTrue(tag.joins(new RoutedTag(EAST_PIPE, WEST_PIPE, TransportMode.ACTIVE, false)));
		assertTrue(tag.joins(new RoutedTag(null, WEST_PIPE, TransportMode.ACTIVE, false)));
		assertTrue(new RoutedTag().joins(new RoutedTag()));

		assertFalse(tag.joins(new RoutedTag(SENDER, EAST_PIPE, TransportMode.ACTIVE, false)));
		assertFalse(tag.joins(new RoutedTag(SENDER, null, TransportMode.ACTIVE, false)));
		assertFalse(tag.joins(new RoutedTag(SENDER, WEST_PIPE, TransportMode.PASSIVE, false)));
		assertFalse(tag.joins(new RoutedTag(SENDER, WEST_PIPE, TransportMode.ACTIVE, true)));
		assertFalse(tag.joins("route"));
	}

	/** Past the centre of its destination, an item takes in none that has yet to be counted there. */
	@Test
	void deliveredItemDoesNotJoinOneStillComing() {
		RoutedTag delivered = new RoutedTag(SENDER, HERE, TransportMode.ACTIVE, false);
		RoutedTag coming = delivered.copy();
		assertTrue(delivered.joins(coming));
		decide(delivered, new FakeSinks(true, null, null));
		assertFalse(delivered.joins(coming));
		assertFalse(coming.joins(delivered));
	}

	private static RouteDecision<MjSide> decide(RoutedTag tag, RouteDecision.Sinks sinks) {
		return RouteDecision.decide(tag, HERE, ROUTES, sinks);
	}

	private static void assertTag(RoutedTag tag, @Nullable UUID source, @Nullable UUID destination,
			TransportMode mode, boolean doNotBuffer) {
		assertEquals(source, tag.source());
		assertEquals(destination, tag.destination());
		assertEquals(mode, tag.mode());
		assertEquals(doNotBuffer, tag.doNotBuffer());
	}

	/** Answers with fixed pipes and writes down what it was asked. */
	private static final class FakeSinks implements RouteDecision.Sinks {
		private final boolean wanted;
		private final @Nullable UUID best;
		private final @Nullable UUID bestElsewhere;
		private final List<String> asked = new ArrayList<>();

		private FakeSinks(boolean wanted, @Nullable UUID best, @Nullable UUID bestElsewhere) {
			this.wanted = wanted;
			this.best = best;
			this.bestElsewhere = bestElsewhere;
		}

		@Override
		public @Nullable Assigned assign(boolean excludeHere) {
			asked.add(excludeHere ? "assign elsewhere" : "assign");
			UUID router = excludeHere ? bestElsewhere : best;
			return router == null ? null
					: new Assigned(router, new SinkReply(SinkPriority.ITEM_SINK, false, 0), TransportMode.PASSIVE);
		}

		@Override
		public boolean stillWanted() {
			asked.add("wanted");
			return wanted;
		}
	}
}
