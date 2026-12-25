package com.goodoldtimes.redpower.wiring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.wiring.SignalWorld.Cell;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The signal of the wires in a world of maps. */
class SignalEngineTest {
	private static final int DOWN = 0;
	private static final int UP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;
	private static final int FLOOR = 1;
	private static final int FLOOR_EDGES = 0b1111;
	private static final int LEVER = 255;

	private static Cell cell(int x, int z) {
		return new Cell(x, 1, z);
	}

	/** Levers and dust by level, wires and devices by cell; everything else is air. */
	private static final class World implements SignalWorld {
		final Map<Cell, SignalNode> nodes = new HashMap<>();
		final Map<Cell, Integer> levels = new HashMap<>();
		final List<Dust> dust = new ArrayList<>();
		final List<Cell> fallen = new ArrayList<>();
		final Set<Cell> solid = new HashSet<>();
		/** Corner cells closed only to a wire lying on this face. */
		final Map<Cell, Integer> closedFrom = new HashMap<>();
		final List<Cell> changed = new ArrayList<>();
		final List<Integer> seen = new ArrayList<>();
		boolean sendsBack;
		/** What powered() answered on every place of the wires each time the engine read the game; null: not asked. */
		List<Integer> askedDuringFlood;
		List<Cell> later;
		int settled;
		long visits;

		@Override
		public SignalNode node(Cell cell) {
			visits++;
			return nodes.get(cell);
		}

		@Override
		public int outside(Cell cell, int place) {
			if (askedDuringFlood != null && SignalEngine.searching()) {
				nodes.keySet().forEach(wire -> askedDuringFlood.add(SignalEngine.powered(this, wire, -1, 0)));
			}
			if (place >= WireMask.CENTRES && !(nodes.get(cell) instanceof Line line && (line.faces >> place - WireMask.CENTRES & 1) != 0)) {
				return 0;
			}
			return levels.getOrDefault(cell.at(WireMask.towards(place)), 0);
		}

		@Override
		public boolean cornerOpen(Cell cell, int face, int towards) {
			return !nodes.containsKey(cell) && !levels.containsKey(cell) && !solid.contains(cell)
					&& closedFrom.getOrDefault(cell, -1) != face;
		}

		@Override
		public void changed(Cell cell) {
			assertFalse(SignalEngine.searching());
			changed.add(cell);
			seen.add(((SignalNode.Wire) nodes.get(cell)).strength(0, 0));
			if (later != null) {
				later.add(cell);
			} else if (sendsBack && ((SignalNode.Wire) nodes.get(cell)).kind().tellsAround()) {
				sendBack(cell);
			}
		}

		/** What the game does with a notice to the 63 positions: every wire there asks the engine again. */
		void sendBack(Cell cell) {
			for (int x = -3; x <= 3; x++) {
				for (int y = -3; y <= 3; y++) {
					for (int z = -3; z <= 3; z++) {
						Cell near = new Cell(cell.x() + x, cell.y() + y, cell.z() + z);
						if (Math.abs(x) + Math.abs(y) + Math.abs(z) <= 3 && nodes.containsKey(near)) {
							SignalEngine.changed(this, near);
						}
					}
				}
			}
		}

		@Override
		public void settleDust(Cell cell) {
			assertFalse(SignalEngine.searching());
			settled++;
			dust.forEach(this::compute);
		}

		void compute(Dust trail) {
			boolean lit = trail.ownSource || nodes.get(trail.wire) instanceof SignalNode.Wire wire && wire.strength(0, 0) > 0;
			if (levels.put(trail.cell, lit ? 15 : 0) instanceof Integer before && before > 0 && !lit) {
				fallen.add(trail.cell);
			}
		}

		@Override
		public List<Cell> besideFallenDust() {
			List<Cell> beside = new ArrayList<>();
			for (Cell cell : fallen) {
				for (int side = 0; side < 6; side++) {
					beside.add(cell.at(side));
				}
			}
			fallen.clear();
			return beside;
		}

		Line wire(Cell cell, WireKind kind, int colour) {
			Line line = new Line(kind, colour, FLOOR);
			nodes.put(cell, line);
			return line;
		}

		Line red(Cell cell) {
			return wire(cell, WireKind.RED_ALLOY, -1);
		}

		/** Puts a level in a cell and tells the wires beside it. */
		void level(Cell cell, int level) {
			levels.put(cell, level);
			for (int side = 0; side < 6; side++) {
				if (nodes.containsKey(cell.at(side))) {
					SignalEngine.changed(this, cell.at(side));
				}
			}
		}

		int strength(Cell cell, int channel) {
			return ((SignalNode.Wire) nodes.get(cell)).strength(0, channel);
		}
	}

	/** Dust at 15 while it has a source of its own or while the wire lights the block beside it. */
	private static final class Dust {
		final Cell cell;
		final Cell wire;
		boolean ownSource;

