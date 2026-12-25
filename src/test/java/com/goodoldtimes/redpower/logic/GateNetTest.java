package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.ALL;
import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.SignalWorld.Cell;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The gates that carry signal, on a floor of wires and levers under the real engine. Every gate lies on the floor turned
 * as placed: FRONT is east, RIGHT south, BACK west, LEFT north. Beside the original: oracle case redpower-gates.
 */
class GateNetTest {
	private static final int DOWN = 0;
	private static final int COLOUR = 3;

	private static Cell cell(int x, int z) {
		return new Cell(x, 1, z);
	}

	private static final class World implements SignalWorld {
		final Map<Cell, SignalNode> nodes = new LinkedHashMap<>();
		final Set<Cell> levers = new HashSet<>();
		/** Blocks under the floor that something else powers strongly. */
		final Set<Cell> poweredBlocks = new HashSet<>();
		long now = 1000;

		@Override
		public SignalNode node(Cell cell) {
			return nodes.get(cell);
		}

		@Override
		public int outside(Cell cell, int place) {
			Cell beside = cell.at(WireMask.towards(place));
			boolean support = place >= WireMask.CENTRES && poweredBlocks.contains(beside);
			return levers.contains(beside) || support ? SignalEngine.FULL : 0;
		}

		@Override
		public boolean cornerOpen(Cell cell, int face, int towards) {
			return false;
		}

		@Override
		public void changed(Cell cell) {
		}

		@Override
		public void settleDust(Cell cell) {
		}

		Wire wire(int x, int z, WireKind kind) {
			Wire wire = new Wire(kind);
			nodes.put(cell(x, z), wire);
			return wire;
		}

		Wire red(int x, int z) {
			return wire(x, z, WireKind.RED_ALLOY);
		}

		Gate gate(int x, int z, GateKind kind) {
			boolean carries = kind.family() == GateKind.Family.ARRAY || kind.family() == GateKind.Family.BUS;
			Gate gate = carries ? new WireGate(this, cell(x, z), kind) : new Gate(this, cell(x, z), kind);
			nodes.put(gate.cell, gate);
			return gate;
		}

		void lever(int x, int z, boolean on) {
			if (on) {
				levers.add(cell(x, z));
			} else {
				levers.remove(cell(x, z));
			}
			for (int side = 0; side < 6; side++) {
				tell(cell(x, z).at(side));
			}
		}

		/** What the game does when something changes beside a cell. */
		void tell(Cell cell) {
			SignalNode node = nodes.get(cell);
			if (node instanceof SignalNode.Wire) {
				SignalEngine.changed(this, cell);
			}
			if (node != null) {
				node.inputChanged();
			}
		}

		World start() {
			List.copyOf(nodes.keySet()).forEach(this::tell);
			return this;
		}

		void run(int ticks) {
			for (int i = 0; i < ticks; i++) {
				now++;
				for (SignalNode node : List.copyOf(nodes.values())) {
					if (node instanceof Gate gate) {
						gate.machine.tick();
					}
				}
			}
		}
	}

	/** Red alloy, or insulated or bundled of one colour, on the floor. */
	private static final class Wire implements SignalNode.Wire {
		final WireKind kind;
		final int[] strengths = new int[17];

		Wire(WireKind kind) {
			this.kind = kind;
		}

		int strength() {
			return kind == WireKind.CABLE ? strengths[COLOUR + 1] : strengths[0];
		}

		@Override
		public WireKind kind() {
			return kind;
		}

		@Override
		public int offered() {
			return WireMask.offered(kind, 1, false, 0, 0, 0);
		}

		@Override
		public int connectClass(int face) {
			return WireClass.of(kind, kind == WireKind.INSULATED ? COLOUR : -1);
		}

		@Override
		public int cornerMode() {
			return 1;
		}

		@Override
		public int powering(int channel) {
			return 0;
		}

		@Override
		public void inputChanged() {
		}

		@Override
		public int[] nets() {
			return new int[] {offered()};
		}

		private int slot(int channel) {
			if ((kind.channels(kind == WireKind.INSULATED ? COLOUR : -1) >> channel & 1) == 0) {
				return -1;
			}
			return kind == WireKind.CABLE ? channel : 0;
		}

		@Override
		public int strength(int net, int channel) {
			return slot(channel) < 0 ? -1 : strengths[slot(channel)];
		}

		@Override
		public void strength(int net, int channel, int value) {
			strengths[slot(channel)] = value;
		}
	}

	private static class Gate implements SignalNode, GatePort {
		final World world;
		final Cell cell;
		final GateKind kind;
		GateMachine machine;

		Gate(World world, Cell cell, GateKind kind) {
			this.world = world;
			this.cell = cell;
			this.kind = kind;
			machine = new GateMachine(kind, this);
		}

