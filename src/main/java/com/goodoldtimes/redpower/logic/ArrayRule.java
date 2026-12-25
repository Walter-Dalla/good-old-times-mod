package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;
import static com.goodoldtimes.redpower.logic.GateState.EMPTY;
import static com.goodoldtimes.redpower.logic.GateState.POWERED;

import java.util.function.IntUnaryOperator;

/**
 * A cell of a logic array: two wires that cross and never touch, FRONT-BACK (net 0) and RIGHT-LEFT (net 1). The signal
 * engine keeps their strengths in the state. The invert cell feeds its RIGHT-LEFT net 2 ticks after the other goes
 * dark, the non-invert cell 2 ticks after it is lit (POWERED); the null cell feeds nothing.
 *
 * <p>{@code inputs} are both sides of the FRONT-BACK net while it is lit, at the last reading; always none
 * for the null cell.
 */
public final class ArrayRule implements GateState.Rule {
	/** The net whose strength the cell reads. */
	static final int READ = 0;
	/** The net it feeds. */
	static final int FED = 1;
	private static final int[] NETS = {FRONT | BACK, RIGHT | LEFT};
	/** Ticks from a change to its answer. */
	private static final int DELAY = 2;

	private final GateKind kind;

	/** @param kind one of the three array cells */
	public ArrayRule(GateKind kind) {
		this.kind = kind;
	}

	/** The sides of each net. */
	static int[] nets() {
		return NETS.clone();
	}

	/** The sides of the net it feeds, while it does. */
	static int powering(GateState state) {
		return state.is(POWERED) ? NETS[FED] : 0;
	}

	@Override
	public GateState placed() {
		return EMPTY.withStrengths(new int[NETS.length]);
	}

	/** The null cell acts on nothing, and keeps no input. */
	@Override
	public int inputSides() {
		return kind == GateKind.NULL_CELL ? 0 : NETS[READ];
	}

	/** A net gives signal on both its sides, whoever feeds it. */
	@Override
	public int lit(GateState state) {
		int[] strengths = state.strengths();
		return (strengths[READ] > 0 ? NETS[READ] : 0) | (strengths[FED] > 0 ? NETS[FED] : 0);
	}

	@Override
	public GateState onInput(GateState state, int inputs, long now) {
		if (state.isDue(now)) {
			return state;
		}
		GateState next = inputs == state.inputs() ? state : state.withInputs(inputs);
		return feeds(next) == next.is(POWERED) ? next : next.ask(now, DELAY);
	}

	/**
	 * By the last reading. When that asks for no change, nothing is read again: a change that came while the tick was due
	 * waits for the next notice, as in the original.
	 */
	@Override
	public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
		return state.withTickAt(GateState.NO_TICK).with(POWERED, feeds(state));
	}

	private boolean feeds(GateState state) {
		return switch (kind) {
			case INVERT_CELL -> state.inputs() == 0;
			case NON_INVERT_CELL -> state.inputs() != 0;
			default -> false;
		};
	}
}