		Dust(Cell cell, Cell wire, boolean ownSource) {
			this.cell = cell;
			this.wire = wire;
			this.ownSource = ownSource;
		}
	}

	private static class Line implements SignalNode.Wire {
		final WireKind kind;
		final int colour;
		final int faces;
		final int[][] strengths;
		int told;

		Line(WireKind kind, int colour, int faces) {
			this.kind = kind;
			this.colour = colour;
			this.faces = faces;
			this.strengths = new int[2][kind.lanes(colour).length];
		}

		@Override
		public WireKind kind() {
			return kind;
		}

		@Override
		public int offered() {
			return WireMask.offered(kind, faces, false, 0, 0, 0);
		}

		@Override
		public int connectClass(int face) {
			return WireClass.of(kind, colour);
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
			told++;
		}

		@Override
		public int[] nets() {
			return new int[] {offered()};
		}

		private int lane(int channel) {
			int[] lanes = kind.lanes(colour);
			for (int lane = 0; lane < lanes.length; lane++) {
				if ((lanes[lane] >> channel & 1) != 0) {
					return lane;
				}
			}
			return -1;
		}

		@Override
		public int strength(int net, int channel) {
			return lane(channel) < 0 ? -1 : strengths[net][lane(channel)];
		}

		@Override
		public void strength(int net, int channel, int value) {
			strengths[net][lane(channel)] = value;
		}
	}

	/** A cell of a logic array on the floor: north-south and west-east never touch. */
	private static final class ArrayCell extends Line {
		int powers;

		ArrayCell() {
			super(WireKind.ARRAY, -1, FLOOR);
		}

		@Override
		public int cornerMode() {
			return 0;
		}

		@Override
		public int offered() {
			return FLOOR_EDGES;
		}

		@Override
		public int[] nets() {
			return new int[] {0b0011, 0b1100};
		}

		@Override
		public int powering(int channel) {
			return channel == 0 ? powers : 0;
		}
	}

	/** A device on the floor that joins on its four sides. */
	private static class Gate implements SignalNode {
		final int connectClass;
		int powers;
		int told;

		Gate(int connectClass) {
			this.connectClass = connectClass;
		}

		@Override
		public int offered() {
			return FLOOR_EDGES;
		}

		@Override
		public int connectClass(int face) {
			return connectClass;
		}

		@Override
		public int cornerMode() {
			return 0;
		}

		@Override
		public int powering(int channel) {
			return channel == 0 ? powers : 0;
		}

		@Override
		public void inputChanged() {
			assertFalse(SignalEngine.searching());
			told++;
		}
	}

	private static World line(int length) {
		World world = new World();
		for (int x = 0; x < length; x++) {
			world.red(cell(x, 0));
		}
		return world;
	}

	@Test
	void aLineLosesOnePerWireAndDiesAtThe256th() {
		for (int length : new int[] {255, 256}) {
			World world = line(length);
			world.level(cell(-1, 0), LEVER);
			for (int x = 0; x < length; x++) {
				assertEquals(255 - x, world.strength(cell(x, 0), 0));
			}
			assertEquals(255, world.changed.size(), "the 256th wire never changed");
			world.level(cell(-1, 0), 0);
			for (int x = 0; x < length; x++) {
				assertEquals(0, world.strength(cell(x, 0), 0));
			}
		}
	}

	@Test
	void dustCountsByItsLevel() {
		World world = line(20);
		world.level(cell(-1, 0), 15);
		for (int x = 0; x < 20; x++) {
			assertEquals(Math.max(0, 14 - x), world.strength(cell(x, 0), 0));
		}
	}

	@Test
	void theFartherSourceTakesOverWhenTheNearerGoes() {
		World world = line(10);
		world.level(cell(-1, 0), LEVER);
		world.level(cell(10, 0), LEVER);
		assertEquals(255, world.strength(cell(9, 0), 0));
		world.level(cell(-1, 0), 0);
		for (int x = 0; x < 10; x++) {
			assertEquals(246 + x, world.strength(cell(x, 0), 0));
		}
	}

	@Test
	void aClosedLoopGoesDark() {
		World world = new World();
		for (int x = 0; x < 5; x++) {
			for (int z = 0; z < 5; z++) {
				if (x % 4 == 0 || z % 4 == 0) {
					world.red(cell(x, z));
				}
			}
		}
		world.level(cell(-1, 0), LEVER);
		assertEquals(255 - 8, world.strength(cell(4, 4), 0));
		world.level(cell(-1, 0), 0);
		assertTrue(world.nodes.keySet().stream().allMatch(cell -> world.strength(cell, 0) == 0));
	}

