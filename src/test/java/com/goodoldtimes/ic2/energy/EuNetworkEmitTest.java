package com.goodoldtimes.ic2.energy;

import static com.goodoldtimes.ic2.energy.EuFakes.at;
import static com.goodoldtimes.ic2.energy.EuFakes.line;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.ic2.energy.EuFakes.Grid;
import com.goodoldtimes.ic2.energy.EuFakes.Shocks;
import com.goodoldtimes.ic2.energy.EuFakes.Sink;
import com.goodoldtimes.ic2.energy.EuFakes.Source;

/** Path discovery and the sharing of a packet, on a map of fake nodes. */
class EuNetworkEmitTest {
	private final Grid grid = new Grid();
	private final EuNetwork network = new EuNetwork(grid, new Shocks());

	/**
	 * The loss is added cable by cable in double: ten cables of 0.2 give 1.9999999999999998, so
	 * one EU is lost and not two.
	 */
	@ParameterizedTest
	@CsvSource({"4, 32", "5, 31", "10, 31", "11, 30", "64, 20", "160, 1"})
	void aLineOfCopperCableDeliversThePacketLessTheFlooredLoss(int cables, int delivered) {
		grid.put(at(0), new Source(32));
		line(grid, CableType.COPPER_CABLE, cables);
		Sink sink = grid.put(at(cables + 1), new Sink());

		assertEquals(0, network.emit(at(0), 32));
		assertEquals(List.of(delivered), sink.received);
		assertEquals(List.of(EuSide.WEST), sink.faces);
	}

	@Test
	void aForkSharesByInverseLoss() {
		grid.put(at(0), new Source(32, EuSide.EAST));
		line(grid, CableType.COPPER_CABLE, 10);
		Sink near = grid.put(new EuPos(4, 0, -1), new Sink());
		Sink far = grid.put(at(11), new Sink());

		assertEquals(1, network.emit(at(0), 32));
		assertEquals(List.of(22), near.received);
		assertEquals(List.of(8), far.received);
		assertEquals(List.of(EuSide.SOUTH), near.faces);
	}

	@Test
	void aSinkThatDoesNotDemandGetsNothing() {
		grid.put(at(0), new Source(32, EuSide.EAST));
		line(grid, CableType.COPPER_CABLE, 10);
		Sink near = grid.put(new EuPos(4, 0, -1), new Sink());
		Sink far = grid.put(at(11), new Sink());
		near.demands = false;

		assertEquals(0, network.emit(at(0), 32));
		assertEquals(List.of(), near.received);
		assertEquals(List.of(31), far.received);
	}

	@Test
	void aPathWhoseLossReachesTheOutputIsNeverWalked() {
		grid.put(at(0), new Source(32));
		line(grid, CableType.COPPER_CABLE, 200);
		Sink sink = grid.put(at(201), new Sink());

		assertEquals(32, network.emit(at(0), 32));
		assertEquals(List.of(), sink.received);
	}

	@Test
	void aSourceTouchingTheSinkLosesNothing() {
		grid.put(at(0), new Source(32));
		Sink sink = grid.put(at(1), new Sink());

		assertEquals(0, network.emit(at(0), 32));
		assertEquals(List.of(32), sink.received);
	}

	@Test
	void aFaceTheSourceDoesNotEmitToIsNeverUsed() {
		grid.put(at(0), new Source(32, EuSide.EAST));
		Sink behind = grid.put(at(-1), new Sink());
		Sink above = grid.put(new EuPos(0, 1, 0), new Sink());

		assertEquals(32, network.emit(at(0), 32));
		assertEquals(List.of(), behind.received);
		assertEquals(List.of(), above.received);
	}

	@Test
	void aPacketOfOneServesOnlyTheFirstDiscoveredSink() {
		grid.put(at(0), new Source(32));
		Sink below = grid.put(new EuPos(0, -1, 0), new Sink());
		Sink above = grid.put(new EuPos(0, 1, 0), new Sink());

		assertEquals(0, network.emit(at(0), 1));
		assertEquals(List.of(1), below.received);
		assertEquals(List.of(), above.received);
	}

	@Test
	void whatTheSinkReturnsStaysWithTheSource() {
		grid.put(at(0), new Source(32));
		Sink sink = grid.put(at(1), new Sink());
		sink.remainder = 12;

		assertEquals(12, network.emit(at(0), 32));
	}

	@Test
	void noSourceThereKeepsTheWholePacket() {
		grid.put(at(0), new Sink());

		assertEquals(32, network.emit(at(0), 32));
		assertEquals(32, network.emit(at(5), 32));
	}
}
