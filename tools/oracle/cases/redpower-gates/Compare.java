import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

import com.goodoldtimes.redpower.logic.ClockRules;
import com.goodoldtimes.redpower.logic.CounterRule;
import com.goodoldtimes.redpower.logic.EdgeRules;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.logic.LatchRule;

import eloraam.core.RedPowerLib;
import eloraam.logic.TileLogic;
import eloraam.logic.TileLogicPointer;
import eloraam.logic.TileLogicSimple;
import eloraam.logic.TileLogicStorage;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.world.World;

/**
 * Each gate with memory of the original, alone in a fake world with a lever on each side, beside our rule under a small
 * host that calls it as {@link GateState.Rule} says. The same levers move, with the same random numbers. Compared after
 * every event and every tick: the lit sides, the three flags, the inputs kept, whether a tick is pending, the count.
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
		for (Kind kind : Kind.values()) {
			part("pulses, " + kind, () -> pulses(kind, sample));
			part("walks, " + kind, () -> walk(kind, sample ? 100 : 1000));
		}
		part("synchroniser lock", Compare::synchroniserLock);
		part("latch through its modes", Compare::latchModes);
		part("state cell", Compare::stateCell);
		part("sequencer, two days", Compare::sequencer);
		boolean caught = wrongRulesAreCaught();
		System.out.println("total: ticks=" + ticks + " differences=" + differences);
		if (differences > 0 || !caught) {
			System.exit(1);
		}
	}
}