	/** A wire between a lever and dust that the block under the wire holds up. */
	private static World dustLoop(boolean ownSource) {
		World world = line(3);
		world.dust.add(new Dust(cell(3, 0), cell(0, 0), ownSource));
		world.compute(world.dust.getFirst());
		world.level(cell(-1, 0), LEVER);
		world.compute(world.dust.getFirst());
		SignalEngine.changed(world, cell(2, 0));
		assertEquals(253, world.strength(cell(2, 0), 0));
		world.changed.clear();
		world.seen.clear();
		return world;
	}

	@Test
	void aDustLoopGoesDark() {
		World world = dustLoop(false);
		world.level(cell(-1, 0), 0);
		for (int x = 0; x < 3; x++) {
			assertEquals(0, world.strength(cell(x, 0), 0));
		}
		assertEquals(0, world.levels.get(cell(3, 0)));
		assertEquals(List.of(0, 0, 0), world.seen, "told once each, of the end only");
	}

	@Test
	void dustWithItsOwnSourceIsNeverSeenDark() {
		World world = dustLoop(true);
		world.level(cell(-1, 0), 0);
		assertTrue(world.settled > 0, "the dust was asked");
		for (int x = 0; x < 3; x++) {
			assertEquals(12 + x, world.strength(cell(x, 0), 0));
		}
		assertEquals(Set.of(12, 13, 14), new HashSet<>(world.seen));
		assertEquals(3, world.seen.size());
		world.changed.clear();
		for (int x = 0; x < 3; x++) {
			SignalEngine.changed(world, cell(x, 0));
		}
		assertEquals(List.of(), world.changed, "nobody is told when the wire keeps its strength");
	}

	/** The lever left the dust, which stays at 15 through the block of the wire: no wire has anything to say. */
	@Test
	void settleDarkensALoopHeldByItsOwnDust() {
		World world = loopFedThroughItsDust(false);
		SignalEngine.changed(world, cell(2, 0));
		assertEquals(14, world.strength(cell(2, 0), 0), "a notice finds nothing wrong");
		assertTrue(SignalEngine.settle(world, cell(0, 0)));
		for (int x = 0; x < 3; x++) {
			assertEquals(0, world.strength(cell(x, 0), 0));
		}
		assertEquals(0, world.levels.get(cell(3, 0)));
		assertEquals(List.of(0, 0, 0), world.seen, "told once each, of the end only");
		assertFalse(SignalEngine.settle(world, cell(0, 0)), "a dark network is not tried");
	}

	@Test
	void settleLeavesANetworkWithARealSourceAlone() {
		World fed = dustLoop(false);
		long floods = SignalEngine.floods();
		assertFalse(SignalEngine.settle(fed, cell(1, 0)));
		assertEquals(floods, SignalEngine.floods());
		assertEquals(0, fed.settled, "no dust was asked");
		assertEquals(List.of(), fed.changed);

		World own = loopFedThroughItsDust(true);
		assertTrue(SignalEngine.settle(own, cell(1, 0)));
		assertEquals(List.of(), own.changed, "nobody is told when the wire keeps its strength");
		for (int x = 0; x < 3; x++) {
			assertEquals(12 + x, own.strength(cell(x, 0), 0));
		}
		assertEquals(15, own.levels.get(cell(3, 0)));
	}

	/** The loop of {@link #dustLoop} as a source beside the dust left it, and with another source there or not. */
	private static World loopFedThroughItsDust(boolean ownSource) {
		World world = line(3);
		Dust dust = new Dust(cell(3, 0), cell(0, 0), true);
		world.dust.add(dust);
		world.compute(dust);
		SignalEngine.changed(world, cell(2, 0));
		assertEquals(12, world.strength(cell(0, 0), 0));
		dust.ownSource = ownSource;
		world.compute(dust);
		assertEquals(15, world.levels.get(dust.cell), "held by the wire");
		world.changed.clear();
		world.seen.clear();
		return world;
	}

	/** Lines of three that only dust joins in a ring: the first wire of each lights the dust that the last of the next reads. */
	private static World ring(int lines) {
		World world = new World();
		for (int line = 0; line < lines; line++) {
			for (int x = 0; x < 3; x++) {
				world.red(cell(x, 10 * line));
			}
			world.dust.add(new Dust(cell(3, 10 * line), cell(0, 10 * ((line + lines - 1) % lines)), false));
		}
		world.dust.forEach(world::compute);
		return world;
	}

	/** What the game does after a change: the dust, and the wires beside it, until nothing moves. */
	private static void letTheGameTell(World world) {
		for (int round = 0; round < 2 * world.dust.size(); round++) {
			world.dust.forEach(world::compute);
			world.dust.forEach(dust -> SignalEngine.changed(world, dust.cell.at(WEST)));
		}
	}

	private static void forget(World world) {
		world.changed.clear();
		world.seen.clear();
		world.fallen.clear();
	}

