package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.GateState.ACTIVE;
import static com.goodoldtimes.redpower.logic.GateState.BACK;
import static com.goodoldtimes.redpower.logic.GateState.DISABLED;
import static com.goodoldtimes.redpower.logic.GateState.EMPTY;
import static com.goodoldtimes.redpower.logic.GateState.FRONT;
import static com.goodoldtimes.redpower.logic.GateState.LEFT;
import static com.goodoldtimes.redpower.logic.GateState.NO_TICK;
import static com.goodoldtimes.redpower.logic.GateState.POWERED;
import static com.goodoldtimes.redpower.logic.GateState.RIGHT;

import java.util.function.IntUnaryOperator;

/** The gates with a pointer. A change of an input is taken at once, also while the pending tick is due. */
public enum ClockRules implements GateState.Rule {
	/**
	 * Lights RIGHT, LEFT and FRONT for 2 ticks at every interval. POWERED: the pulse. DISABLED: an input holds it;
	 * the count starts again once none is lit. The count starts at time 0, so a timer just placed beats at once.
	 */
	TIMER(RIGHT | BACK | LEFT, EMPTY.withInterval(38)) {
		@Override
		public int lit(GateState state) {
			return state.is(POWERED) && !state.is(DISABLED) ? RIGHT | LEFT | FRONT : 0;
		}

		@Override
		public boolean runs(GateState state) {
			return !state.is(POWERED) && !state.is(DISABLED);
		}

		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			GateState next = state.withInputs(inputs);
			if (state.is(DISABLED)) {
				return inputs == 0 ? next.withFlags(0).withStart(now) : next;
			}
			return state.is(POWERED) || inputs == 0 ? next : next.with(DISABLED, true);
		}

		@Override
		GateState tick(GateState state, int inputs, long now) {
			if (!state.is(POWERED)) {
				return onInput(state, inputs, now);
			}
			if (!state.is(DISABLED)) {
				// The count starts at the end of the pulse. What is lit may be the wire of the pulse itself.
				GateState next = state.withInputs(inputs).withStart(now);
				return inputs == 0 ? next.with(POWERED, false) : next.with(DISABLED, true).ask(now, PULSE);
			}
			GateState next = onInput(state, inputs, now);
			return next.with(POWERED, false);
		}

		@Override
		public GateState eachTick(GateState state, long now, long dayTime) {
			return state.flags() == 0 ? count(state, now) : state;
		}

		@Override
		public int shown(GateState state) {
			return state.interval() + PULSE;
		}

		@Override
		public GateState withShown(GateState state, int ticks) {
			return state.withInterval(ticks - PULSE);
		}
	},

	/**
	 * Lights one side at a time and goes on to the next at every interval, in one of two directions. It has no input
	 * and no memory: the side comes from the day clock, so with an interval of 6000 it follows the sun.
	 */
	SEQUENCER(0, EMPTY.withInterval(40).withOutputs(RIGHT)) {
		@Override
		public int lit(GateState state) {
			return state.outputs();
		}

		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			return state;
		}

		@Override
		GateState tick(GateState state, int inputs, long now) {
			return state;
		}

		@Override
		public GateState eachTick(GateState state, long now, long dayTime) {
			int step = (int) Math.floorMod(Math.floorDiv(dayTime + DAWN, (long) Math.max(1, state.interval())), 4L);
			int lit = 1 << (state.config() == 1 ? 3 - step : step + 3 & 3);
			return lit == state.outputs() ? state : state.withOutputs(lit);
		}
	},

	/**
	 * BACK starts it (POWERED); 2 ticks later LEFT is lit for the interval (ACTIVE), then FRONT for 2 ticks (both).
	 * RIGHT or BACK lit holds the count at zero (DISABLED). The other configuration trades RIGHT and LEFT.
	 */
	STATE_CELL(RIGHT | BACK | LEFT, EMPTY.withInterval(40).withFlags(DISABLED)) {
		@Override
		public int lit(GateState state) {
			if (!state.is(ACTIVE)) {
				return 0;
			}
			return state.is(POWERED) ? FRONT : state.config() == 0 ? LEFT : RIGHT;
		}

		@Override
		public boolean runs(GateState state) {
			return state.is(ACTIVE) && !state.is(POWERED) && !state.is(DISABLED);
		}

		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			boolean held = (inputs & (BACK | (state.config() == 0 ? RIGHT : LEFT))) != 0;
			GateState next = state.withInputs(inputs).with(DISABLED, held);
			if (state.is(DISABLED) && !held) {
				next = next.withStart(now);
			}
			boolean starts = !state.is(ACTIVE) && !state.is(POWERED) && (inputs & BACK) != 0;
			return starts ? next.with(POWERED, true).ask(now, PULSE) : next;
		}

		@Override
		GateState tick(GateState state, int inputs, long now) {
			if (!state.is(POWERED)) {
				return state;
			}
			GateState next = state.with(POWERED, false);
			return state.is(ACTIVE) ? next.with(ACTIVE, false) : next.with(ACTIVE, true).withStart(now);
		}

		@Override
		public GateState eachTick(GateState state, long now, long dayTime) {
			return state.flags() == ACTIVE ? count(state, now) : state;
		}
	};

	/** How long a pulse lasts, and how long a state cell takes to start. */
	private static final int PULSE = 2;
	/** The shortest interval kept; the screen shows 4 or more. */
	private static final int SHORTEST_KEPT = 2;
	/** What the sequencer adds to the day clock. */
	private static final int DAWN = 6000;

	private final int inputSides;
	private final GateState placed;

	ClockRules(int inputSides, GateState placed) {
		this.inputSides = inputSides;
		this.placed = placed;
	}

	/** What the pending tick does, but for the lit sides. */
	abstract GateState tick(GateState state, int inputs, long now);

	/** Whether the pointer moves, from one frame to the next ({@code TileLogicPointer.java:302-350}). */
	public boolean runs(GateState state) {
		return true;
	}

	/** The interval as the screen shows it. */
	public int shown(GateState state) {
		return state.interval();
	}

	/** The state with the interval a player chose on the screen. */
	public GateState withShown(GateState state, int ticks) {
		return state.withInterval(ticks);
	}

	@Override
	public GateState placed() {
		return placed;
	}

	@Override
	public int inputSides() {
		return inputSides;
	}

	@Override
	public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
		return relit(tick(state.withTickAt(NO_TICK), inputs, now));
	}

	/** Goes on counting: at the end of the interval, the pulse. A start ahead of a clock set back is brought to it. */
	GateState count(GateState state, long now) {
		GateState next = state.withInterval(Math.max(SHORTEST_KEPT, state.interval()))
				.withStart(Math.min(state.start(), now));
		return next.start() + next.interval() <= now ? relit(next.with(POWERED, true)).ask(now, PULSE) : next;
	}
}
