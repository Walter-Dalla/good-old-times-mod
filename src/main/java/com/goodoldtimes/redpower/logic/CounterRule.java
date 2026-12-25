package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.GateState.ACTIVE;
import static com.goodoldtimes.redpower.logic.GateState.BACK;
import static com.goodoldtimes.redpower.logic.GateState.DISABLED;
import static com.goodoldtimes.redpower.logic.GateState.FRONT;
import static com.goodoldtimes.redpower.logic.GateState.LEFT;
import static com.goodoldtimes.redpower.logic.GateState.NO_TICK;
import static com.goodoldtimes.redpower.logic.GateState.RIGHT;

import java.util.function.IntUnaryOperator;

/**
 * The counter: 2 ticks after a rise of RIGHT it adds, after one of LEFT it takes; the other configuration trades the
 * two. BACK is lit at 0 and FRONT at the maximum. ACTIVE remembers the rise of RIGHT and DISABLED that of LEFT.
 */
public final class CounterRule implements GateState.Rule {
	/** Ticks from a rise to the new number. */
	private static final int DELAY = 2;

	@Override
	public GateState placed() {
		return new GateState(0, BACK, 0, 0, NO_TICK, 0, 0, 0, 10, 1, 1, new int[0], new int[0]);
	}

	@Override
	public int inputSides() {
		return RIGHT | LEFT;
	}

	@Override
	public int lit(GateState state) {
		return (state.count() == 0 ? BACK : 0) | (state.count() == state.max() ? FRONT : 0);
	}

	@Override
	public GateState onInput(GateState state, int inputs, long now) {
		return state.isDue(now) ? state : afterTick(state, inputs, now);
	}

	@Override
	public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
		int adds = state.config() == 0 ? ACTIVE : DISABLED;
		int takes = state.config() == 0 ? DISABLED : ACTIVE;
		int count = state.count() + (state.is(adds) ? state.up() : 0) - (state.is(takes) ? state.down() : 0);
		return relit(state.withTickAt(NO_TICK).withFlags(0).withCount(Math.min(Math.max(count, 0), state.max())));
	}

	@Override
	public GateState afterTick(GateState state, int inputs, long now) {
		if (inputs == state.inputs()) {
			return state;
		}
		int risen = inputs & ~state.inputs();
		GateState next = state.withInputs(inputs)
				.with(ACTIVE, state.is(ACTIVE) || (risen & RIGHT) != 0)
				.with(DISABLED, state.is(DISABLED) || (risen & LEFT) != 0);
		return next.flags() != 0 ? next.ask(now, DELAY) : next;
	}

	/**
	 * What a player chose on the screen. As in the original, a number above the new maximum stays until the next rise,
	 * and nobody is to be told of the lit sides this changes: a neighbour sees them at its next notice.
	 */
	public GateState withSettings(GateState state, int max, int up, int down) {
		return relit(new GateState(state.inputs(), state.outputs(), state.flags(), state.config(), state.tickAt(),
				state.start(), state.interval(), state.count(), max, up, down, state.strengths(), state.bus()));
	}
}