	@Test
	void aDustLoopThroughSeveralNetworksGoesDark() {
		for (int lines = 2; lines <= 3; lines++) {
			for (boolean sourceOnTheDust : new boolean[] {false, true}) {
				World world = ring(lines);
				if (sourceOnTheDust) {
					world.dust.getFirst().ownSource = true;
				} else {
					world.level(cell(-1, 0), LEVER);
				}
				letTheGameTell(world);
				assertTrue(world.nodes.keySet().stream().allMatch(cell -> world.strength(cell, 0) > 0));
				forget(world);
				if (sourceOnTheDust) {
					world.dust.getFirst().ownSource = false;
					letTheGameTell(world);
					assertEquals(List.of(), world.changed, "the ring holds itself");
					assertTrue(SignalEngine.settle(world, cell(1, 0)));
				} else {
					world.level(cell(-1, 0), 0);
				}
				assertTrue(world.nodes.keySet().stream().allMatch(cell -> world.strength(cell, 0) == 0), lines + " lines");
				assertTrue(world.dust.stream().allMatch(dust -> world.levels.get(dust.cell) == 0));
				assertEquals(3 * lines, world.changed.size(), "each wire told once");
			}
		}
	}

	@Test
	void aNetworkOfTheLoopWithItsOwnSourceKeepsItAndLightsTheOthers() {
		for (int lines = 2; lines <= 3; lines++) {
			World world = ring(lines);
			Cell own = cell(-1, 10);
			world.level(cell(-1, 0), LEVER);
			world.level(own, LEVER);
			letTheGameTell(world);
			forget(world);
			world.level(cell(-1, 0), 0);
			for (int line = 0; line < lines; line++) {
				for (int x = 0; x < 3; x++) {
					assertEquals(line == 1 ? 255 - x : 12 + x, world.strength(cell(x, 10 * line), 0), "wire " + x + " of line " + line + " of " + lines);
				}
			}
			assertEquals(List.of(cell(0, 0), cell(1, 0), cell(2, 0)), world.changed.stream().sorted((a, b) -> a.x() - b.x()).toList(), "only the line that lost its lever");
			assertFalse(world.seen.contains(0), "seen dark: " + world.seen);
			assertTrue(world.dust.stream().allMatch(dust -> world.levels.get(dust.cell) == 15));
		}
	}

	/** Dust with a source of its own at each end, and dust that only the wire near the first end lights. */
	private static World betweenTwoDusts(Cell output) {
		World world = line(6);
		world.dust.add(new Dust(cell(-1, 0), cell(9, 9), true));
		world.dust.add(new Dust(cell(6, 0), cell(9, 9), true));
		world.dust.add(new Dust(output, cell(0, 0), false));
		world.dust.forEach(world::compute);
		for (int round = 0; round < 2; round++) {
			for (int x = 0; x < 6; x++) {
				SignalEngine.changed(world, cell(x, 0));
			}
			world.dust.forEach(world::compute);
		}
		world.changed.clear();
		world.seen.clear();
		return world;
	}

	private static void putOut(World world, int dust) {
		world.dust.get(dust).ownSource = false;
		world.compute(world.dust.get(dust));
		SignalEngine.changed(world, cell(5, 0));
	}

	@Test
	void dustBesideAWireThatEndsAsItWasIsLitAgain() {
		Cell output = new Cell(0, 5, 0);
		World world = betweenTwoDusts(output);
		assertEquals(15, world.levels.get(output));
		putOut(world, 1);
		for (int x = 0; x < 6; x++) {
			assertEquals(14 - x, world.strength(cell(x, 0), 0));
		}
		assertFalse(world.changed.contains(cell(0, 0)));
		assertEquals(15, world.levels.get(output), "lit by a wire that nobody was told about");
	}

	@Test
	void dustLitAgainFeedsTheNetworkBeforeAnyoneIsTold() {
		// The dust the first wire lights is read by the fourth: it holds 14 before and after.
		World world = betweenTwoDusts(cell(3, 1));
		assertEquals(14, world.strength(cell(3, 0), 0));
		putOut(world, 1);
		assertEquals(14, world.strength(cell(3, 0), 0));
		assertEquals(12, world.strength(cell(5, 0), 0));
		assertEquals(15, world.levels.get(cell(3, 1)));
		assertEquals(List.of(cell(5, 0)), world.changed);
		assertEquals(List.of(12), world.seen);
	}

	@Test
	void anInsulatedWireIsOneNodeOnBothChannels() {
		World world = new World();
		world.wire(cell(0, 0), WireKind.INSULATED, 6);
		world.level(cell(-1, 0), LEVER);
		assertEquals(255, world.strength(cell(0, 0), 0));
		assertEquals(255, world.strength(cell(0, 0), 7));
		assertEquals(-1, world.strength(cell(0, 0), 6));
		// A colour that leaves a cable reaches a gate, which knows only channel 0.
		world.wire(cell(1, 0), WireKind.CABLE, -1);
		world.wire(cell(2, 0), WireKind.INSULATED, 6);
		Gate gate = new Gate(WireClass.REDSTONE);
		world.nodes.put(cell(3, 0), gate);
		SignalEngine.changed(world, cell(1, 0));
		assertEquals(253, SignalEngine.powered(world, cell(3, 0), FLOOR_EDGES, 0));
		assertEquals(0, SignalEngine.powered(world, cell(3, 0), 1 << WireMask.edge(DOWN, EAST), 0));
	}

