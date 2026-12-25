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

/**
 * The RS latch: RIGHT and LEFT each choose a side of it, and it stays there. Its configuration is one of four modes.
 *
 * <p><b>Modes 0 and 1</b> light the chosen input side too, so the gate reads back the wire it lights. POWERED: LEFT
 * is the chosen side. ACTIVE: a swap is on its way, and only the winning input side is lit. DISABLED: both inputs are
 * lit. The other input arriving while the gate still lights its own side looks like both together; the gate swaps at
 * once all the same, the wire of the losing side goes dark, and the next reading, within the same tick, takes DISABLED
 * back. When it stays until the swap ends, the gate goes dark until an input is let go.
 *
 * <p><b>Modes 2 and 3</b> light only FRONT or BACK, and use no flag: the lit side is the memory. Both inputs
 * together light nothing.
 *
 * <p>When both inputs are let go at once, there is a draw.
 *
 * <p>Kept from the original: a change of mode does not clear DISABLED. A latch dark with both inputs lit stays dark
 * through it, and one that comes back to mode 0 like that is dead: with no tick pending, nothing wakes it.
 */
public final class LatchRule implements GateState.Rule {
	/** Ticks from a change to its answer. */
	private static final int DELAY = 2;
	/** Ticks between two looks at the inputs of a dark latch. */
	private static final int DARK_WAIT = 4;
	private static final int BOTH = RIGHT | LEFT;

	@Override
	public GateState placed() {
		return relit(EMPTY);
	}

	@Override
	public int inputSides() {
		return BOTH;
	}

	@Override
	public int lit(GateState state) {
		if (!feedsBack(state)) {
			return state.outputs();
		}
		boolean left = state.is(POWERED);
		if (state.is(ACTIVE)) {
			return left ? LEFT : RIGHT;
		}
		if (state.is(DISABLED)) {
			return 0;
		}
		return state.config() == 0 ? left ? LEFT | FRONT : RIGHT | BACK : left ? BACK | LEFT : RIGHT | FRONT;
	}

	@Override
	public GateState onInput(GateState state, int inputs, long now) {
		if (!feedsBack(state)) {
			return state.isDue(now) ? state : read(state, inputs, now);
		}
		if (isDark(state)) {
			return state;
		}
		GateState next = state.withInputs(inputs);
		if (state.isDue(now)) {
			return next;
		}
		if (state.is(ACTIVE)) {
			return next.with(DISABLED, inputs == BOTH);
		}
		boolean both = inputs == BOTH;
		if (both || inputs == (state.is(POWERED) ? RIGHT : LEFT)) {
			return relit(next.with(POWERED, !state.is(POWERED)).with(ACTIVE, true).with(DISABLED, both)).ask(now, DELAY);
		}
		return next;
	}

	@Override
	public GateState onTick(GateState due, int inputs, long now, IntUnaryOperator random) {
		GateState state = due.withTickAt(NO_TICK);
		if (!feedsBack(state)) {
			return settled(state, random);
		}
		if (state.is(ACTIVE)) {
			GateState next = relit(state.with(ACTIVE, false));
			return next.is(DISABLED) ? next.ask(now, DELAY) : next;
		}
		if (!state.is(DISABLED)) {
			return state;
		}
		GateState next = state.withInputs(inputs);
		if (inputs == BOTH) {
			return next.ask(now, DARK_WAIT);
		}
		boolean left = inputs == 0 ? random.applyAsInt(2) == 0 : inputs == LEFT;
		return relit(next.with(DISABLED, false).with(POWERED, left));
	}

	@Override
	public GateState afterTick(GateState state, int inputs, long now) {
		return feedsBack(state) ? state : read(state, inputs, now);
	}

	/** Forgets the inputs and the choice, but not DISABLED. Modes 2 and 3 start dark and draw 2 ticks later. */
	@Override
	public GateState onConfig(GateState state, int config) {
		return relit(state.withConfig(config).withInputs(0).withOutputs(0).with(POWERED, false).with(ACTIVE, false));
	}

	/** Whether it lights its own input sides: modes 0 and 1. */
	private static boolean feedsBack(GateState state) {
		return state.config() < 2;
	}

	/** Whether both inputs stayed until the end of a swap: only the pending tick gets it out of there. */
	private static boolean isDark(GateState state) {
		return state.is(DISABLED) && !state.is(ACTIVE);
	}

	/** Modes 2 and 3: keeps the inputs, and asks a tick when the lit side is to change or no input is lit. */
	private static GateState read(GateState state, int inputs, long now) {
		GateState next = state.withInputs(inputs);
		return inputs == 0 || chosen(next) != next.outputs() ? next.ask(now, DELAY) : next;
	}

	/** Modes 2 and 3: lights the side the inputs choose; with no input and nothing lit, draws the input. */
	private static GateState settled(GateState state, IntUnaryOperator random) {
		GateState next = state;
		if (state.inputs() == 0 && state.outputs() == 0) {
			next = state.withInputs(random.applyAsInt(2) == 0 ? RIGHT : LEFT);
		}
		return next.withOutputs(chosen(next));
	}

	/** Modes 2 and 3: the side to light. Each input takes away one of the two. */
	private static int chosen(GateState state) {
		if (state.inputs() == 0) {
			return state.outputs();
		}
		boolean right = (state.inputs() & RIGHT) != 0;
		boolean left = (state.inputs() & LEFT) != 0;
		boolean front = state.config() == 2 ? !right : !left;
		boolean back = state.config() == 2 ? !left : !right;
		return (front ? FRONT : 0) | (back ? BACK : 0);
	}
}
