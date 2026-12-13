package com.goodoldtimes.buildcraft.gate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Wire signal along a row of pipes; expected strengths stepped from the original's statements. */
class WireSignalTest {
	/** A pipe in a row: its wires and its two neighbours. */
	private static final class Pipe implements WireSignal.Host {
		final Set<WireColor> wires;
		final List<Pipe> next = new ArrayList<>();
		final WireSignal signal = new WireSignal(this);
		final List<WireColor> changes = new ArrayList<>();

		Pipe(Set<WireColor> wires) {
			this.wires = wires;
		}

		@Override
		public boolean wired(WireColor color) {
			return wires.contains(color);
		}

		@Override
		public List<WireSignal> wiredNeighbours(WireColor color) {
			return next.stream().filter(p -> p.wired(color)).map(p -> p.signal).toList();
		}

		@Override
		public List<WireSignal> neighbours() {
			return next.stream().map(p -> p.signal).toList();
		}

		@Override
		public void signalChanged(WireColor color) {
			changes.add(color);
		}
	}

	private static List<Pipe> row(Set<?>... wires) {
		List<Pipe> pipes = new ArrayList<>();
		for (Set<?> w : wires) {
			EnumSet<WireColor> set = EnumSet.noneOf(WireColor.class);
			w.forEach(c -> set.add((WireColor) c));
			pipes.add(new Pipe(set));
		}
		for (int i = 0; i + 1 < pipes.size(); i++) {
			pipes.get(i).next.add(pipes.get(i + 1));
			pipes.get(i + 1).next.add(pipes.get(i));
		}
		return pipes;
	}

	/** Ticks every pipe in order until none has an update pending; returns the ticks taken. */
	private static int settle(List<Pipe> pipes) {
		for (int tick = 1; tick <= 100; tick++) {
			if (pipes.stream().noneMatch(p -> p.signal.scheduled())) {
				return tick - 1;
			}
			pipes.forEach(p -> p.signal.tick());
		}
		throw new AssertionError("signal never settled");
	}

	private static List<Integer> strengths(List<Pipe> pipes, WireColor color) {
		return pipes.stream().map(p -> p.signal.strength(color)).toList();
	}

	private static void broadcast(Pipe pipe, WireColor color, boolean on) {
		pipe.signal.setBroadcast(color, on);
		pipe.signal.update();
	}

	@Test
	void eachHopLosesOne() {
		List<Pipe> pipes = row(Set.of(WireColor.RED), Set.of(WireColor.RED), Set.of(WireColor.RED));
		broadcast(pipes.get(0), WireColor.RED, true);
		settle(pipes);
		assertEquals(List.of(255, 254, 253), strengths(pipes, WireColor.RED));
		assertTrue(pipes.get(2).signal.active(WireColor.RED));
		assertEquals(List.of(0, 0, 0), strengths(pipes, WireColor.BLUE));
		assertEquals(List.of(WireColor.RED), pipes.get(2).changes);
	}

	@Test
	void stoppingTheBroadcastEmptiesTheLine() {
		List<Pipe> pipes = row(Set.of(WireColor.RED), Set.of(WireColor.RED), Set.of(WireColor.RED));
		broadcast(pipes.get(0), WireColor.RED, true);
		settle(pipes);
		broadcast(pipes.get(0), WireColor.RED, false);
		assertEquals(List.of(0, 254, 253), strengths(pipes, WireColor.RED));
		settle(pipes);
		assertEquals(List.of(0, 0, 0), strengths(pipes, WireColor.RED));
		assertFalse(pipes.get(2).signal.active(WireColor.RED));
		assertEquals(List.of(WireColor.RED, WireColor.RED), pipes.get(2).changes);
	}

	@Test
	void aPipeWithoutTheWireBreaksTheLine() {
		List<Pipe> pipes = row(Set.of(WireColor.RED), Set.of(WireColor.BLUE), Set.of(WireColor.RED));
		broadcast(pipes.get(0), WireColor.RED, true);
		settle(pipes);
		assertEquals(List.of(255, 0, 0), strengths(pipes, WireColor.RED));
	}

	@Test
	void coloursAreIndependent() {
		List<Pipe> pipes = row(Set.of(WireColor.RED, WireColor.YELLOW), Set.of(WireColor.RED, WireColor.YELLOW));
		broadcast(pipes.get(0), WireColor.YELLOW, true);
		broadcast(pipes.get(1), WireColor.RED, true);
		// Two broadcasting neighbours hand each other the same strength every tick, so the pair
		// never stops asking for updates, as in the original; the strengths still hold.
		for (int tick = 0; tick < 10; tick++) {
			pipes.forEach(p -> p.signal.tick());
			assertEquals(List.of(255, 254), strengths(pipes, WireColor.YELLOW));
			assertEquals(List.of(254, 255), strengths(pipes, WireColor.RED));
		}
		assertTrue(pipes.get(0).signal.scheduled());
	}

	@Test
	void aStrongerSourceWins() {
		List<Pipe> pipes = row(Set.of(WireColor.GREEN), Set.of(WireColor.GREEN), Set.of(WireColor.GREEN),
				Set.of(WireColor.GREEN));
		broadcast(pipes.get(0), WireColor.GREEN, true);
		settle(pipes);
		broadcast(pipes.get(3), WireColor.GREEN, true);
		settle(pipes);
		assertEquals(List.of(255, 254, 254, 255), strengths(pipes, WireColor.GREEN));
	}

	@Test
	void anUnwiredPipeNeverHoldsASignal() {
		List<Pipe> pipes = row(Set.of());
		broadcast(pipes.get(0), WireColor.RED, true);
		assertTrue(pipes.get(0).signal.broadcasting(WireColor.RED));
		assertEquals(0, pipes.get(0).signal.strength(WireColor.RED));
	}

	@Test
	void setBroadcastReportsAChange() {
		WireSignal signal = row(Set.of(WireColor.RED)).get(0).signal;
		assertTrue(signal.setBroadcast(WireColor.RED, true));
		assertFalse(signal.setBroadcast(WireColor.RED, true));
		assertTrue(signal.setBroadcast(WireColor.RED, false));
	}
}