	@Test
	void theChannelsOfACableAreIndependent() {
		World world = new World();
		for (int x = 0; x < 16; x++) {
			world.wire(cell(x, 0), WireKind.CABLE, -1);
			world.wire(cell(x, 1), WireKind.INSULATED, x);
		}
		for (int colour = 0; colour < 16; colour += 3) {
			world.level(cell(colour, 2), LEVER);
		}
		for (int x = 0; x < 16; x++) {
			for (int colour = 0; colour < 16; colour++) {
				int right = colour % 3 == 0 ? 254 - Math.abs(x - colour) : 0;
				assertEquals(right, world.strength(cell(x, 0), colour + 1), x + " channel " + (colour + 1));
			}
		}
		world.level(cell(3, 2), 0);
		assertEquals(0, world.strength(cell(3, 0), 4));
		assertEquals(254, world.strength(cell(6, 0), 7));
	}

	@Test
	void theChainThroughInsulatedAndCableCarriesTheSignal() {
		World world = new World();
		int blue = 11;
		int white = 0;
		world.red(cell(0, 0));
		world.wire(cell(1, 0), WireKind.INSULATED, blue);
		world.wire(cell(2, 0), WireKind.CABLE, -1);
		world.wire(cell(3, 0), WireKind.CABLE, 5);
		world.wire(cell(4, 0), WireKind.INSULATED, blue);
		world.red(cell(5, 0));
		world.wire(cell(3, 1), WireKind.INSULATED, white);
		world.level(cell(-1, 0), LEVER);
		for (int x = 0; x < 6; x++) {
			assertEquals(255 - x, world.strength(cell(x, 0), x == 2 || x == 3 ? blue + 1 : 0));
		}
		assertEquals(0, world.strength(cell(3, 1), 0));
		assertEquals(0, world.strength(cell(3, 0), white + 1));
		world.level(cell(-1, 0), 0);
		world.level(cell(3, 2), LEVER);
		assertEquals(255, world.strength(cell(3, 1), 0));
		assertEquals(254, world.strength(cell(3, 0), white + 1));
		assertEquals(0, world.strength(cell(3, 0), blue + 1));
		assertEquals(0, world.strength(cell(5, 0), 0));
	}

	@Test
	void aDeviceAtTheEndOfACableIsToldOnceOnAndOnceOff() {
		World world = new World();
		world.wire(cell(0, 0), WireKind.INSULATED, 2);
		for (int x = 1; x < 6; x++) {
			world.wire(cell(x, 0), WireKind.CABLE, -1);
		}
		Gate device = new Gate(WireClass.CABLE);
		world.nodes.put(cell(6, 0), device);
		world.sendsBack = true;
		world.level(cell(-1, 0), LEVER);
		assertEquals(1, device.told);
		assertEquals(250, SignalEngine.powered(world, cell(6, 0), 1 << WireMask.edge(DOWN, WEST), 3));
		assertEquals(0, SignalEngine.powered(world, cell(6, 0), 1 << WireMask.edge(DOWN, WEST), 4));
		world.level(cell(-1, 0), 0);
		assertEquals(2, device.told);
	}

	@Test
	void duringAFloodNothingArrivesAnywhere() {
		World world = line(4);
		world.level(cell(-1, 0), LEVER);
		assertEquals(255, SignalEngine.powered(world, cell(1, 0), -1, 0));
		world.askedDuringFlood = new ArrayList<>();
		world.level(cell(-1, 0), 0);
		assertEquals(Set.of(0), new HashSet<>(world.askedDuringFlood), "also of wires still at their old strength");
	}

	@Test
	void aWireThatAgreesIsNotFloodedAgain() {
		World world = line(200);
		world.level(cell(-1, 0), LEVER);
		world.changed.clear();
		world.visits = 0;
		SignalEngine.changed(world, cell(100, 0));
		assertTrue(world.visits < 60, "one local check, not " + world.visits + " cells");
		assertEquals(List.of(), world.changed);
	}

	@Test
	void aWireWithNoWayOutHoldsNothing() {
		World world = new World();
		int[] offered = {FLOOR_EDGES};
		Line wire = new Line(WireKind.INSULATED, 0, FLOOR) {
			@Override
			public int offered() {
				return offered[0];
			}
		};
		world.nodes.put(cell(0, 0), wire);
		world.level(cell(-1, 0), LEVER);
		assertEquals(255, wire.strength(0, 0));
		offered[0] = 0;
		SignalEngine.changed(world, cell(0, 0));
		assertEquals(0, wire.strength(0, 0));
	}

