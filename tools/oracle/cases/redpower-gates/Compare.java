import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

import com.goodoldtimes.redpower.logic.ClockRules;
import com.goodoldtimes.redpower.logic.CounterRule;
import com.goodoldtimes.redpower.logic.EdgeRules;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateMachine;
import com.goodoldtimes.redpower.logic.GatePort;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.logic.LatchRule;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;

import eloraam.core.Classes;
import eloraam.core.RedPowerLib;
import eloraam.core.TileExtended;
import eloraam.logic.TileLogic;
import eloraam.logic.TileLogicAdv;
import eloraam.logic.TileLogicArray;
import eloraam.logic.TileLogicPointer;
import eloraam.logic.TileLogicSimple;
import eloraam.logic.TileLogicStorage;
import eloraam.wiring.TileCable;
import eloraam.wiring.TileInsulatedWire;
import eloraam.wiring.TileRedwire;
import eloraam.wiring.TileWiring;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.world.World;

/**
 * Two comparisons with the original's gates, on the same levers and the same random numbers.
 *
 * <p><b>The rules</b> ({@link Pair}): each gate with memory, alone with a lever on each side, beside our rule under a small
 * host that calls it as {@link GateState.Rule} says. Compared after every event and every tick: the lit sides, the three
 * flags, the inputs kept, whether a tick is pending, the count.
 *
 * <p><b>The machines</b> ({@link Net}): the 25 gates under {@link GateMachine}, among wires that {@link SignalEngine}
 * lights, beside the original's tiles and wires. Compared when an event or a tick is over, never inside one: the same of
 * every gate, what a transceiver feeds on each channel, and every strength of every wire and array cell.
 */
public class Compare {
	private static final int RIGHT = 1;
	private static final int BACK = 2;
	private static final int LEFT = 4;
	private static final int FRONT = 8;
	private static final int[] LENGTHS = {1, 2, 3, 6};
	private static final int[][] SIDES = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

	/** One gate of the original, by its tile and number, and the rule that answers it. */
	private enum Kind {
		LATCH(0, 0, new LatchRule(), 4),
		PULSE_FORMER(0, 7, EdgeRules.PULSE_FORMER, 1),
		TOGGLE_LATCH(0, 8, EdgeRules.TOGGLE_LATCH, 1),
		REPEATER(0, 12, EdgeRules.REPEATER, 9),
		SYNCHRONISER(0, 13, EdgeRules.SYNCHRONISER, 1),
		RANDOMISER(0, 14, EdgeRules.RANDOMISER, 1),
		TIMER(1, 0, ClockRules.TIMER, 1),
		SEQUENCER(1, 1, ClockRules.SEQUENCER, 2),
		STATE_CELL(1, 2, ClockRules.STATE_CELL, 2),
		COUNTER(2, 0, new CounterRule(), 2);

		private final int tile;
		private final int number;
		private final GateState.Rule rule;
		private final int configs;

		Kind(int tile, int number, GateState.Rule rule, int configs) {
			this.tile = tile;
			this.number = number;
			this.rule = rule;
			this.configs = configs;
		}

		TileLogic original() {
			return tile == 0 ? new TileLogicSimple() : tile == 1 ? new TileLogicPointer() : new TileLogicStorage();
		}

		boolean isClock() {
			return tile == 1;
		}

		boolean isClicked() {
			return this == TOGGLE_LATCH || this == REPEATER;
		}
	}

	private static long ticks;
	private static long differences;
	/** Off while a wrong rule is being run on purpose. */
	private static boolean reports = true;

	/** The two gates and their levers. */
	private static final class Pair {
		private final Kind kind;
		private final GateState.Rule rule;
		private final World world = new World();
		private final TileLogic original;
		private final Random random;
		private final StringBuilder told = new StringBuilder();
		private GateState ours;
		private int levers;
		private boolean differs;

		Pair(Kind kind, GateState.Rule rule, long time, long seed) {
			this.kind = kind;
			this.rule = rule;
			world.time = time;
			world.random = new Random(seed);
			random = new Random(seed);
			original = kind.original();
			for (int side = RIGHT; side <= FRONT; side <<= 1) {
				putLever(side);
			}
			world.put(0, 1, 0, 901, original.getExtendedID(), original);
			original.initSubType(kind.number);
			ours = rule.placed();
			told.append(kind);
			check("placed");
			RedPowerLib.updateIndirectNeighbors(world, 0, 1, 0, 901);
			notice();
			check("told");
		}

		private void putLever(int side) {
			int[] at = SIDES[direction(side)];
			world.put(at[0], 1, at[2], 69, (levers & side) != 0 ? 1 : 0, null);
		}

		/** Moves the levers of the sides in the mask, together, and tells the gate once. */
		void levers(int mask, boolean on) {
			levers = on ? levers | mask : levers & ~mask;
			for (int side = RIGHT; side <= FRONT; side <<= 1) {
				putLever(side);
			}
			world.notify(0, 1, 0, 69);
			notice();
			check((on ? "on " : "off ") + sides(mask));
		}

		void click() {
			original.onPartActivateSide(new PlayerEntity(), 0, 0);
			ours = rule.onClick(ours);
			notice();
			check("click");
		}

		void config(int value) {
			original.setPartRotation(0, true, value);
			ours = rule.onConfig(ours, value);
			notice();
			check("config " + value);
		}

		void interval(int shown) {
			((TileLogicPointer) original).SetInterval(shown);
			ours = ((ClockRules) kind.rule).withShown(ours, shown);
			check("interval " + shown);
		}

		/** The screen of the counter: nobody is told. */
		void settings(int max, int up, int down) {
			TileLogicStorage.LogicStorageCounter counter = counter();
			counter.CountMax = max;
			counter.Inc = up;
			counter.Dec = down;
			ours = ((CounterRule) kind.rule).withSettings(ours, max, up, down);
			check("settings " + max + " " + up + " " + down);
		}

		private TileLogicStorage.LogicStorageCounter counter() {
			return (TileLogicStorage.LogicStorageCounter)
					((TileLogicStorage) original).getLogicStorage(TileLogicStorage.LogicStorageCounter.class);
		}

		/** The world's clock goes on; the gate has not ticked yet. */
		void clock(int by) {
			world.time += by;
		}

		void gateTick() {
			original.n_();
			long now = world.time;
			if (ours.isDue(now)) {
				step(rule.onTick(ours, read(), now, random::nextInt));
				step(rule.afterTick(ours, read(), now));
			}
			step(rule.eachTick(ours, now, now));
			ticks++;
			check("tick");
		}

		void tick() {
			clock(1);
			gateTick();
		}

		void run(int count) {
			for (int i = 0; i < count; i++) {
				tick();
			}
		}

		private int read() {
			return levers & rule.inputSides();
		}

		private void notice() {
			step(rule.onInput(ours, read(), world.time));
		}

		private void step(GateState next) {
			boolean changed = next.outputs() != ours.outputs() || next.flags() != ours.flags();
			ours = next;
			if (changed) {
				notice();
			}
		}

		private void check(String event) {
			told.append(event.equals("tick") ? " ." : " [" + event + "]");
			int lit = RedPowerLib.mapConToRot(original.getPoweringMask(0), 0);
			int flags = (original.Powered ? GateState.POWERED : 0) | (original.Disabled ? GateState.DISABLED : 0)
					| (original.Active ? GateState.ACTIVE : 0);
			// Modes 2 and 3 of the latch keep the lit side with the inputs; the sequencer keeps its place there.
			int kept = kind == Kind.LATCH ? original.PowerState & 5 : kind == Kind.SEQUENCER ? 0 : original.PowerState;
			int count = kind == Kind.COUNTER ? counter().Count : 0;
			String expected = sides(lit) + " flags=" + flags + " inputs=" + kept + " config=" + original.Deadmap
					+ " pending=" + original.isTickScheduled() + " count=" + count;
			String got = sides(ours.outputs()) + " flags=" + ours.flags() + " inputs=" + ours.inputs() + " config="
					+ ours.config() + " pending=" + (ours.tickAt() != GateState.NO_TICK) + " count=" + ours.count();
			if (expected.equals(got)) {
				return;
			}
			differences++;
			if (reports && !differs && differences < 2000) {
				System.out.println("  " + told + "\n    original " + expected + "\n    ours     " + got);
			}
			differs = true;
		}

