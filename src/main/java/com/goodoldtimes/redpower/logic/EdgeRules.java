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

/** The gates that answer to a change of an input, not to its level. */
public enum EdgeRules implements GateState.Rule {
	/**
	 * A rise of BACK lights FRONT at once, for 2 ticks. POWERED is the pulse; ACTIVE waits for the input to fall,
	 * without which there is no other pulse. The inputs are not kept.
	 */
	PULSE_FORMER(BACK) {
		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			if (state.is(ACTIVE)) {
				return inputs == 0 ? state.with(ACTIVE, false) : state;
			}
			return state.is(POWERED) || inputs == 0 ? state : relit(state.with(POWERED, true)).ask(now, PULSE);
		}

		@Override
		GateState tick(GateState state, int inputs, long now, IntUnaryOperator random) {
			return state.is(POWERED) ? state.with(POWERED, false).with(ACTIVE, inputs != 0) : state;
		}
	},

	/**
	 * A rise of RIGHT or LEFT swaps, 2 ticks later, the lit side between FRONT and BACK (POWERED); the two rising
	 * together do not. A click swaps at once. ACTIVE: a swap is on its way.
	 */
	TOGGLE_LATCH(RIGHT | LEFT) {
		@Override
		public int lit(GateState state) {
			return state.is(POWERED) ? BACK : FRONT;
		}

		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			return state.isDue(now) ? state : read(state, inputs, now);
		}

		@Override
		GateState tick(GateState state, int inputs, long now, IntUnaryOperator random) {
			return state.is(ACTIVE) ? onClick(state).with(ACTIVE, false) : state;
		}

		@Override
		public GateState afterTick(GateState state, int inputs, long now) {
			return read(state, inputs, now);
		}

		@Override
		public GateState onClick(GateState state) {
			return relit(state.with(POWERED, !state.is(POWERED)));
		}

		private GateState read(GateState state, int inputs, long now) {
			if (inputs == state.inputs()) {
				return state;
			}
			int risen = inputs & ~state.inputs();
			GateState next = state.withInputs(inputs);
			if (risen == RIGHT || risen == LEFT) {
				next = next.with(ACTIVE, true);
			}
			return next.is(ACTIVE) ? next.ask(now, DELAY) : next;
		}
	},

	/**
	 * FRONT copies BACK after the delay a click chooses; a change that comes while it waits (ACTIVE) is only seen at
	 * the end of the wait.
	 */
	REPEATER(BACK) {
		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			return state.isDue(now) ? state : read(state, inputs, now);
		}

		@Override
		GateState tick(GateState state, int inputs, long now, IntUnaryOperator random) {
			return state.is(ACTIVE) ? state.with(POWERED, !state.is(POWERED)).with(ACTIVE, false) : state;
		}

		@Override
		public GateState afterTick(GateState state, int inputs, long now) {
			return read(state, inputs, now);
		}

		@Override
		public GateState onClick(GateState state) {
			return state.withConfig((state.config() + 1) % REPEATER_DELAYS.length);
		}

		private GateState read(GateState state, int inputs, long now) {
			if (state.is(ACTIVE)) {
				return state;
			}
			GateState next = state.withInputs(inputs);
			return inputs != 0 == state.is(POWERED) ? next
					: next.with(ACTIVE, true).ask(now, REPEATER_DELAYS[state.config()]);
		}
	},

	/**
	 * Once RIGHT and LEFT have both risen, in any order, waits 2 ticks and lights FRONT for 2 (POWERED). ACTIVE
	 * remembers the rise of RIGHT and DISABLED that of LEFT. BACK clears and blocks, except during the pulse.
	 *
	 * <p>Two rises during the pulse stay remembered with no tick to follow the pulse's own: the gate is stuck until
	 * BACK clears it, as in the original. So a change is taken also while the pending tick is due.
	 */
	SYNCHRONISER(RIGHT | BACK | LEFT) {
		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			int risen = inputs & ~state.inputs();
			GateState next = state.withInputs(inputs);
			if ((inputs & BACK) == 0) {
				next = next.with(ACTIVE, state.is(ACTIVE) || (risen & RIGHT) != 0)
						.with(DISABLED, state.is(DISABLED) || (risen & LEFT) != 0);
			} else if (!state.is(POWERED)) {
				next = next.with(ACTIVE, false).with(DISABLED, false);
			}
			return next.flags() == state.flags() ? next : next.ask(now, DELAY);
		}

		@Override
		GateState tick(GateState state, int inputs, long now, IntUnaryOperator random) {
			if (state.is(POWERED)) {
				return state.with(POWERED, false);
			}
			return state.is(ACTIVE) && state.is(DISABLED) ? state.withFlags(POWERED).ask(now, PULSE) : state;
		}
	},

	/**
	 * Draws RIGHT (ACTIVE), LEFT (DISABLED) and FRONT (POWERED) 2 ticks after BACK rises, and every 4 ticks while it
	 * stays lit; without it the last draw stays.
	 */
	RANDOMISER(RIGHT | BACK | LEFT | FRONT) {
		@Override
		public int lit(GateState state) {
			return (state.is(ACTIVE) ? RIGHT : 0) | (state.is(DISABLED) ? LEFT : 0) | (state.is(POWERED) ? FRONT : 0);
		}

		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			if (state.isDue(now)) {
				return state;
			}
			GateState next = state.withInputs(inputs);
			return (inputs & ~state.inputs() & BACK) != 0 ? next.ask(now, DELAY) : next;
		}

		@Override
		GateState tick(GateState state, int inputs, long now, IntUnaryOperator random) {
			if ((state.inputs() & BACK) == 0) {
				return state;
			}
			int drawn = random.applyAsInt(8);
			return state.with(DISABLED, (drawn & 1) != 0).with(ACTIVE, (drawn & 2) != 0).with(POWERED, (drawn & 4) != 0);
		}

		@Override
		public GateState afterTick(GateState state, int inputs, long now) {
			if ((state.inputs() & BACK) == 0) {
				return state;
			}
			GateState next = state.withInputs(inputs);
			return (inputs & BACK) != 0 ? next.ask(now, REDRAW) : next;
		}
	};

	/** Ticks from a change to its answer. */
	private static final int DELAY = 2;
	/** How long a pulse lasts. */
	private static final int PULSE = 2;
	/** Ticks between two draws of the randomiser. */
	private static final int REDRAW = 4;
	/** The delays of the repeater, by configuration. */
	private static final int[] REPEATER_DELAYS = {2, 4, 6, 8, 16, 32, 64, 128, 256};

	private final int inputSides;

	EdgeRules(int inputSides) {
		this.inputSides = inputSides;
	}

	/** What the pending tick does, but for the lit sides. */
	abstract GateState tick(GateState state, int inputs, long now, IntUnaryOperator random);

	@Override
	public GateState placed() {
		return relit(EMPTY);
	}

	@Override
	public int inputSides() {
		return inputSides;
	}

	@Override
	public int lit(GateState state) {
		return state.is(POWERED) ? FRONT : 0;
	}

	@Override
	public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
		return relit(tick(state.withTickAt(NO_TICK), inputs, now, random));
	}
}