	@Test
	void aWireTakenAwayDarkensWhatItFed() {
		World world = line(5);
		world.level(cell(-1, 0), LEVER);
		world.nodes.remove(cell(1, 0));
		SignalEngine.changed(world, cell(1, 0));
		assertEquals(255, world.strength(cell(0, 0), 0));
		for (int x = 2; x < 5; x++) {
			assertEquals(0, world.strength(cell(x, 0), 0));
		}
	}

	/** A wire on the floor and on the wall, lit through the wall; the floor one feeds a line and falls. */
	@Test
	void aLineFedByAFallenFaceStaysLitUntilItsOwnNotice() {
		World world = line(3);
		Cell cell = cell(0, 0);
		world.nodes.put(cell, new Line(WireKind.RED_ALLOY, -1, 1 << DOWN | 1 << NORTH));
		world.level(cell.at(UP), LEVER);
		SignalEngine.changed(world, cell);
		assertEquals(254, world.strength(cell(1, 0), 0));
		Line left = new Line(WireKind.RED_ALLOY, -1, 1 << NORTH);
		left.strength(0, 0, 255);
		world.nodes.put(cell, left);
		world.changed.clear();
		SignalEngine.noticed(world, cell);
		assertEquals(List.of(), world.changed, "the strength of the cell is the same, so nobody hears");
		assertEquals(254, world.strength(cell(1, 0), 0));
		SignalEngine.noticed(world, cell(1, 0));
		assertEquals(0, world.strength(cell(1, 0), 0));
		assertEquals(0, world.strength(cell(2, 0), 0), "the change of the first is told on");
	}

	/** Five cables between two insulated wires: the one in the middle has 252 from the east and 251 from the west. */
	private static World cableBetweenTwoFeeds() {
		World world = new World();
		for (int x : new int[] {-4, 3}) {
			world.nodes.put(cell(x, 0), new Line(WireKind.INSULATED, 2, 1 << DOWN));
		}
		for (int x = -3; x <= 2; x++) {
			world.nodes.put(cell(x, 0), new Line(WireKind.CABLE, -1, 1 << DOWN));
		}
		world.level(cell(-5, 0), LEVER);
		world.level(cell(4, 0), LEVER);
		assertEquals(252, world.strength(cell(-1, 0), 3));
		return world;
	}

	@Test
	void aCableThatLosesItsStrongerFeedGoesDarkUntilTheNextNotice() {
		World world = cableBetweenTwoFeeds();
		Cell cable = cell(0, 0);
		int weaker = world.strength(cell(-1, 0), 3) - 1;
		world.nodes.remove(cell(1, 0));
		int before = world.strength(cable, 3);
		assertTrue(before > weaker);
		world.changed.clear();
		SignalEngine.parted(world, cell(1, 0));
		assertEquals(before, world.strength(cable, 3), "left for its own notice");
		assertEquals(List.of(), world.changed);
		SignalEngine.noticed(world, cable);
		assertEquals(0, world.strength(cable, 3));
		assertEquals(List.of(cable), world.changed);
		SignalEngine.noticed(world, cable);
		assertEquals(weaker, world.strength(cable, 3));
	}

	/** What a chunk load, a cover and a gate call: the right strengths at once, also for a cable already sent to 0. */
	@Test
	void aCableTakesTheWeakerFeedAtOnceWhenNoNoticeFollows() {
		World world = cableBetweenTwoFeeds();
		int weaker = world.strength(cell(-1, 0), 3) - 1;
		world.nodes.remove(cell(1, 0));
		SignalEngine.changed(world, cell(1, 0));
		assertEquals(weaker, world.strength(cell(0, 0), 3));
		((Line) world.nodes.get(cell(0, 0))).strength(0, 3, 0);
		SignalEngine.changed(world, cell(0, 0));
		assertEquals(weaker, world.strength(cell(0, 0), 3));
	}

	@Test
	void aNoticeToACellThatLostItsWireDarkensWhatItFed() {
		World world = line(3);
		world.level(cell(-1, 0), LEVER);
		world.nodes.remove(cell(0, 0));
		SignalEngine.noticed(world, cell(0, 0));
		assertEquals(0, world.strength(cell(2, 0), 0));
	}

	@Test
	void theSignalGoesAroundAnOpenCorner() {
		World world = new World();
		world.red(new Cell(0, 1, 0));
		// On the east side of the block under the first wire.
		Cell below = new Cell(1, 0, 0);
		world.nodes.put(below, new Line(WireKind.RED_ALLOY, -1, 1 << WEST));
		world.solid.add(new Cell(0, 0, 0));
		world.level(new Cell(-1, 1, 0), LEVER);
		assertEquals(254, world.strength(below, 0));
		world.solid.add(new Cell(1, 1, 0));
		SignalEngine.changed(world, new Cell(0, 1, 0));
		assertEquals(0, world.strength(below, 0), "a block on the corner closes it");
	}