		String lit() {
			return sides(ours.outputs());
		}
	}

	private static int direction(int side) {
		int places = RedPowerLib.mapRotToCon(side, 0);
		for (int face = 0; face < 6; face++) {
			if ((places & RedPowerLib.getConDirMask(face)) != 0) {
				return face;
			}
		}
		throw new IllegalStateException("no face for " + side);
	}

	private static String sides(int mask) {
		return ((mask & RIGHT) != 0 ? "R" : "-") + ((mask & BACK) != 0 ? "B" : "-") + ((mask & LEFT) != 0 ? "L" : "-")
				+ ((mask & FRONT) != 0 ? "F" : "-");
	}

	/** Every way to set the gate up before the levers move. */
	private static List<Consumer<Pair>> setups(Kind kind) {
		List<Consumer<Pair>> setups = new ArrayList<>();
		for (int config = 0; config < kind.configs; config++) {
			int chosen = config;
			Consumer<Pair> configure = pair -> {
				if (kind == Kind.REPEATER) {
					for (int i = 0; i < chosen; i++) {
						pair.click();
					}
				} else if (kind.configs > 1) {
					pair.config(chosen);
				}
			};
			if (kind.isClock()) {
				for (int interval : new int[] {4, 5, 40}) {
					setups.add(configure.andThen(pair -> pair.interval(interval)));
				}
			} else {
				setups.add(configure);
			}
		}
		return setups;
	}

	/** Two pulses, of every length, on every set of sides the gate reads, every few ticks apart. */
	private static void pulses(Kind kind, boolean sample) {
		int read = kind.rule.inputSides();
		for (Consumer<Pair> setup : setups(kind)) {
			for (int first = 0; first <= 15; first++) {
				for (int second = 0; second <= 15; second++) {
					if ((first & ~read) != 0 || (second & ~read) != 0 || (first | second) == 0 && read != 0) {
						continue;
					}
					for (int length : LENGTHS) {
						for (int other : LENGTHS) {
							for (int gap = 0; gap <= (sample ? 2 : 7); gap++) {
								Pair pair = new Pair(kind, kind.rule, 1000, first * 31L + second * 7L + gap);
								setup.accept(pair);
								pair.run(3);
								pair.levers(first, true);
								for (int tick = 0; tick < 24; tick++) {
									if (tick == length) {
										pair.levers(first, false);
									}
									if (tick == gap) {
										pair.levers(second, true);
									}
									if (tick == gap + other) {
										pair.levers(second, false);
									}
									pair.tick();
								}
								pair.run(kind == Kind.REPEATER ? 520 : kind.isClock() ? 90 : 10);
							}
						}
					}
				}
			}
		}
	}

	/** Anything at any moment, also in the tick a pending one is due, before the gate's own. */
	private static void walk(Kind kind, int walks) {
		for (int walk = 0; walk < walks; walk++) {
			Random events = new Random(walk * 1000L + kind.ordinal());
			Pair pair = new Pair(kind, kind.rule, 20_000 + events.nextInt(20_000), walk);
			int calm = 1 + events.nextInt(12);
			if (kind.isClock()) {
				pair.interval(4 + events.nextInt(20));
			}
			for (int tick = 0; tick < 400; tick++) {
				event(pair, events, calm);
				pair.clock(events.nextInt(200) == 0 ? events.nextInt(100) - 50 : 1);
				event(pair, events, calm);
				pair.gateTick();
			}
		}
	}

	private static void event(Pair pair, Random events, int calm) {
		if (events.nextInt(calm) != 0) {
			return;
		}
		int which = events.nextInt(20);
		if (which == 0 && pair.kind.configs > 1 && pair.kind != Kind.REPEATER) {
			pair.config(events.nextInt(pair.kind.configs));
		} else if (which == 1 && pair.kind.isClicked()) {
			pair.click();
		} else if (which == 2 && pair.kind.isClock()) {
			pair.interval(4 + events.nextInt(20));
		} else if (which == 2 && pair.kind == Kind.COUNTER) {
			pair.settings(events.nextInt(12), events.nextInt(4), events.nextInt(4));
		} else {
			pair.levers(1 + events.nextInt(15), events.nextBoolean());
		}
	}

	/** Two rises around the end of the pulse: before it, in its tick ahead of the gate, in its tick after it. */
	private static void synchroniserLock() {
		for (int when = 0; when < 3; when++) {
			Pair pair = new Pair(Kind.SYNCHRONISER, EdgeRules.SYNCHRONISER, 1000, 0);
			pair.levers(RIGHT | LEFT, true);
			pair.tick();
			pair.levers(RIGHT | LEFT, false);
			pair.run(2);
			if (when == 0) {
				pair.levers(RIGHT | LEFT, true);
			}
			pair.clock(1);
			if (when == 1) {
				pair.levers(RIGHT | LEFT, true);
			}
			pair.gateTick();
			if (when == 2) {
				pair.levers(RIGHT | LEFT, true);
			}
			StringBuilder lit = new StringBuilder();
			for (int tick = 0; tick < 12; tick++) {
				pair.tick();
				lit.append(' ').append(pair.lit());
			}
			System.out.println("synchroniser, two rises " + new String[] {"during the pulse", "in the tick it ends, before the gate",
					"in the tick it ends, after the gate"}[when] + ":" + lit);
			pair.levers(RIGHT | LEFT, false);
			pair.levers(BACK, true);
			pair.run(4);
			pair.levers(BACK, false);
			pair.levers(RIGHT, true);
			pair.levers(LEFT, true);
			pair.run(8);
		}
	}

	/** A latch dark with both inputs held goes through other modes, and is let go. */
	private static void latchModes() {
		for (int[] modes : new int[][] {{1}, {2}, {1, 0}, {2, 3}, {2, 3, 0}, {3, 1}}) {
			for (int pause : new int[] {0, 1, 2, 3, 6}) {
				Pair pair = new Pair(Kind.LATCH, new LatchRule(), 1000, 5);
				pair.levers(RIGHT, true);
				pair.levers(LEFT, true);
				pair.run(10);
				for (int mode : modes) {
					pair.config(mode);
					pair.run(pause);
				}
				pair.levers(RIGHT, false);
				pair.levers(LEFT, false);
				pair.run(12);
				if (modes.length == 3 && pause == 6) {
					System.out.println("latch, modes 0 2 3 0 with both inputs held, 12 ticks after they are let go: "
							+ pair.lit() + " pending=" + (pair.ours.tickAt() != GateState.NO_TICK));
				}
			}
		}
	}

	/** The state cell started again while it runs, and held at the end. */
	private static void stateCell() {
		for (int config = 0; config < 2; config++) {
			for (int again = 0; again < 20; again++) {
				Pair pair = new Pair(Kind.STATE_CELL, ClockRules.STATE_CELL, 1000, 0);
				pair.config(config);
				pair.interval(6);
				pair.levers(BACK, true);
				pair.run(4);
				pair.levers(BACK, false);
				pair.run(again);
				pair.levers(BACK, true);
				pair.run(10);
				pair.levers(BACK, false);
				pair.run(20);
			}
		}
	}