		static int places(int locals) {
			return FaceFrame.places(DOWN, 0, locals);
		}

		/** Forgets everything but what is saved. */
		void reload() {
			GateState state = machine.state();
			machine = new GateMachine(kind, this);
			machine.state(state);
		}

		@Override
		public int offered() {
			int offered = 0;
			for (int local = RIGHT; local <= FRONT; local <<= 1) {
				offered |= machine.sideClass(local) < 0 ? 0 : places(local);
			}
			return offered;
		}

		@Override
		public int connectClass(int face) {
			for (int local = RIGHT; local <= FRONT; local <<= 1) {
				if (FaceFrame.worldFace(DOWN, 0, local) == face) {
					return machine.sideClass(local);
				}
			}
			return -1;
		}

		@Override
		public int cornerMode() {
			return 0;
		}

		@Override
		public int powering(int channel) {
			return places(machine.powering(channel));
		}

		@Override
		public void inputChanged() {
			machine.inputChanged();
		}

		@Override
		public int input(int locals, int channel) {
			int lit = 0;
			for (int local = RIGHT; local <= FRONT; local <<= 1) {
				if ((locals & local) != 0 && SignalEngine.powered(world, cell, places(local), channel) > 0) {
					lit |= local;
				}
			}
			return lit;
		}

		@Override
		public void outputsChanged() {
			SignalEngine.changed(world, cell);
		}

		@Override
		public void stateChanged() {
		}

		@Override
		public long now() {
			return world.now;
		}

		@Override
		public long dayTime() {
			return world.now;
		}

		@Override
		public int random(int bound) {
			return 0;
		}

		@Override
		public int light() {
			return 0;
		}
	}

	private static final class WireGate extends Gate implements SignalNode.Wire {
		WireGate(World world, Cell cell, GateKind kind) {
			super(world, cell, kind);
		}

		@Override
		public WireKind kind() {
			return machine.wireKind();
		}

		@Override
		public int[] nets() {
			int[] nets = machine.nets();
			for (int net = 0; net < nets.length; net++) {
				nets[net] = places(nets[net]);
			}
			return nets;
		}

		@Override
		public int strength(int net, int channel) {
			return machine.strength(net, channel);
		}

		@Override
		public void strength(int net, int channel, int value) {
			machine.strength(net, channel, value);
		}
	}

	@Test
	void twoLinesCrossANullCellWithoutTouching() {
		World world = new World();
		world.gate(0, 0, GateKind.NULL_CELL);
		Wire west = world.red(-1, 0);
		Wire east = world.red(1, 0);
		Wire north = world.red(0, -1);
		Wire south = world.red(0, 1);
		world.start();
		world.lever(-2, 0, true);
		assertEquals(List.of(255, 253, 0, 0), List.of(west.strength(), east.strength(), north.strength(), south.strength()));
		world.lever(0, -2, true);
		assertEquals(List.of(255, 253, 255, 253), List.of(west.strength(), east.strength(), north.strength(), south.strength()));
		world.lever(-2, 0, false);
		assertEquals(List.of(0, 0, 255, 253), List.of(west.strength(), east.strength(), north.strength(), south.strength()));
	}

	@Test
	void aLeverBesideANullCellPutsItsNetAt255() {
		World world = new World();
		Gate cell = world.gate(0, 0, GateKind.NULL_CELL);
		Wire front = world.red(1, 0);
		world.start();
		world.lever(-1, 0, true);
		assertEquals(255, cell.machine.strength(0, 0));
		assertEquals(0, cell.machine.strength(1, 0));
		assertEquals(254, front.strength());
		assertEquals(FRONT | BACK, cell.machine.outputs());
	}

	@Test
	void anArrayNetNeverReadsTheBlockItLiesOn() {
		World world = new World();
		Gate cell = world.gate(0, 0, GateKind.NULL_CELL);
		Wire red = world.red(5, 0);
		world.poweredBlocks.add(new Cell(0, 0, 0));
		world.poweredBlocks.add(new Cell(5, 0, 0));
		world.start();
		assertEquals(255, red.strength(), "a red alloy wire does");
		assertEquals(0, cell.machine.strength(0, 0));
		assertEquals(0, cell.machine.strength(1, 0));
	}

	@Test
	void anInvertCellFeedsItsOtherLineTwoTicksAfterTheFirstGoesDark() {
		World world = new World();
		Gate cell = world.gate(0, 0, GateKind.INVERT_CELL);
		Wire south = world.red(0, 1);
		world.red(-1, 0);
		world.start();
		world.run(1);
		assertEquals(0, south.strength());
		world.run(1);
		assertEquals(255, cell.machine.strength(1, 0));
		assertEquals(254, south.strength());
		assertEquals(RIGHT | LEFT, cell.machine.powering(0));
		world.lever(-2, 0, true);
		world.run(1);
		assertEquals(254, south.strength());
		world.run(1);
		assertEquals(0, south.strength());
	}

