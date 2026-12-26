package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.redpower.wiring.SignalWorld.Cell;
import com.goodoldtimes.redpower.wiring.WireMask;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Which device the processor finds. The oracle case redpower-bus runs the same search beside the original's. */
class RedbusSearchTest {
	private static final int DOWN = 0;
	private static final int WEST = 4;
	private static final int EAST = 5;
	private static final int MONITOR = 1;
	private static final int DISK = 2;
	private static final Cell PROCESSOR = new Cell(0, 0, 0);

	/** A processor at the origin, devices, and cables lying on the floor. */
	private static final class Bench implements BusWorld<Cell> {
		final Map<Cell, Integer> devices = new HashMap<>(Map.of(PROCESSOR, 0));
		final Map<Cell, Integer> straight = new HashMap<>();
		final Map<Cell, Integer> around = new HashMap<>();
		final List<Cell> visited = new ArrayList<>();

		Bench device(int x, int y, int z, int address) {
			devices.put(new Cell(x, y, z), address);
			return this;
		}

		/** A cable joined toward these directions. */
		Bench cable(int x, int y, int z, int... towards) {
			int joined = 0;
			for (int direction : towards) {
				joined |= 1 << WireMask.edge(DOWN, direction);
			}
			straight.put(new Cell(x, y, z), joined);
			return this;
		}

		/** A line of cables to the east of the processor, joined to it and to what is after the last one. */
		Bench line(int length) {
			for (int x = 1; x <= length; x++) {
				cable(x, 0, 0, WEST, EAST);
			}
			return this;
		}

		Optional<Cell> find(int address) {
			visited.clear();
			return RedbusSearch.find(this, PROCESSOR, address);
		}

		public Cell beside(Cell cell, int face) {
			return cell.at(face);
		}

		public int address(Cell cell) {
			visited.add(cell);
			return devices.getOrDefault(cell, NO_DEVICE);
		}

		public int joined(Cell cell) {
			return straight.getOrDefault(cell, 0);
		}

		public int joinedAround(Cell cell) {
			return around.getOrDefault(cell, 0);
		}
	}

	private static Optional<Cell> at(int x, int y, int z) {
		return Optional.of(new Cell(x, y, z));
	}

	@Test
	void aDeviceTouchingTheProcessorNeedsNoCable() {
		for (int face = 0; face < 6; face++) {
			Cell beside = PROCESSOR.at(face);
			Bench bench = new Bench().device(beside.x(), beside.y(), beside.z(), MONITOR);
			assertEquals(Optional.of(beside), bench.find(MONITOR), "face " + face);
		}
	}

	@Test
	void aDeviceAnswersThroughThreeCables() {
		assertEquals(at(4, 0, 0), new Bench().line(3).device(4, 0, 0, MONITOR).find(MONITOR));
	}

	@Test
	void aCableNotJoinedLeadsNowhere() {
		assertEquals(Optional.empty(), new Bench().line(1).cable(2, 0, 0, WEST).device(3, 0, 0, MONITOR).find(MONITOR));
	}

	@Test
	void aCableTurnsAroundACorner() {
		Bench bench = new Bench().cable(1, 0, 0, WEST).device(2, -1, 0, MONITOR);
		assertEquals(Optional.empty(), bench.find(MONITOR));
		bench.around.put(new Cell(1, 0, 0), 1 << WireMask.edge(DOWN, EAST));
		assertEquals(at(2, -1, 0), bench.find(MONITOR));
	}

	@Test
	void aDeviceIsNoWayThrough() {
		assertEquals(Optional.empty(), new Bench().device(1, 0, 0, MONITOR).device(2, 0, 0, DISK).find(DISK));
	}

	/** The original's answer for these pairs: the last line of the case redpower-bus. */
	@Test
	void ofTwoDevicesAsNearTheLowerFaceWins() {
		for (int first = 0; first < 6; first++) {
			for (int second = first + 1; second < 6; second++) {
				Cell a = PROCESSOR.at(first);
				Cell b = PROCESSOR.at(second);
				Bench bench = new Bench().device(b.x(), b.y(), b.z(), DISK).device(a.x(), a.y(), a.z(), DISK);
				assertEquals(Optional.of(a), bench.find(DISK), first + " and " + second);
			}
		}
	}

	@Test
	void theNearerOfTwoDevicesWins() {
		assertEquals(at(-1, 0, 0), new Bench().line(2).device(3, 0, 0, DISK).device(-1, 0, 0, DISK).find(DISK));
	}

	@Test
	void theProcessorFindsItselfOnlyThroughAWire() {
		assertEquals(Optional.empty(), new Bench().find(0));
		assertEquals(Optional.of(PROCESSOR), new Bench().line(1).find(0));
	}

	@Test
	void aLoopOfCableEnds() {
		Bench loop = new Bench().cable(1, 0, 0, WEST, EAST, 3).cable(2, 0, 0, WEST, 3).cable(2, 0, 1, WEST, 2).cable(1, 0, 1, EAST, 2);
		assertEquals(Optional.empty(), loop.find(MONITOR));
		assertEquals(loop.visited.stream().distinct().toList(), loop.visited);
		assertEquals(at(3, 0, 1), loop.cable(2, 0, 1, WEST, 2, EAST).device(3, 0, 1, MONITOR).find(MONITOR));
	}

	@Test
	void anAddressNobodyHasIsNotFound() {
		assertEquals(Optional.empty(), new Bench().line(3).device(4, 0, 0, MONITOR).find(200));
	}

	@Test
	void aLongLineIsSearchedToItsEnd() {
		int cables = 200;
		Bench bench = new Bench().line(cables).device(cables + 1, 0, 0, MONITOR);
		assertEquals(at(cables + 1, 0, 0), bench.find(MONITOR));
		System.out.println("cells visited for a line of " + cables + " cables: " + bench.visited.size());
		// The six beside the processor, the processor, the other cables and the device.
		assertEquals(6 + 1 + cables - 1 + 1, bench.visited.size());
	}
}
