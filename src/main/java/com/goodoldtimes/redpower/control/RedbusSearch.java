package com.goodoldtimes.redpower.control;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import com.goodoldtimes.redpower.wiring.WireMask;

/**
 * Finds the device that answers an address of the computer's bus: outwards from the processor, first through all of its
 * six faces and then along the wires. No limit of distance. No Minecraft class.
 */
public final class RedbusSearch<P> {
	private static final int EVERY_FACE = WireMask.ALL_CENTRES;
	private static final int FACES = 6;

	private final BusWorld<P> world;
	private final Set<P> met = new HashSet<>();
	private final Deque<P> waiting = new ArrayDeque<>();

	private RedbusSearch(BusWorld<P> world) {
		this.world = world;
	}

	/**
	 * The cell of the first device met with that address. The origin counts only when a wire leads back to it.
	 *
	 * @param address 0-255
	 */
	public static <P> Optional<P> find(BusWorld<P> world, P origin, int address) {
		RedbusSearch<P> search = new RedbusSearch<>(world);
		search.reach(origin, EVERY_FACE, 0);
		return search.first(address);
	}

	private Optional<P> first(int address) {
		while (!waiting.isEmpty()) {
			P cell = waiting.removeFirst();
			if (world.address(cell) == address) {
				return Optional.of(cell);
			}
			reach(cell, world.joined(cell), world.joinedAround(cell));
		}
		return Optional.empty();
	}

	/** The order decides between two devices of one address: straight by face, then the corners by edge. */
	private void reach(P cell, int straight, int around) {
		for (int face = 0; face < FACES; face++) {
			if ((straight & WireMask.toward(face)) != 0) {
				meet(world.beside(cell, face));
			}
		}
		for (int edge = 0; edge < WireMask.CENTRES; edge++) {
			if ((around >> edge & 1) != 0) {
				meet(world.beside(world.beside(cell, WireMask.towards(edge)), edge / 4));
			}
		}
	}

	private void meet(P cell) {
		if (met.add(cell)) {
			waiting.addLast(cell);
		}
	}
}
