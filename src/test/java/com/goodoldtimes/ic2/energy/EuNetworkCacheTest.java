package com.goodoldtimes.ic2.energy;

import static com.goodoldtimes.ic2.energy.EuFakes.at;
import static com.goodoldtimes.ic2.energy.EuFakes.line;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.energy.EuFakes.Grid;
import com.goodoldtimes.ic2.energy.EuFakes.Shocks;
import com.goodoldtimes.ic2.energy.EuFakes.Sink;
import com.goodoldtimes.ic2.energy.EuFakes.Source;

/** The paths kept per source, what invalidates them, and the conducted totals. */
class EuNetworkCacheTest {
	private final Grid grid = new Grid();
	private final EuNetwork network = new EuNetwork(grid, new Shocks());

	@Test
	void aSinkAddedLaterIsReachedOnlyAfterNodeAdded() {
		grid.put(at(0), new Source(32, EuSide.EAST));
		line(grid, CableType.COPPER_CABLE, 2);
		grid.put(at(3), new Sink());
		network.emit(at(0), 32);

		EuPos beside = new EuPos(2, 0, 1);
		Sink late = grid.put(beside, new Sink());
		network.emit(at(0), 32);
		assertEquals(List.of(), late.received);

		network.nodeAdded(beside);
		network.emit(at(0), 32);
		assertEquals(1, late.received.size());
		assertEquals(2, network.discoveries());
	}

	@Test
	void aNodeAddedFarAwayKeepsTheCache() {
		grid.put(at(0), new Source(32));
		grid.put(at(1), new Sink());
		network.emit(at(0), 32);

		network.nodeAdded(at(10));
		network.emit(at(0), 32);
		assertEquals(1, network.discoveries());
	}

	@Test
	void aRemovedConductorCountsUntilNodeRemoved() {
		grid.put(at(0), new Source(32));
		line(grid, CableType.COPPER_CABLE, 3);
		Sink sink = grid.put(at(4), new Sink());
		network.emit(at(0), 32);

		grid.nodes.remove(at(2));
		assertEquals(0, network.emit(at(0), 32));
		assertEquals(List.of(32, 32), sink.received);
		assertEquals(1, network.discoveries());

		network.nodeRemoved(at(2));
		assertEquals(32, network.emit(at(0), 32));
		assertEquals(2, network.discoveries());
		assertEquals(2, sink.received.size());
	}

	@Test
	void aRemovedSinkLosesOnlyItsPath() {
		grid.put(at(0), new Source(32));
		Sink below = grid.put(new EuPos(0, -1, 0), new Sink());
		Sink above = grid.put(new EuPos(0, 1, 0), new Sink());
		network.emit(at(0), 32);

		network.nodeRemoved(new EuPos(0, -1, 0));
		assertEquals(0, network.emit(at(0), 32));
		assertEquals(List.of(16), below.received);
		assertEquals(List.of(16, 32), above.received);
		assertEquals(1, network.discoveries());
	}

	@Test
	void aSinkMayLeaveTheNetworkWhileThePacketIsShared() {
		grid.put(at(0), new Source(32));
		EuPos belowPos = new EuPos(0, -1, 0);
		Sink below = grid.put(belowPos, new Sink());
		Sink above = grid.put(new EuPos(0, 1, 0), new Sink());
		below.onInject = () -> {
			grid.nodes.remove(belowPos);
			network.nodeRemoved(belowPos);
		};

		assertEquals(0, network.emit(at(0), 32));
		assertEquals(List.of(16), below.received);
		assertEquals(List.of(16), above.received);
		assertEquals(0, network.emit(at(0), 32));
		assertEquals(List.of(16, 32), above.received);
	}

	@Test
	void oneDiscoveryServesManyEmissions() {
		grid.put(at(0), new Source(32));
		line(grid, CableType.COPPER_CABLE, 64);
		grid.put(at(65), new Sink());

		for (int i = 0; i < 100; i++) {
			network.emit(at(0), 32);
		}
		assertEquals(1, network.discoveries());
	}

	@Test
	void theConductedTotalFollowsTheCacheOfItsSource() {
		grid.put(at(0), new Source(32));
		line(grid, CableType.COPPER_CABLE, 5);
		grid.put(at(6), new Sink());
		for (int i = 0; i < 3; i++) {
			network.emit(at(0), 32);
		}

		assertEquals(93, network.totalConducted(at(3)));
		assertEquals(93, network.totalConducted(at(6)));
		assertEquals(93, network.totalConducted(at(0)));
		assertEquals(0, network.totalConducted(at(20)));

		network.nodeRemoved(at(0));
		assertEquals(0, network.totalConducted(at(3)));
	}
}
