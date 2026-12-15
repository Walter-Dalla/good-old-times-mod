package com.goodoldtimes.logisticspipes.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.routing.RouteTable.Link;
import com.goodoldtimes.logisticspipes.routing.RouteTable.Route;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RouteTableTest {
	private static final UUID A = new UUID(0, 1);
	private static final UUID B = new UUID(0, 2);
	private static final UUID C = new UUID(0, 3);
	private static final UUID D = new UUID(0, 4);
	private static final List<UUID> ORDER = List.of(A, B, C, D);

	private final Map<UUID, Map<UUID, Link>> links = new HashMap<>();

	private void link(UUID from, MjSide face, UUID to, int metric) {
		links.computeIfAbsent(from, key -> new HashMap<>()).put(to, new Link(face, metric));
	}

	private RouteTable from(UUID router) {
		return RouteTable.compute(router, links, ORDER);
	}

	@Test
	void selfComesFirst() {
		// C joined last and still leads its own list.
		link(C, MjSide.UP, A, 1);
		link(C, MjSide.DOWN, B, 2);
		RouteTable table = from(C);
		assertEquals(List.of(C, A, B), table.byCost());
		assertEquals(new Route(null, 0), table.routes().get(C));
		assertEquals(List.of(D), from(D).byCost());
	}

	@Test
	void cheaperRouteThroughTwoHopsWins() {
		link(A, MjSide.EAST, C, 10);
		link(A, MjSide.NORTH, B, 3);
		link(B, MjSide.WEST, C, 4);
		RouteTable table = from(A);
		assertEquals(new Route(MjSide.NORTH, 7), table.routes().get(C));
		assertEquals(List.of(A, B, C), table.byCost());
	}

	@Test
	void firstHopIsTheFaceTowardsTheFirstRouter() {
		link(A, MjSide.SOUTH, B, 2);
		link(B, MjSide.EAST, C, 2);
		link(C, MjSide.UP, D, 2);
		RouteTable table = from(A);
		for (UUID reached : List.of(B, C, D)) {
			assertEquals(MjSide.SOUTH, table.routes().get(reached).exit());
		}
		assertEquals(6, table.routes().get(D).cost());
	}

	@Test
	void unreachableRouterHasNoRoute() {
		link(A, MjSide.SOUTH, B, 2);
		link(C, MjSide.SOUTH, D, 2);
		RouteTable table = from(A);
		assertEquals(List.of(A, B), table.byCost());
		assertFalse(table.routes().containsKey(C));
		assertFalse(table.routes().containsKey(D));
	}

	@Test
	void tiesFollowJoinOrder() {
		link(A, MjSide.UP, D, 2);
		link(A, MjSide.DOWN, C, 2);
		link(A, MjSide.WEST, B, 2);
		assertEquals(List.of(A, B, C, D), from(A).byCost());
		assertEquals(List.of(A, D, B, C), RouteTable.compute(A, links, List.of(D, B, A, C)).byCost());
	}

	@Test
	void equalWaysGoThroughTheEarlierRouter() {
		link(A, MjSide.UP, B, 2);
		link(A, MjSide.DOWN, C, 2);
		link(B, MjSide.EAST, D, 3);
		link(C, MjSide.EAST, D, 3);
		assertEquals(MjSide.UP, from(A).routes().get(D).exit());
		assertEquals(MjSide.DOWN, RouteTable.compute(A, links, List.of(A, C, B, D)).routes().get(D).exit());
	}

	@Test
	void oneWayLinkIsNotUsedBackwards() {
		link(A, MjSide.SOUTH, B, 2);
		assertEquals(List.of(A, B), from(A).byCost());
		assertEquals(List.of(B), from(B).byCost());
	}

	@Test
	void aLinkWalksAtLeastOnePipe() {
		assertThrows(IllegalArgumentException.class, () -> new Link(MjSide.UP, 0));
	}
}