	@Test
	void aNonInvertCellFeedsItsOtherLineWhileTheFirstIsLit() {
		World world = new World();
		world.gate(0, 0, GateKind.NON_INVERT_CELL);
		Wire south = world.red(0, 1);
		world.start();
		world.run(5);
		assertEquals(0, south.strength());
		world.lever(-1, 0, true);
		world.run(2);
		assertEquals(254, south.strength());
	}

	@Test
	void aRowOfInvertCellsOnOneLineEachFeedsItsOwnCrossingLine() {
		World world = new World();
		for (int x = 0; x < 4; x++) {
			world.gate(x, 0, GateKind.INVERT_CELL);
			world.red(x, 1);
		}
		world.start();
		world.run(2);
		for (int x = 0; x < 4; x++) {
			assertEquals(254, ((Wire) world.node(cell(x, 1))).strength());
		}
		world.lever(-1, 0, true);
		world.run(2);
		for (int x = 0; x < 4; x++) {
			assertEquals(0, ((Wire) world.node(cell(x, 1))).strength());
			assertEquals(255 - x, ((Gate) world.node(cell(x, 0))).machine.strength(0, 0));
		}
	}

	@Test
	void anArrayCellThatIsOnHasThePoweredFlag() {
		World world = new World();
		Gate invert = world.gate(0, 0, GateKind.INVERT_CELL);
		Gate same = world.gate(0, 5, GateKind.NON_INVERT_CELL);
		Gate none = world.gate(0, 10, GateKind.NULL_CELL);
		world.start();
		world.run(4);
		assertTrue(invert.machine.state().is(GateState.POWERED));
		assertFalse(same.machine.state().is(GateState.POWERED));
		world.lever(-1, 0, true);
		world.lever(-1, 5, true);
		world.lever(-1, 10, true);
		world.run(4);
		assertFalse(invert.machine.state().is(GateState.POWERED));
		assertTrue(same.machine.state().is(GateState.POWERED));
		assertFalse(none.machine.state().is(GateState.POWERED));
	}

	@Test
	void anArrayCellSavesBothStrengths() {
		World world = new World();
		Gate cell = world.gate(0, 0, GateKind.NON_INVERT_CELL);
		world.red(-1, 0);
		world.start();
		world.lever(-2, 0, true);
		world.run(3);
		assertArrayEquals(new int[] {254, 255}, cell.machine.state().strengths());
		cell.reload();
		assertEquals(254, cell.machine.strength(0, 0));
		assertEquals(255, cell.machine.strength(1, 0));
		assertEquals(ALL, cell.machine.outputs());
		assertEquals(RIGHT | LEFT, cell.machine.powering(0));
	}

	@Test
	void aPlainGateIsNoWire() {
		World world = new World();
		Gate not = world.gate(0, 0, GateKind.NOT);
		Wire front = world.red(1, 0);
		world.start();
		world.run(2);
		assertNull(not.machine.wireKind());
		assertEquals(0, not.machine.nets().length);
		assertEquals(-1, not.machine.strength(0, 0));
		assertEquals(RIGHT | LEFT | FRONT, not.machine.powering(0));
		assertEquals(0, not.machine.powering(COLOUR + 1));
		assertEquals(255, front.strength());
	}

	@Test
	void theMachineOfAnArrayCellIsAnArray() {
		World world = new World();
		Gate cell = world.gate(0, 0, GateKind.NULL_CELL);
		assertEquals(WireKind.ARRAY, cell.machine.wireKind());
		assertArrayEquals(new int[] {FRONT | BACK, RIGHT | LEFT}, cell.machine.nets());
		assertEquals(-1, cell.machine.strength(0, 1));
		assertEquals(WireClass.REDSTONE, cell.machine.sideClass(LEFT));
	}

	/** The transceiver between two cables, each with a lever at its far end, and a lever beside each of its inputs. */
	private static final class BusLine {
		final World world = new World();
		final Gate transceiver = world.gate(0, 0, GateKind.BUS_TRANSCEIVER);
		final Wire front = world.wire(1, 0, WireKind.CABLE);
		final Wire back = world.wire(-1, 0, WireKind.CABLE);

		BusLine() {
			world.wire(2, 0, WireKind.INSULATED);
			world.wire(-2, 0, WireKind.INSULATED);
			world.start();
		}

		void onFront(boolean on) {
			world.lever(3, 0, on);
		}

		void onBack(boolean on) {
			world.lever(-3, 0, on);
		}

		void right(boolean on) {
			world.lever(0, 1, on);
		}

		void left(boolean on) {
			world.lever(0, -1, on);
		}