	@Test
	void aWireThatReadsACableFromOneEndOnlyHearsAtTheNextNotice() {
		World world = new World();
		world.wire(new Cell(-6, 1, 0), WireKind.INSULATED, 3);
		for (int x = -5; x <= 0; x++) {
			world.wire(new Cell(x, 1, 0), WireKind.CABLE, -1);
		}
		Cell below = new Cell(1, 0, 0);
		world.nodes.put(below, new Line(WireKind.CABLE, -1, 1 << WEST));
		world.closedFrom.put(new Cell(1, 1, 0), DOWN);
		world.level(new Cell(-7, 1, 0), LEVER);
		assertEquals(249, world.strength(new Cell(0, 1, 0), 4));
		assertEquals(0, world.strength(below, 4));
		SignalEngine.changed(world, below);
		assertEquals(248, world.strength(below, 4));
		world.level(new Cell(-7, 1, 0), 0);
		assertEquals(0, world.strength(new Cell(0, 1, 0), 4));
		assertEquals(248, world.strength(below, 4));
		SignalEngine.changed(world, below);
		assertEquals(0, world.strength(below, 4));
	}

	@Test
	void touchingGatesAreToldWithoutAWireBetweenThem() {
		World world = new World();
		Gate left = new Gate(WireClass.REDSTONE);
		Gate right = new Gate(WireClass.REDSTONE);
		world.nodes.put(cell(0, 0), left);
		world.nodes.put(cell(1, 0), right);
		left.powers = 1 << WireMask.edge(DOWN, EAST);
		SignalEngine.changed(world, cell(0, 0));
		assertEquals(1, right.told);
		assertEquals(0, left.told);
		assertEquals(255, SignalEngine.powered(world, cell(1, 0), FLOOR_EDGES, 0));
		SignalEngine.changed(world, cell(1, 0));
		assertEquals(1, left.told);
		world.nodes.remove(cell(0, 0));
		SignalEngine.changed(world, cell(0, 0));
		assertEquals(2, right.told, "also when the other is taken away");
	}

	/** A red alloy wire whose places the test changes, fed by a lever to its east. */
	private static Line cutWire(World world, int[] offered) {
		Line wire = new Line(WireKind.RED_ALLOY, -1, FLOOR) {
			@Override
			public int offered() {
				return offered[0];
			}
		};
		world.nodes.put(cell(1, 0), wire);
		return wire;
	}

	@Test
	void aGateIsToldWhenACoverPartsItFromAWireOrJoinsIt() {
		World world = new World();
		int whole = FLOOR_EDGES;
		int covered = whole & ~WireMask.toward(WEST);
		int[] offered = {whole};
		Line wire = cutWire(world, offered);
		Gate gate = new Gate(WireClass.REDSTONE);
		world.nodes.put(cell(0, 0), gate);
		world.level(cell(2, 0), LEVER);
		assertEquals(255, SignalEngine.powered(world, cell(0, 0), FLOOR_EDGES, 0));
		for (int now : new int[] {covered, whole}) {
			offered[0] = now;
			gate.told = 0;
			world.changed.clear();
			SignalEngine.changed(world, cell(1, 0));
			assertEquals(1, gate.told);
			assertEquals(List.of(), world.changed);
			assertEquals(255, wire.strength(0, 0));
			assertEquals(now == whole ? 255 : 0, SignalEngine.powered(world, cell(0, 0), FLOOR_EDGES, 0));
		}
	}

	@Test
	void aGateIsToldWhenTheFaceOfTheWireThatFedItIsTakenAway() {
		World world = new World();
		int wall = WireMask.edgesOn(NORTH);
		int[] offered = {FLOOR_EDGES | wall};
		Line wire = cutWire(world, offered);
		Gate gate = new Gate(WireClass.REDSTONE) {
			@Override
			public int offered() {
				return wall;
			}
		};
		world.nodes.put(cell(0, 0), gate);
		world.level(cell(2, 0), LEVER);
		assertEquals(255, SignalEngine.powered(world, cell(0, 0), wall, 0));
		gate.told = 0;
		offered[0] = FLOOR_EDGES;
		SignalEngine.changed(world, cell(1, 0));
		assertEquals(1, gate.told);
		assertEquals(255, wire.strength(0, 0));
		assertEquals(0, SignalEngine.powered(world, cell(0, 0), wall, 0));
	}

