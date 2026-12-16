package com.goodoldtimes.logisticspipes.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.routing.RouteTable.Link;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RouterNetTest {
	private static final UUID A = new UUID(0, 1);
	private static final UUID B = new UUID(0, 2);
	private static final UUID C = new UUID(0, 3);
	private static final UUID STRANGER = new UUID(0, 9);

	private final RouterNet net = new RouterNet();

	/** A, B and C in a line towards the east, two pipes apart. */
	@BeforeEach
	void line() {
		net.join(A);
		net.join(B);
		net.join(C);
		net.publish(A, Map.of(B, new Link(MjSide.EAST, 2)));
		net.publish(B, Map.of(A, new Link(MjSide.WEST, 2), C, new Link(MjSide.EAST, 2)));
		net.publish(C, Map.of(B, new Link(MjSide.WEST, 2)));
	}

	@Test
	void publishingTheSameLinksKeepsTheVersion() {
		long version = net.version();
		assertFalse(net.publish(A, new HashMap<>(Map.of(B, new Link(MjSide.EAST, 2)))));
		assertEquals(version, net.version());
		assertTrue(net.publish(A, Map.of(B, new Link(MjSide.EAST, 3))));
		assertEquals(version + 1, net.version());
		assertTrue(net.publish(A, Map.of(B, new Link(MjSide.UP, 3))));
		assertEquals(version + 2, net.version());
		assertTrue(net.publish(A, Map.of()));
		assertEquals(version + 3, net.version());
	}

	@Test
	void findingNothingAtFirstIsNoChange() {
		net.join(STRANGER);
		long version = net.version();
		assertFalse(net.publish(STRANGER, Map.of()));
		assertEquals(version, net.version());
	}

	@Test
	void aPublishedMapIsCopied() {
		Map<UUID, Link> found = new HashMap<>(Map.of(B, new Link(MjSide.UP, 1)));
		net.publish(A, found);
		found.clear();
		assertEquals(MjSide.UP, net.exit(A, B));
		assertTrue(net.publish(A, found));
	}

	@Test
	void routesCrossTheNet() {
		assertEquals(List.of(A, B, C), net.byCost(A));
		assertEquals(List.of(B, A, C), net.byCost(B));
		assertEquals(MjSide.EAST, net.exit(A, C));
		assertEquals(MjSide.WEST, net.exit(C, A));
		assertTrue(net.reachable(A, C));
		assertTrue(net.reachable(A, A));
		assertNull(net.exit(A, A));
	}

	@Test
	void leavingForgetsTheRoutes() {
		long version = net.version();
		assertTrue(net.claim(B, 4));
		net.leave(B);
		assertEquals(version + 1, net.version());
		// A still publishes its link to B, which has gone.
		assertEquals(List.of(A), net.byCost(A));
		assertNull(net.exit(A, B));
		assertFalse(net.reachable(A, B));
		assertFalse(net.reachable(A, C));
		assertEquals(List.of(), net.byCost(B));
		assertFalse(net.reachable(B, B));
		assertEquals(Set.of(), net.routedFaces(B));
		assertNull(net.satellite(4));
	}

	@Test
	void aRouterThatIsNotInTheNetChangesNothing() {
		long version = net.version();
		assertFalse(net.publish(STRANGER, Map.of(A, new Link(MjSide.UP, 1))));
		net.leave(STRANGER);
		net.join(A);
		assertEquals(version, net.version());
		assertEquals(List.of(), net.byCost(STRANGER));
		assertNull(net.exit(STRANGER, A));
	}

	@Test
	void tablesAreRebuiltAfterAChange() {
		assertEquals(MjSide.EAST, net.exit(A, C));
		net.publish(A, Map.of(B, new Link(MjSide.EAST, 2), C, new Link(MjSide.UP, 1)));
		assertEquals(MjSide.UP, net.exit(A, C));
		assertEquals(List.of(A, C, B), net.byCost(A));
		net.leave(C);
		assertEquals(List.of(A, B), net.byCost(A));
		// Back in the net, C is reached again through the link A still publishes.
		net.join(C);
		assertEquals(List.of(A, C, B), net.byCost(A));
	}

	@Test
	void aRouterThatComesBackGoesToTheEndOfTheOrder() {
		net.publish(A, Map.of(B, new Link(MjSide.EAST, 2), C, new Link(MjSide.UP, 2)));
		assertEquals(List.of(A, B, C), net.byCost(A));
		net.leave(B);
		net.join(B);
		assertEquals(List.of(A, C, B), net.byCost(A));
	}

	@Test
	void dueOnTheFirstTickAndEveryTwentyAtTheOffset() {
		assertTrue(RouterNet.due(7, 3, true));
		for (long time = 0; time < 60; time++) {
			assertEquals(time == 3 || time == 23 || time == 43, RouterNet.due(time, 3, false));
		}
		assertEquals(1, net.offset(A));
		assertEquals(2, net.offset(B));
		assertEquals(3, net.offset(C));
		for (int i = 4; i <= 21; i++) {
			UUID id = new UUID(1, i);
			net.join(id);
			assertEquals(i % 20, net.offset(id));
		}
	}

	@Test
	void satelliteIdIsUniquePerNet() {
		assertTrue(net.claim(A, 1));
		assertTrue(net.claim(B, 2));
		assertFalse(net.claim(B, 1));
		assertEquals(A, net.satellite(1));
		assertEquals(B, net.satellite(2));
		assertTrue(net.claim(A, 1));
		// A new id frees the one before it.
		assertTrue(net.claim(A, 3));
		assertNull(net.satellite(1));
		assertTrue(net.claim(B, 1));
		assertTrue(new RouterNet().claim(C, 1));
	}

	@Test
	void nextFreeSkipsUsedIds() {
		net.claim(A, 1);
		net.claim(B, 2);
		net.claim(C, 4);
		assertEquals(3, net.nextFree(0, 1));
		assertEquals(3, net.nextFree(2, 1));
		assertEquals(5, net.nextFree(4, 1));
		assertEquals(3, net.nextFree(4, -1));
		assertEquals(0, net.nextFree(3, -1));
		assertEquals(0, net.nextFree(1, -1));
		assertEquals(0, net.nextFree(0, -1));
		assertThrows(IllegalArgumentException.class, () -> net.nextFree(1, 0));
	}

	@Test
	void zeroIsOffAndNeverTaken() {
		assertTrue(net.claim(A, 5));
		assertTrue(net.claim(A, 0));
		assertNull(net.satellite(0));
		assertNull(net.satellite(5));
		assertTrue(net.claim(B, 0));
		assertEquals(List.of(), net.satellitesReachable(A));
		assertFalse(net.claim(A, -1));
	}

	@Test
	void onlyReachableSatellitesAreListed() {
		net.claim(C, 1);
		net.claim(B, 7);
		net.claim(A, 3);
		net.join(STRANGER);
		net.claim(STRANGER, 2);
		assertEquals(List.of(1, 3, 7), net.satellitesReachable(A));
		assertEquals(List.of(2), net.satellitesReachable(STRANGER));
	}

	@Test
	void routedFacesAreTheFirstHops() {
		assertEquals(Set.of(MjSide.EAST), net.routedFaces(A));
		assertEquals(Set.of(MjSide.EAST, MjSide.WEST), net.routedFaces(B));
		net.publish(B, Map.of(A, new Link(MjSide.WEST, 2), C, new Link(MjSide.WEST, 5)));
		assertEquals(Set.of(MjSide.WEST), net.routedFaces(B));
		assertEquals(Set.of(), net.routedFaces(STRANGER));
	}
}