	/** Two days, at every interval that matters to them. */
	private static void sequencer() {
		for (int config = 0; config < 2; config++) {
			for (int interval : new int[] {4, 5, 40, 997, 6000}) {
				Pair pair = new Pair(Kind.SEQUENCER, ClockRules.SEQUENCER, 1, 0);
				pair.config(config);
				pair.interval(interval);
				pair.run(48_000);
			}
		}
	}

	/** Runs a wrong rule of ours and says whether it is seen. */
	private static boolean planted(String what, Kind kind, GateState.Rule wrong) {
		long before = differences;
		reports = false;
		Pair pair = new Pair(kind, wrong, 1000, 0);
		pair.run(100);
		pair.levers(BACK, true);
		pair.run(10);
		pair.levers(BACK, false);
		pair.run(100);
		pair.levers(RIGHT, true);
		pair.run(10);
		reports = true;
		long seen = differences - before;
		differences = before;
		System.out.println("planted, " + what + ": " + (seen > 0 ? "caught" : "NOT CAUGHT"));
		return seen > 0;
	}

	/** Another rule, with one thing changed by whoever extends it. */
	private static class Changed implements GateState.Rule {
		private final GateState.Rule rule;

		Changed(GateState.Rule rule) {
			this.rule = rule;
		}

		@Override
		public GateState placed() {
			return rule.placed();
		}

		@Override
		public int inputSides() {
			return rule.inputSides();
		}

		@Override
		public int lit(GateState state) {
			return rule.lit(state);
		}

		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			return rule.onInput(state, inputs, now);
		}