	@Test
	void aPlainGateGivesItsNeighbour255() {
		World world = new World();
		Gate gate = new Gate(WireClass.REDSTONE);
		gate.powers = 1 << WireMask.edge(DOWN, EAST);
		world.nodes.put(cell(0, 0), gate);
		world.red(cell(1, 0));
		world.red(cell(0, 1));
		SignalEngine.changed(world, cell(0, 0));
		assertEquals(255, world.strength(cell(1, 0), 0));
		assertEquals(0, world.strength(cell(0, 1), 0));
	}

	@Test
	void aPoweringWireGivesItsNeighbour254() {
		World world = new World();
		ArrayCell array = new ArrayCell();
		array.powers = 0b1100;
		world.nodes.put(cell(0, 0), array);
		world.red(cell(1, 0));
		world.red(cell(0, 1));
		SignalEngine.changed(world, cell(0, 0));
		assertEquals(255, array.strength(1, 0));
		assertEquals(0, array.strength(0, 0));
		assertEquals(254, world.strength(cell(1, 0), 0));
		assertEquals(0, world.strength(cell(0, 1), 0));
		assertEquals(1, array.told, "a node of its own net changed");
	}

	@Test
	void twoNetworksOfOneCellNeverMix() {
		World world = new World();
		ArrayCell array = new ArrayCell();
		world.nodes.put(cell(0, 0), array);
		for (Cell cell : new Cell[] {cell(1, 0), cell(-1, 0), cell(0, 1), cell(0, -1)}) {
			world.red(cell);
		}
		world.level(cell(-2, 0), LEVER);
		assertEquals(254, array.strength(1, 0));
		assertEquals(253, world.strength(cell(1, 0), 0));
		assertEquals(0, array.strength(0, 0));
		assertEquals(0, world.strength(cell(0, 1), 0));
		assertEquals(0, world.strength(cell(0, -1), 0));
		// The block under an array cell is never read.
		world.level(new Cell(0, 0, 0), LEVER);
		assertEquals(0, array.strength(0, 0));
	}

	@Test
	void aNodeThatCallsTheEngineWhenToldIsQueued() {
		World world = new World();
		int[] depth = {0, 0};
		// Lights its east side at once whenever its west side is lit.
		Gate repeater = new Gate(WireClass.REDSTONE) {
			@Override
			public void inputChanged() {
				super.inputChanged();
				depth[0]++;
				depth[1] = Math.max(depth[1], depth[0]);
				int now = SignalEngine.powered(world, cell(1, 0), 1 << WireMask.edge(DOWN, WEST), 0) > 0 ? 1 << WireMask.edge(DOWN, EAST) : 0;
				if (now != powers) {
					powers = now;
					SignalEngine.changed(world, cell(1, 0));
					assertEquals(now == 0 ? 255 : 0, world.strength(cell(2, 0), 0), "queued, not run inside");
				}
				depth[0]--;
			}
		};
		world.red(cell(0, 0));
		world.nodes.put(cell(1, 0), repeater);
		world.red(cell(2, 0));
		world.level(cell(-1, 0), LEVER);
		assertEquals(255, world.strength(cell(2, 0), 0));
		world.level(cell(-1, 0), 0);
		assertEquals(0, world.strength(cell(2, 0), 0));
		assertEquals(1, depth[1]);
	}

	/** Cells looked at by one lever going on and off, the notices sent back during the call or after it. */
	private static long toggle(World world, Cell lever, boolean during) {
		world.sendsBack = during;
		world.visits = 0;
		for (int level : new int[] {LEVER, 0}) {
			world.later = during ? null : new ArrayList<>();
			world.level(lever, level);
			if (!during) {
				List<Cell> notices = world.later;
				world.later = null;
				notices.forEach(world::sendBack);
				assertEquals(notices.size(), world.changed.size(), "a notice sent back changes nothing");
			}
			world.changed.clear();
		}
		return world.visits;
	}

	private static World floor(int side) {
		World world = new World();
		for (int x = 0; x < side; x++) {
			for (int z = 0; z < side; z++) {
				world.red(cell(x, z));
			}
		}
		return world;
	}

	@Test
	void aFloorToggledWithNoticesSentBackStaysLinear() {
		int lit = 255;
		for (boolean during : new boolean[] {true, false}) {
			double perWire = (double) toggle(line(1_000), cell(-1, 0), during) / lit;
			// On a floor 25 wires stand within a notice against 7 on a line, and each joins 4 wires against 2.
			double most = perWire * 25 / 7 * 4 / 2;
			long small = toggle(floor(24), cell(-1, 0), during);
			String counts = "notices during the call " + during + ", per wire of the line " + perWire + ", floor of 24 " + small;
			assertTrue(small <= most * 24 * 24, counts);
			long large = toggle(floor(100), cell(-1, 0), during);
			counts += ", floor of 100 " + large;
			assertTrue(large <= most * 100 * 100, counts);
			assertTrue(large <= 1.5 * small * (100 * 100) / (24 * 24), counts);
		}
	}
}