		List<Integer> strengths() {
			return List.of(back.strength(), front.strength());
		}
	}

	@Test
	void theCableBesideATransceiverGets254() {
		BusLine line = new BusLine();
		line.onBack(true);
		line.world.run(4);
		assertEquals(List.of(254, 0), line.strengths(), "neither input lit: nothing passes");
		line.right(true);
		line.world.run(4);
		assertEquals(List.of(254, 254), line.strengths());
		assertEquals(255, line.transceiver.machine.strength(0, COLOUR + 1));
		assertEquals(FRONT, line.transceiver.machine.powering(COLOUR + 1));
		assertEquals(0, line.transceiver.machine.powering(COLOUR));
		assertEquals(0, line.transceiver.machine.powering(0));
		line.right(false);
		line.world.run(4);
		assertEquals(List.of(254, 0), line.strengths());
	}

	@Test
	void eachInputOfTheTransceiverLetsOneWayThrough() {
		for (int config = 0; config < 2; config++) {
			BusLine line = new BusLine();
			line.transceiver.machine.config(config);
			line.onFront(true);
			line.right(true);
			line.world.run(8);
			assertEquals(List.of(config == 0 ? 0 : 254, 254), line.strengths());
			line.right(false);
			line.left(true);
			line.world.run(8);
			assertEquals(List.of(config == 0 ? 254 : 0, 254), line.strengths());
		}
	}

	@Test
	void aSignalKeepsItselfInATransceiverWithBothInputsLit() {
		BusLine line = selfKept();
		line.world.run(50);
		assertEquals(List.of(254, 254), line.strengths());
		line.left(false);
		line.world.run(8);
		assertEquals(List.of(0, 0), line.strengths());
	}

	/** As the original: a cable already lit is read in the first tick, not when the transceiver is placed; then 2 ticks. */
	@Test
	void aTransceiverPlacedBesideALitCableFeedsAfterFourTicks() {
		World world = new World();
		world.wire(-1, 0, WireKind.CABLE);
		world.wire(-2, 0, WireKind.INSULATED);
		world.start();
		world.lever(-3, 0, true);
		world.lever(0, 1, true);
		GateMachine machine = world.gate(0, 0, GateKind.BUS_TRANSCEIVER).machine;
		world.start();
		world.run(3);
		assertEquals(0, machine.powering(COLOUR + 1));
		world.run(1);
		assertEquals(FRONT, machine.powering(COLOUR + 1));
	}

	/** What it fed is no cable beside it: only a cable that is still lit when it stops feeding asks for one more tick. */
	@Test
	void aTransceiverThatFedNothingRestsWhenItStops() {
		World world = new World();
		GateMachine machine = world.gate(0, 0, GateKind.BUS_TRANSCEIVER).machine;
		world.wire(1, 0, WireKind.INSULATED);
		world.start();
		world.lever(2, 0, true);
		world.lever(0, -1, true);
		world.run(8);
		assertEquals(BACK, machine.powering(COLOUR + 1));
		world.lever(2, 0, false);
		world.lever(0, -1, false);
		world.run(2);
		assertEquals(0, machine.powering(COLOUR + 1));
		assertEquals(GateState.NO_TICK, machine.state().tickAt());
	}

	@Test
	void aSelfKeptSignalSurvivesSaveAndLoad() {
		BusLine line = selfKept();
		line.transceiver.reload();
		assertEquals(FRONT | BACK, line.transceiver.machine.powering(COLOUR + 1));
		assertEquals(255, line.transceiver.machine.strength(1, COLOUR + 1));
		line.world.start().run(50);
		assertEquals(List.of(254, 254), line.strengths());
	}

	private static BusLine selfKept() {
		BusLine line = new BusLine();
		line.right(true);
		line.left(true);
		line.onBack(true);
		line.world.run(8);
		line.onBack(false);
		line.world.run(8);
		assertEquals(List.of(254, 254), line.strengths());
		return line;
	}

	@Test
	void theEndsOfATransceiverJoinCablesAndItsSidesRedstone() {
		GateMachine machine = new World().gate(0, 0, GateKind.BUS_TRANSCEIVER).machine;
		assertEquals(WireKind.BUS, machine.wireKind());
		assertArrayEquals(new int[] {FRONT, BACK}, machine.nets());
		assertEquals(List.of(WireClass.REDSTONE, WireClass.CABLE, WireClass.REDSTONE, WireClass.CABLE),
				List.of(machine.sideClass(RIGHT), machine.sideClass(BACK), machine.sideClass(LEFT), machine.sideClass(FRONT)));
		assertEquals(-1, machine.strength(0, 0));
		assertEquals(-1, machine.strength(1, 17));
		assertEquals(0, machine.strength(1, 16));
	}
}