		@Override
		public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
			return rule.onTick(state, inputs, now, random);
		}

		@Override
		public GateState afterTick(GateState state, int inputs, long now) {
			return rule.afterTick(state, inputs, now);
		}

		@Override
		public GateState eachTick(GateState state, long now, long dayTime) {
			return rule.eachTick(state, now, dayTime);
		}
	}

	private static boolean wrongRulesAreCaught() {
		boolean caught = planted("the pulse former rearms while the input stays", Kind.PULSE_FORMER,
				new Changed(EdgeRules.PULSE_FORMER) {
					@Override
					public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
						GateState next = super.onTick(state, inputs, now, random);
						return next.withFlags(next.flags() & ~GateState.ACTIVE);
					}
				});
		caught &= planted("the timer keeps the interval it shows", Kind.TIMER, new Changed(ClockRules.TIMER) {
			@Override
			public GateState placed() {
				return super.placed().withInterval(40);
			}
		});
		return caught & planted("the counter adds at the other input", Kind.COUNTER, new Changed(new CounterRule()) {
			@Override
			public GateState placed() {
				return super.placed().withConfig(1);
			}
		});
	}

	// ---- the machines, among wires ----

	private static final int STONE = 1;
	private static final int LEVER = 69;
	private static final int WIRE = 900;
	private static final int GATE = 901;
	private static final int COLOUR = 3;

	/** The two wrong hosts of {@link #wrongHostsAreCaught}. */
	private enum Wrong {
		/** The wires hear of a gate only at the next tick, so the gate reads them as they were. */
		LATE_WIRES,
		/** An array cell feeds both its networks. */
		FEEDS_BOTH
	}

	private static final java.lang.reflect.Field DUE = field(TileExtended.class, "timeSched");
	private static final java.lang.reflect.Field STARTED = field(TileLogicPointer.class, "timestart");

	private static java.lang.reflect.Field field(Class<?> owner, String name) {
		try {
			java.lang.reflect.Field field = owner.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static long hidden(java.lang.reflect.Field field, Object owner) {
		try {
			return field.getLong(owner);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Set while a wrong host is being run on purpose. */
	private static Wrong wrong;
	private static long beforeWrong;

	/** Sides a configuration turned off that the original shows lit beside one of its wires; ours do not read them. */
	private static long turnedOffShown;

	private static SignalWorld.Cell at(int x, int y, int z) {
		return new SignalWorld.Cell(x, y, z);
	}

	/** The gates and wires of both sides in one world, whose blocks are levers and stone. */
	private static final class Net implements SignalWorld {
		final World world = new World();
		final Map<Cell, SignalNode> nodes = new LinkedHashMap<>();
		final List<Gate> gates = new ArrayList<>();
		final List<Cell> levers = new ArrayList<>();
		final Random random;
		final StringBuilder told = new StringBuilder();
		/** Quarter turns and steps east at which the original's side stands. */
		final int turn;
		final int shift;
		/** What the original did at every check, and ours: one text for each gate and wire, in the order of the nodes. */
		final List<List<String>> theirs = new ArrayList<>();
		final List<List<String>> own = new ArrayList<>();
		/** The first difference, in words. */
		String first;
		int firstAt;
		int found;
		int ticked;

		Net(String name, long seed, int turn, int shift) {
			this.turn = turn;
			this.shift = shift;
			// The original leaves work of the last world in the queue of its search.
			RedPowerLib.updateCurrent(new World(), 0, -50, 0);
			world.random = new Random(seed);
			random = new Random(seed);
			told.append(name);
		}

		/** Where a cell stands in the original's world. */
		Cell there(Cell cell) {
			int x = cell.x();
			int z = cell.z();
			for (int i = 0; i < turn; i++) {
				int east = -z;
				z = x;
				x = east;
			}
			return at(x + shift, cell.y(), z + 7 * shift);
		}

		int sideThere(int side) {
			Cell from = there(at(0, 0, 0));
			for (int other = 0; other < 6; other++) {
				if (from.at(other).equals(there(at(0, 0, 0).at(side)))) {
					return other;
				}
			}
			throw new IllegalStateException();
		}

		/** The original's number for a face and a rotation, there. */
		int rotationThere(int face, int rotation) {
			int turned = sideThere(face);
			for (int other = 0; other < 4; other++) {
				if (FaceFrame.worldFace(turned, other, FRONT) == sideThere(FaceFrame.worldFace(face, rotation, FRONT))) {
					return turned << 2 | other;
				}
			}
			throw new IllegalStateException();
		}

		void put(Cell cell, int id, int metadata, TileExtended tile) {
			Cell there = there(cell);
			world.put(there.x(), there.y(), there.z(), id, metadata, tile);
		}

		int id(Cell cell) {
			Cell there = there(cell);
			return world.getBlock(there.x(), there.y(), there.z());
		}

		boolean leverOn(Cell cell) {
			return id(cell) == LEVER && world.getBlockMetadata(there(cell).x(), cell.y(), there(cell).z()) > 0;
		}

		void lever(Cell cell) {
			put(cell, LEVER, 0, null);
			levers.add(cell);
		}

		void stone(Cell cell) {
			put(cell, STONE, 0, null);
		}

		void wire(Cell cell, TileWiring wire, int face) {
			wire.ConSides = 1 << sideThere(face);
			wire.Metadata = wire instanceof TileInsulatedWire ? COLOUR : 0;
			put(cell, WIRE, wire.getExtendedID(), wire);
			nodes.put(cell, new Wire(wire));
			built(cell, wire);
		}

		/** Each block is told to what is around it when it is placed, as by a player. */
		void built(Cell cell, TileExtended tile) {
			tile.updateBlockChange();
			tellFrom(cell);
		}

		Gate gate(Cell cell, GateKind kind, int face, int rotation) {
			int number = kind.ordinal();
			TileLogic tile = switch (kind.family()) {
				case CLOCK -> new TileLogicPointer();
				case ARRAY -> new TileLogicArray();
				case COUNTER -> new TileLogicStorage();
				case BUS -> new TileLogicAdv();
				default -> new TileLogicSimple();
			};
			int first = switch (kind.family()) {
				case CLOCK -> 0;
				case ARRAY -> GateKind.NULL_CELL.ordinal();
				case COUNTER, BUS -> number;
				default -> GateKind.RS_LATCH.ordinal();
			};
			world.put(cell.x(), -60 - cell.y(), cell.z(), 0, 0, new Elsewhere());
			put(cell, GATE, tile.getExtendedID(), tile);
			tile.Rotation = rotationThere(face, rotation);
			tile.initSubType(number - first);
			Gate gate = tile instanceof TileLogicArray || tile instanceof TileLogicAdv
					? new WireGate(this, cell, kind, tile, face, rotation) : new Gate(this, cell, kind, tile, face, rotation);
			nodes.put(cell, gate);
			gates.add(gate);
			built(cell, tile);
			return gate;
		}

		/** A gate on the floor with a line of wire on each side it joins, and a lever at the end of each. */
		Gate star(Cell cell, GateKind kind, int rotation, int length) {
			Gate gate = gate(cell, kind, 0, rotation);
			for (int local = RIGHT; local <= FRONT; local <<= 1) {
				if ((gate.joins() & local) != 0) {
					line(cell, FaceFrame.worldFace(0, rotation, local), length,
							kind == GateKind.BUS_TRANSCEIVER && (local & (FRONT | BACK)) != 0);
				}
			}
			return gate;
		}

		void line(Cell from, int side, int length, boolean cable) {
			Cell cell = from;
			for (int i = 0; i < length; i++) {
				cell = cell.at(side);
				wire(cell, cable ? new TileCable() : new TileRedwire(), 0);
			}
			if (cable) {
				cell = cell.at(side);
				wire(cell, new TileInsulatedWire(), 0);
			}
			lever(cell.at(side));
		}

		Net start() {
			world.put(0, -70, 0, 0, 0, new Elsewhere());
			check("start");
			return this;
		}

		void set(Cell lever, boolean on) {
			Cell there = there(lever);
			world.lever(there.x(), there.y(), there.z(), on);
			for (int side = 0; side < 6; side++) {
				tell(lever.at(side));
			}
			for (int side = 0; side < 6; side++) {
				tell(lever.at(0).at(side));
			}
			check((on ? "on " : "off ") + lever.x() + " " + lever.y() + " " + lever.z());
		}

		void tick() {
			world.tick();
			for (Gate gate : gates) {
				if (gate.late) {
					gate.late = false;
					tellFrom(gate.cell);
				}
				gate.machine.tick();
			}
			ticked++;
			check("tick");
		}

		void run(int count) {
			for (int i = 0; i < count; i++) {
				tick();
			}
		}

		/** Our gates forget everything but what they save. */
		void reload() {
			gates.forEach(Gate::reload);
			check("reload");
		}

		/** What the game does when something changes near a cell. */
		void tell(Cell cell) {
			SignalNode node = nodes.get(cell);
			if (node instanceof SignalNode.Wire) {
				SignalEngine.changed(this, cell);
			}
			if (node instanceof Gate gate) {
				gate.machine.inputChanged();
			}
		}

		void tellFrom(Cell cell) {
			SignalEngine.changed(this, cell);
			around(cell);
		}

		void around(Cell cell) {
			for (int x = -3; x <= 3; x++) {
				for (int y = -3; y <= 3; y++) {
					for (int z = -3; z <= 3; z++) {
						if (Math.abs(x) + Math.abs(y) + Math.abs(z) <= 3) {
							tell(at(cell.x() + x, cell.y() + y, cell.z() + z));
						}
					}
				}
			}
		}

		/** Whether a solid block has strong power on a side other than the one that asks. */
		boolean strong(Cell block, int asking, boolean wiresToo) {
			for (int side = 0; side < 6; side++) {
				Cell beside = block.at(side);
				SignalNode node = nodes.get(beside);
				boolean gives = switch (node) {
					case null -> side == 1 && leverOn(beside);
					case Wire wire -> wiresToo && wire.strengths[0] > 0
							&& WireMask.strongTo(wire.kind, wire.tile.ConSides, wire.offered(), side ^ 1);
					case Gate gate -> (wiresToo || !(gate instanceof WireGate))
							&& (gate.places(gate.machine.outputs()) & WireMask.toward(side ^ 1)) != 0;
					default -> false;
				};
				if (side != asking && gives) {
					return true;
				}
			}
			return false;
		}

		@Override
		public SignalNode node(Cell cell) {
			return nodes.get(cell);
		}

		@Override
		public int outside(Cell cell, int place) {
			int side = WireMask.towards(place);
			Cell beside = cell.at(side);
			if (leverOn(beside)) {
				return SignalEngine.FULL;
			}
			boolean support = place >= WireMask.CENTRES && nodes.get(cell) instanceof Wire wire && (wire.tile.ConSides >> side & 1) != 0;
			return support && id(beside) == STONE && strong(beside, side ^ 1, false) ? SignalEngine.FULL : 0;
		}

		@Override
		public boolean cornerOpen(Cell cell, int face, int towards) {
			return id(cell) == 0;
		}

		@Override
		public void changed(Cell cell) {
			if (((SignalNode.Wire) nodes.get(cell)).kind().tellsAround()) {
				around(cell);
			}
		}

		@Override
		public void settleDust(Cell cell) {
		}

		private void check(String event) {
			told.append(event.equals("tick") ? " ." : " [" + event + "]");
			List<String> all = new ArrayList<>();
			List<String> mine = new ArrayList<>();
			for (SignalNode node : nodes.values()) {
				all.add(node instanceof Gate gate ? gate.original() : ((Wire) node).original());
				mine.add(node instanceof Gate gate ? gate.ours() : ((Wire) node).ours());
			}
			theirs.add(all);
			own.add(mine);
			if (all.equals(mine)) {
				return;
			}
			found++;
			if (first == null) {
				firstAt = theirs.size() - 1;
				first = "  " + told + differing(this);
			}
		}
	}

	/** Worlds that differ, but not from the whole run of the original in some other place. */
	private static final java.util.SortedSet<String> AS_TURNED = new java.util.TreeSet<>();
	/** Worlds that differ, but whose every step the original takes from the same printed state in some place. */
	private static final java.util.SortedSet<String> BY_STEP = new java.util.TreeSet<>();
	/** The worlds that may be in {@link #BY_STEP} in the full run; a sample has none. */
	private static final List<String> BY_STEP_PINNED = List.of(
			"floor 118", "floor 148", "floor 174", "floor 203", "floor 238", "floor 408",
			"floor 557", "floor 584", "floor 935", "floor 1462", "floor 1653", "floor 2126",
			"floor 2236", "floor 2468", "floor 2725", "floor 2852", "floor 2860", "floor-cables 1788",
			"floor-cables 2014");
	/** The {@link #digest} of the names in {@link #AS_TURNED}, in the full run and in a sample. */
	private static final String AS_TURNED_PINNED = "581-4633eb83919619fb";
	private static final String AS_TURNED_PINNED_SAMPLE = "13-015a8096fc563949";
	/** Whether no wire changes elsewhere in the original's world, so that its search keeps what a transceiver left in it. */
	private static boolean quiet;
	/** How many places a world that differs is played in, at most. */
	private static final int PLACES = 512;

	/**
	 * Plays one world on both sides. The original tells the places around a change by their coordinates and keeps those a
	 * flood changed in a hash set, so what a gate reads inside one change can hang on where the build stands and which way
	 * it faces. A world that differs is played again with the original's side turned and moved. It is set apart only when
	 * the original does all that ours does in one of those places, or when it takes each step of ours in one of them: from
	 * the same printed state of every gate and wire, by the same event, to the same printed state. A step it takes nowhere
	 * is a difference. What is not printed (the next channels of a transceiver, the settings of a counter, the place of a
	 * sequencer, the random numbers, the original's search queue) may not have been the same, so these worlds are pinned
	 * by name.
	 */
	private static void play(String name, long seed, Consumer<Net> world) {
		if (wrong != null && differences > beforeWrong) {
			return; // Seen already.
		}
		Net net = new Net(name, seed, 0, 0);
		world.accept(net);
		ticks += net.ticked;
		if (net.first == null) {
			return;
		}
		if (quiet) {
			differences += net.found;
			return;
		}
		java.util.BitSet unseen = new java.util.BitSet();
		unseen.set(0, net.own.size());
		clearSeen(unseen, net, net);
		for (int place = 1; place < PLACES && (place < 12 || !unseen.isEmpty()); place++) {
			Net other = new Net(name, seed, place & 3, place >> 2);
			world.accept(other);
			if (other.first == null) {
				setApart(AS_TURNED, name);
				return;
			}
			clearSeen(unseen, net, other);
		}
		if (unseen.isEmpty()) {
			setApart(BY_STEP, name);
			System.out.println("  set apart step by step:\n" + net.first);
			return;
		}
		differences += unseen.cardinality();
		System.out.println("  DIFFERENT, a step the original takes nowhere, number " + unseen.nextSetBit(0) + ":\n" + net.first);
	}

	private static void setApart(java.util.Set<String> worlds, String name) {
		if (!worlds.add(name) && wrong == null) {
			throw new IllegalStateException("two worlds with one name: " + name);
		}
	}

	/** One short text for a set of names. */
	private static String digest(java.util.SortedSet<String> names) {
		try {
			byte[] hash = java.security.MessageDigest.getInstance("SHA-256")
					.digest(String.join("\n", names).getBytes(java.nio.charset.StandardCharsets.UTF_8));
			return names.size() + "-" + java.util.HexFormat.of().formatHex(hash, 0, 8);
		} catch (java.security.NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Which worlds are set apart is fixed, as their seeds are: one more, one less or another one is to be explained. */
	private static void worldsPinned(String what, java.util.SortedSet<String> worlds, String pin) {
		String digest = digest(worlds);
		System.out.println("known, " + what + ": " + digest + ", pinned at " + pin);
		if (!digest.equals(pin)) {
			System.out.println("  NOT THE PINNED WORLDS, now: " + worlds);
			differences++;
		}
	}

	/** Strikes out the steps of ours that the original took in one place. */
	private static void clearSeen(java.util.BitSet unseen, Net ours, Net other) {
		for (int step = unseen.nextSetBit(0); step >= 0; step = unseen.nextSetBit(step + 1)) {
			if (ours.own.get(step).equals(other.theirs.get(step))
					&& (step == 0 || ours.own.get(step - 1).equals(other.theirs.get(step - 1)))) {
				unseen.clear(step);
			}
		}
	}

	/** Every gate and wire that is not as the original's at the first difference. */
	private static String differing(Net net) {
		StringBuilder text = new StringBuilder();
		int entry = 0;
		for (SignalWorld.Cell cell : net.nodes.keySet()) {
			String theirs = net.theirs.get(net.firstAt).get(entry);
			String own = net.own.get(net.firstAt).get(entry++);
			if (!theirs.equals(own)) {
				text.append("\n    ").append(cell).append("\n      original ").append(theirs).append("\n      ours     ").append(own);
			}
		}
		return text.toString();
	}

	/** A wire that changes far away, between any two gates of a tick: the original has one queue for the whole game. */
	private static final class Elsewhere extends TileExtended {
		@Override
		public int getBlockID() {
			return 0;
		}

		@Override
		public void tick() {
			if (!quiet) {
				RedPowerLib.updateCurrent(world, 0, -50, 0);
			}
		}
	}

	private static final class Wire implements SignalNode.Wire {
		final TileWiring tile;
		final WireKind kind;
		final int[] strengths = new int[17];

		Wire(TileWiring tile) {
			this.tile = tile;
			kind = tile instanceof TileRedwire ? WireKind.RED_ALLOY : tile instanceof TileCable ? WireKind.CABLE : WireKind.INSULATED;
		}

		String original() {
			StringBuilder text = new StringBuilder();
			for (int channel = kind == WireKind.CABLE ? 1 : 0; channel <= (kind == WireKind.CABLE ? 16 : 0); channel++) {
				text.append(' ').append(((eloraam.core.IRedPowerWiring) tile).getCurrentStrength(-1, channel));
			}
			return text.toString();
		}

		String ours() {
			StringBuilder text = new StringBuilder();
			for (int channel = kind == WireKind.CABLE ? 1 : 0; channel <= (kind == WireKind.CABLE ? 16 : 0); channel++) {
				text.append(' ').append(strengths[channel]);
			}
			return text.toString();
		}

		@Override
		public WireKind kind() {
			return kind;
		}

		@Override
		public int offered() {
			return WireMask.offered(kind, tile.ConSides, false, 0, 0, 0);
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
			return (kind.channels(kind == WireKind.INSULATED ? COLOUR : -1) >> channel & 1) == 0 ? -1 : kind == WireKind.CABLE ? channel : 0;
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

	/** One gate of the original and our machine for it, which reads and tells as the part that hosts it in the game. */
	private static class Gate implements SignalNode, GatePort {
		final Net net;
		final SignalWorld.Cell cell;
		final GateKind kind;
		final TileLogic tile;
		final int face;
		final int rotation;
		GateMachine machine;
		boolean late;

		Gate(Net net, SignalWorld.Cell cell, GateKind kind, TileLogic tile, int face, int rotation) {
			this.net = net;
			this.cell = cell;
			this.kind = kind;
			this.tile = tile;
			this.face = face;
			this.rotation = rotation;
			machine = new GateMachine(kind, this);
		}

		int places(int locals) {
			return FaceFrame.places(face, rotation, locals);
		}

		void reload() {
			GateState old = machine.state();
			machine = new GateMachine(kind, this);
			machine.state(new GateState(old.inputs(), old.outputs(), old.flags(), old.config(), old.tickAt(), old.start(), old.interval(),
					old.count(), old.max(), old.up(), old.down(), old.strengths(), old.bus()));
		}

		void config(int value) {
			tile.setPartRotation(tile.Rotation >> 2, true, value);
			machine.config(value);
			net.check("config " + value);
		}

		void click() {
			tile.onPartActivateSide(new PlayerEntity(), tile.Rotation >> 2, 0);
			machine.click(false);
			net.check("click");
		}

		void interval(int ticks) {
			((TileLogicPointer) tile).SetInterval(ticks);
			ClockRules rule = kind == GateKind.TIMER ? ClockRules.TIMER : kind == GateKind.SEQUENCER ? ClockRules.SEQUENCER : ClockRules.STATE_CELL;
			machine.state(rule.withShown(machine.state(), ticks));
			net.check("interval " + ticks);
		}

		private TileLogicStorage.LogicStorageCounter counter() {
			return (TileLogicStorage.LogicStorageCounter)
					((TileLogicStorage) tile).getLogicStorage(TileLogicStorage.LogicStorageCounter.class);
		}

		void settings(int max, int up, int down) {
			counter().CountMax = max;
			counter().Inc = up;
			counter().Dec = down;
			machine.state(new CounterRule().withSettings(machine.state(), max, up, down));
			net.check("settings " + max + " " + up + " " + down);
		}

		String original() {
			StringBuilder text = new StringBuilder(kind.id()).append(' ').append(sides(lit(0)));
			int inputs = switch (kind) {
				case RS_LATCH -> tile.PowerState & 5;
				case SEQUENCER -> 0;
				case INVERT_CELL, NON_INVERT_CELL -> tile.PowerState != 0 ? FRONT | BACK : 0;
				default -> tile.PowerState;
			};
			int joins = joins();
			for (int local = RIGHT; local <= FRONT; local <<= 1) {
				// The engine gives a gate nothing on a side that joins nothing.
				if ((joins & local) == 0 && (inputs & local) != 0 && net.nodes.containsKey(cell.at(FaceFrame.worldFace(face, rotation, local)))) {
					inputs &= ~local;
					turnedOffShown++;
				}
			}
			text.append(" flags=").append(kind.family() == GateKind.Family.TABLE ? tile.Powered ? 1 : 0
					: (tile.Powered ? GateState.POWERED : 0) | (tile.Disabled ? GateState.DISABLED : 0) | (tile.Active ? GateState.ACTIVE : 0));
			text.append(" inputs=").append(sides(inputs)).append(" joins=").append(sides(joins));
			text.append(" due=").append(tile.isTickScheduled() ? hidden(DUE, tile) - net.world.time : "no");
			text.append(" count=").append(kind == GateKind.COUNTER ? counter().Count : 0);
			if (tile instanceof TileLogicPointer pointer) {
				text.append(" interval=").append(pointer.interval);
				text.append(" since=").append(kind == GateKind.SEQUENCER ? 0 : net.world.time - hidden(STARTED, tile));
			}
			if (tile instanceof TileLogicArray array) {
				text.append(" nets=").append(array.PowerVal1).append(' ').append(array.PowerVal2);
			} else if (tile instanceof TileLogicAdv) {
				for (int channel = 1; channel <= 16; channel++) {
					text.append(' ').append(sides(lit(channel)));
				}
			}
			return text.toString();
		}

		/** The sides on which the original's tile joins anything. */
		int joins() {
			return RedPowerLib.mapConToRot(tile.getConnectableMask(), tile.Rotation);
		}

		private int ourJoins() {
			int joins = 0;
			for (int local = RIGHT; local <= FRONT; local <<= 1) {
				joins |= machine.sideClass(local) < 0 ? 0 : local;
			}
			return joins;
		}

		private int lit(int channel) {
			return RedPowerLib.mapConToRot(tile.getPoweringMask(channel), tile.Rotation);
		}

		String ours() {
			GateState state = machine.state();
			StringBuilder text = new StringBuilder(kind.id()).append(' ').append(sides(machine.outputs()));
			text.append(" flags=").append(kind.family() == GateKind.Family.TABLE ? machine.outputs() != 0 ? 1 : 0 : state.flags());
			text.append(" inputs=").append(sides(state.inputs())).append(" joins=").append(sides(ourJoins()));
			text.append(" due=").append(state.tickAt() != GateState.NO_TICK ? state.tickAt() - net.world.time : "no");
			text.append(" count=").append(state.count());
			if (tile instanceof TileLogicPointer) {
				text.append(" interval=").append(state.interval());
				text.append(" since=").append(kind == GateKind.SEQUENCER ? 0 : net.world.time - state.start());
			}
			if (tile instanceof TileLogicArray) {
				text.append(" nets=").append(machine.strength(0, 0)).append(' ').append(machine.strength(1, 0));
			} else if (tile instanceof TileLogicAdv) {
				for (int channel = 1; channel <= 16; channel++) {
					text.append(' ').append(sides(machine.powering(channel)));
				}
			}
			return text.toString();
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
		public int connectClass(int side) {
			for (int local = RIGHT; local <= FRONT; local <<= 1) {
				if (FaceFrame.worldFace(face, rotation, local) == side) {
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
			int powering = machine.powering(channel);
			return places(wrong == Wrong.FEEDS_BOTH && kind.family() == GateKind.Family.ARRAY && powering != 0 ? 15 : powering);
		}

		@Override
		public void inputChanged() {
			machine.inputChanged();
		}

		@Override
		public int input(int locals, int channel) {
			int lit = 0;
			for (int local = RIGHT; local <= FRONT; local <<= 1) {
				if ((locals & local) == 0) {
					continue;
				}
				int side = FaceFrame.worldFace(face, rotation, local);
				SignalWorld.Cell beside = cell.at(side);
				boolean powered = net.nodes.containsKey(beside) ? SignalEngine.powered(net, cell, places(local), channel) > 0
						: channel == 0 && (net.leverOn(beside) || net.id(beside) == STONE && net.strong(beside, side ^ 1, true));
				lit |= powered ? local : 0;
			}
			return lit;
		}

		@Override
		public void outputsChanged() {
			if (wrong == Wrong.LATE_WIRES) {
				late = true;
			} else {
				net.tellFrom(cell);
			}
		}

		@Override
		public void stateChanged() {
		}

		@Override
		public long now() {
			return net.world.time;
		}

		@Override
		public long dayTime() {
			return net.world.time;
		}

		@Override
		public int random(int bound) {
			return net.random.nextInt(bound);
		}

		@Override
		public int light() {
			return net.world.light;
		}
	}

	private static final class WireGate extends Gate implements SignalNode.Wire {
		WireGate(Net net, SignalWorld.Cell cell, GateKind kind, TileLogic tile, int face, int rotation) {
			super(net, cell, kind, tile, face, rotation);
		}

		@Override
		public WireKind kind() {
			return machine.wireKind();
		}

		@Override
		public int[] nets() {
			int[] nets = machine.nets();
			for (int i = 0; i < nets.length; i++) {
				nets[i] = places(nets[i]);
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

	/** Levers, clicks, configurations, screens and light at random, with a save and a load in the middle. */
	private static void walk(Net net, Random events, int length) {
		int calm = 1 + events.nextInt(8);
		for (int tick = 0; tick < length; tick++) {
			if (events.nextInt(calm) == 0) {
				Gate gate = net.gates.get(events.nextInt(net.gates.size()));
				int what = events.nextInt(24);
				if (what == 0 && gate.kind.configs() > 0) {
					gate.config(events.nextInt(gate.kind.configs()));
				} else if (what == 1 && (gate.kind == GateKind.TOGGLE_LATCH || gate.kind == GateKind.REPEATER)) {
					gate.click();
				} else if (what == 2 && gate.kind.family() == GateKind.Family.CLOCK) {
					gate.interval(4 + events.nextInt(20));
				} else if (what == 2 && gate.kind == GateKind.COUNTER) {
					gate.settings(1 + events.nextInt(6), 1 + events.nextInt(3), 1 + events.nextInt(3));
				} else if (what == 3) {
					net.world.light = events.nextInt(16);
				} else if (!net.levers.isEmpty()) {
					SignalWorld.Cell lever = net.levers.get(events.nextInt(net.levers.size()));
					net.set(lever, !net.leverOn(lever));
				}
			}
			net.tick();
			if (tick == length / 2) {
				net.reload();
			}
		}
	}

	private static void alone(int walks, int length, int wires, GateKind... kinds) {
		for (GateKind kind : kinds) {
			for (int config = 0; config < Math.max(1, kind.configs()); config++) {
				for (int walk = 0; walk < walks; walk++) {
					int chosen = config;
					int seed = walk;
					play("star-" + wires + "-" + kind.id() + " config " + config + " walk " + walk, walk, net -> {
						Gate gate;
						if (wires == 0) {
							gate = net.gate(at(0, 1, 0), kind, 0, seed & 3);
							for (int side = 2; side < 6; side++) {
								net.lever(at(0, 1, 0).at(side));
							}
						} else {
							gate = net.star(at(0, 1, 0), kind, seed & 3, wires);
						}
						net.start();
						if (chosen > 0) {
							gate.config(chosen);
						}
						walk(net, new Random(seed * 31L + chosen), length);
					});
				}
			}
		}
	}

	/** Every kind beside every kind, no wire between them, each side against each side. */
	private static void touching(int length) {
		for (GateKind one : GateKind.values()) {
			for (GateKind other : GateKind.values()) {
				for (int turn = 0; turn < 16; turn++) {
					int turned = turn;
					play("touching-" + one.id() + "-" + other.id() + " turn " + turn, turn, net -> {
						net.gate(at(0, 1, 0), one, 0, turned & 3);
						net.gate(at(1, 1, 0), other, 0, turned >> 2);
						for (int[] lever : new int[][] {{-1, 0}, {0, 1}, {0, -1}, {2, 0}, {1, 1}, {1, -1}}) {
							net.lever(at(lever[0], 1, lever[1]));
						}
						net.start();
						walk(net, new Random(turned), length);
					});
				}
			}
		}
	}

	/** The latch in modes 0 and 1 between two lines of wire, with a pulse on one, on the other and on both. */
	private static void latchBetweenWires() {
		for (int mode = 0; mode < 2; mode++) {
			for (int wires = 0; wires < 4; wires++) {
				for (int length : LENGTHS) {
					for (int which = 1; which < 4; which++) {
						latchPulses(mode, wires, length, which);
					}
				}
			}
		}
	}

	private static void latchPulses(int mode, int wires, int length, int which) {
		play("latch-mode-" + mode + " wires " + wires + " length " + length + " levers " + which, length, net -> {
			Gate latch = net.gate(at(0, 1, 0), GateKind.RS_LATCH, 0, 0);
			int right = FaceFrame.worldFace(0, 0, RIGHT);
			if (wires == 0) {
				net.lever(at(0, 1, 0).at(right));
				net.lever(at(0, 1, 0).at(right ^ 1));
			} else {
				net.line(at(0, 1, 0), right, wires, false);
				net.line(at(0, 1, 0), right ^ 1, wires, false);
			}
			net.start();
			latch.config(mode);
			net.run(6);
			for (int pulse = 0; pulse < 4; pulse++) {
				StringBuilder lit = new StringBuilder(sides(latch.machine.outputs())).append(" |");
				// One side, then the other, or both at once.
				int levers = which == 3 ? 3 : pulse % 2 == 0 ? which : 3 - which;
				for (int i = 0; i < 2; i++) {
					if ((levers >> i & 1) != 0) {
						net.set(net.levers.get(i), true);
					}
				}
				lit.append(' ').append(sides(latch.machine.outputs())).append(" |");
				for (int tick = 0; tick < 14; tick++) {
					if (tick == length) {
						for (int i = 0; i < 2; i++) {
							if ((levers >> i & 1) != 0) {
								net.set(net.levers.get(i), false);
							}
						}
					}
					net.tick();
					lit.append(' ').append(sides(latch.machine.outputs()));
					if (tick == 0 && pulse == 1) {
						net.reload();
					}
				}
				if (wires == 2 && which == 2 && length == 3 && pulse == 0) {
					System.out.println("  latch mode " + mode + ", wires on both inputs, a pulse of 3 on the dark one: " + lit);
				}
			}
		});
	}

	private static void named() {
		// A timer that feeds 20 wires.
		for (int local : new int[] {RIGHT, LEFT, FRONT}) {
			play("timer-20 side " + local, 0, net -> {
				Gate timer = net.gate(at(0, 1, 0), GateKind.TIMER, 0, 0);
				net.line(at(0, 1, 0), FaceFrame.worldFace(0, 0, local), 20, false);
				net.start();
				net.run(90);
				net.reload();
				net.run(90);
				timer.interval(4);
				net.run(60);
				net.set(net.levers.get(0), true);
				net.run(30);
				net.set(net.levers.get(0), false);
				net.run(30);
			});
		}
		// Two array cells in a row, on each axis.
		for (GateKind one : List.of(GateKind.NULL_CELL, GateKind.INVERT_CELL, GateKind.NON_INVERT_CELL)) {
			for (GateKind other : List.of(GateKind.NULL_CELL, GateKind.INVERT_CELL, GateKind.NON_INVERT_CELL)) {
				for (int turn = 0; turn < 16; turn++) {
					int turned = turn;
					play("cells-in-a-row-" + one.id() + "-" + other.id() + " turn " + turn, turn, net -> {
						net.gate(at(0, 1, 0), one, 0, turned & 3);
						net.gate(at(1, 1, 0), other, 0, turned >> 2);
						net.line(at(0, 1, 0), 4, 2, false);
						net.line(at(1, 1, 0), 5, 2, false);
						for (int x = 0; x < 2; x++) {
							net.line(at(x, 1, 0), 2, 2, false);
							net.line(at(x, 1, 0), 3, 2, false);
						}
						net.start();
						walk(net, new Random(turned), 120);
					});
				}
			}
		}
		// A transceiver between two cables, both inputs lit, the signal come and gone.
		for (int config = 0; config < 2; config++) {
			for (int from : new int[] {BACK, FRONT}) {
				int chosen = config;
				play("transceiver config " + config + " from " + from, 0, net -> {
					Gate gate = net.star(at(0, 1, 0), GateKind.BUS_TRANSCEIVER, 0, 3);
					net.start();
					gate.config(chosen);
					// The levers are in the order of the sides.
					net.set(net.levers.get(0), true);
					net.set(net.levers.get(2), true);
					net.run(3);
					SignalWorld.Cell source = net.levers.get(from == BACK ? 1 : 3);
					net.set(source, true);
					net.run(5);
					net.reload();
					net.run(5);
					net.set(source, false);
					net.run(20);
					System.out.println("  transceiver, both inputs lit, 20 ticks after the signal is gone it feeds: "
							+ sides(gate.machine.powering(COLOUR + 1)));
					net.reload();
					net.run(10);
					net.set(net.levers.get(chosen), false);
					net.run(10);
				});
			}
		}
		// A lever beside a null cell.
		play("lever-beside-null-cell", 0, lever -> {
			Gate cell = lever.gate(at(0, 1, 0), GateKind.NULL_CELL, 0, 0);
			lever.lever(at(0, 1, 0).at(FaceFrame.worldFace(0, 0, BACK)));
			lever.wire(at(0, 1, 0).at(FaceFrame.worldFace(0, 0, FRONT)), new TileRedwire(), 0);
			lever.start();
			lever.set(lever.levers.get(0), true);
			System.out.println("  a lever beside a null cell: its net " + cell.machine.strength(0, 0));
			lever.reload();
			lever.run(5);
			lever.set(lever.levers.get(0), false);
			lever.run(5);
		});
	}

	/** A gate on the floor beside a lit gate on every face, in every rotation; then the same gate through stone. */
	private static void otherFaces() {
		int[] crossed = {0};
		for (int side = 2; side < 6; side++) {
			for (int face = 0; face < 6; face++) {
				for (int rotation = 0; rotation < 4; rotation++) {
					int from = side;
					int other = face;
					int turned = rotation;
					play("gate-on-face-" + face + " side " + side + " rotation " + rotation, 0, net -> {
						Gate reader = net.gate(at(0, 5, 0), GateKind.BUFFER, 0, 0);
						Gate lit = net.gate(at(0, 5, 0).at(from), GateKind.NOT, other, turned);
						net.start();
						net.run(12);
						boolean toward = (lit.places(lit.machine.outputs()) & WireMask.toward(from ^ 1)) != 0;
						crossed[0] += toward && other != 0 && reader.machine.state().inputs() == 0 ? 1 : 0;
						net.reload();
						net.run(4);
					});
				}
			}
		}
		System.out.println("  lit gates on another face that point at the gate, and are not read: " + crossed[0]);
		for (GateKind kind : GateKind.values()) {
			for (int rotation = 0; rotation < 4; rotation++) {
				int turned = rotation;
				play("through-stone-" + kind.id() + " rotation " + rotation, rotation, net -> {
					net.gate(at(0, 1, 0), kind, 0, turned);
					for (int side = 2; side < 6; side++) {
						net.stone(at(0, 1, 0).at(side));
						net.lever(at(0, 1, 0).at(side).at(1));
					}
					net.gate(at(2, 1, 0), GateKind.BUFFER, 0, 0);
					net.wire(at(2, 1, 0).at(5), new TileRedwire(), 0);
					net.start();
					walk(net, new Random(turned), 120);
				});
			}
		}
	}

	/** Floors of gates, wires and levers drawn at random. */
	private static void floors(int floors, boolean cables, int length) {
		for (int floor = 0; floor < floors; floor++) {
			int number = floor;
			play((cables ? "floor-cables " : "floor ") + floor, floor, net -> {
				Random draw = new Random(number * 7L + (cables ? 1 : 0));
				int size = 3 + draw.nextInt(3);
				for (int x = 0; x < size; x++) {
					for (int z = 0; z < size; z++) {
						SignalWorld.Cell cell = at(x, 1, z);
						int what = draw.nextInt(10);
						if (what < 3) {
							net.gate(cell, GateKind.values()[draw.nextInt(cables ? 25 : 24)], 0, draw.nextInt(4));
						} else if (what < 7) {
							int wire = draw.nextInt(cables ? 4 : 1);
							net.wire(cell, wire == 0 ? new TileRedwire() : wire == 1 ? new TileInsulatedWire() : new TileCable(), 0);
						} else if (what < 9) {
							net.lever(cell);
						}
					}
				}
				if (!net.gates.isEmpty()) {
					net.start();
					walk(net, draw, length);
				}
			});
		}
	}

	/** A transceiver placed beside cables and inputs already lit, in each configuration. */
	private static void placedLast() {
		for (int lit = 0; lit < 16; lit++) {
			int levers = lit;
			play("placed-last " + lit, 0, net -> {
				for (int side = 2; side < 6; side++) {
					if (side < 4) {
						net.lever(at(0, 1, 0).at(side));
					} else {
						net.line(at(0, 1, 0), side, 1, true);
					}
				}
				for (int i = 0; i < 4; i++) {
					if ((levers >> i & 1) != 0) {
						net.set(net.levers.get(i), true);
					}
				}
				Gate gate = net.gate(at(0, 1, 0), GateKind.BUS_TRANSCEIVER, 0, 0);
				int after = 0;
				for (int tick = 1; tick <= 20; tick++) {
					net.tick();
					after = after == 0 && gate.lit(COLOUR + 1) != 0 ? tick : after;
				}
				if (levers == 15 && net.turn == 0 && net.shift == 0) {
					System.out.println("  placed beside lit cables with both inputs lit, the original feeds after " + after + " ticks");
				}
				net.reload();
				net.run(10);
			});
		}
	}

	/**
	 * The original has one search queue for the whole game, and a transceiver leaves cables in it. With no wire changing
	 * anywhere, they are still there at its next tick and a tick it would ask for is not asked. Ours has no such queue.
	 */
	private static void aloneInTheGame() {
		long before = differences;
		long beforeTicks = ticks;
		quiet = true;
		alone(40, 200, 3, GateKind.BUS_TRANSCEIVER);
		quiet = false;
		long apart = differences - before;
		differences = before;
		ticks = beforeTicks;
		pinned("ticks apart, of a transceiver with no other wire changing in the whole game", apart, 98);
	}

	/** What is counted apart may not grow: the seeds are fixed, so more than the pin is a change of ours to explain. */
	private static void pinned(String what, long count, long pin) {
		System.out.println("known, " + what + ": " + count + ", pinned at " + pin);
		if (count > pin) {
			System.out.println("  MORE THAN THE PIN");
			differences += count - pin;
		}
	}

	private static void nets(boolean sample) {
		part("latch in modes 0 and 1 between wires", Compare::latchBetweenWires);
		part("timer and 20 wires, cells in a row, transceiver, null cell", Compare::named);
		part("every gate, levers beside it", () -> alone(sample ? 4 : 40, 200, 0, GateKind.values()));
		part("every gate, a wire on each side", () -> alone(sample ? 4 : 40, 200, 1, GateKind.values()));
		part("every gate, three wires on each side", () -> alone(sample ? 4 : 40, 200, 3, GateKind.values()));
		part("gates that touch", () -> touching(sample ? 10 : 80));
		part("a transceiver placed last", Compare::placedLast);
		part("other faces, and through stone", Compare::otherFaces);
		part("floors at random", () -> floors(sample ? 50 : 3000, false, 120));
		part("floors at random, with cables", () -> floors(sample ? 50 : 3000, true, 120));
		aloneInTheGame();
		worldsPinned("worlds in which the original does as ours when the same build is turned or moved", AS_TURNED,
				sample ? AS_TURNED_PINNED_SAMPLE : AS_TURNED_PINNED);
		worldsPinned("worlds in which the original takes every step of ours, each in some place", BY_STEP,
				digest(new java.util.TreeSet<>(sample ? List.of() : BY_STEP_PINNED)));
		System.out.println("known, not of the machine: readings of a side turned off, lit by a wire or gate beside it: "
				+ turnedOffShown);
	}

	/** Runs the machines under each wrong host and says whether it is seen. */
	private static boolean wrongHostsAreCaught() {
		boolean caught = true;
		for (Wrong each : Wrong.values()) {
			long before = differences;
			beforeWrong = before;
			reports = false;
			wrong = each;
			if (each == Wrong.LATE_WIRES) {
				quiet(Compare::latchBetweenWires);
			} else {
				quiet(Compare::named);
			}
			wrong = null;
			reports = true;
			long seen = differences - before;
			differences = before;
			System.out.println("planted, " + (each == Wrong.LATE_WIRES ? "the gate reads its inputs before the wires followed it"
					: "an array cell feeds its own two networks") + ": " + (seen > 0 ? "caught" : "NOT CAUGHT"));
			caught &= seen > 0;
		}
		return caught;
	}

	private static void quiet(Runnable run) {
		java.io.PrintStream out = System.out;
		System.setOut(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
		try {
			run.run();
		} finally {
			System.setOut(out);
		}
	}

	private static void part(String name, Runnable part) {
		long ticksBefore = ticks;
		long differencesBefore = differences;
		part.run();
		System.out.println(name + ": ticks=" + (ticks - ticksBefore) + " differences=" + (differences - differencesBefore));
	}

	public static void main(String[] args) {
		boolean sample = args.length > 0 && args[0].equals("--sample");
		// The two blocks take their numbers when these classes load.
		if (eloraam.RedPowerBase.blockMicro == null || eloraam.RedPowerLogic.blockLogic == null) {
			throw new IllegalStateException();
		}
		Classes.add();
		for (Kind kind : Kind.values()) {
			part("pulses, " + kind, () -> pulses(kind, sample));
			part("walks, " + kind, () -> walk(kind, sample ? 100 : 1000));
		}
		part("synchroniser lock", Compare::synchroniserLock);
		part("latch through its modes", Compare::latchModes);
		part("state cell", Compare::stateCell);
		part("sequencer, two days", Compare::sequencer);
		boolean caught = wrongRulesAreCaught();
		nets(sample);
		caught &= wrongHostsAreCaught();
		System.out.println("total: ticks=" + ticks + " differences=" + differences);
		if (differences > 0 || !caught) {
			System.exit(1);
		}
	}
}
