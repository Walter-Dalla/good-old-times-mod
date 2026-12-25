package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;
import static com.goodoldtimes.redpower.logic.GateState.ACTIVE;
import static com.goodoldtimes.redpower.logic.GateState.EMPTY;
import static com.goodoldtimes.redpower.logic.GateState.POWERED;

import java.util.function.IntUnaryOperator;

/**
 * The bus transceiver: the ends of two bundled cables, FRONT (net 0) and BACK (net 1), of 16 channels each. RIGHT lit
 * (POWERED) lets what is on BACK pass to FRONT, LEFT lit (ACTIVE) what is on FRONT to BACK, 2 ticks later; the other
 * configuration trades RIGHT and LEFT. With both lit each side copies the other, and a signal keeps itself alive, as in
 * the original.
 *
 * <p>{@link GateState#bus} holds four sets of channels: those it feeds to FRONT and to BACK now, and those that would
 * pass at the next tick were both sides let through. {@link GateState#strengths} holds 16 of FRONT, then 16 of BACK.
 */
public final class BusRule implements GateState.Rule {
	private static final int CHANNELS = 16;
	private static final int[] NETS = {FRONT, BACK};
	/** The places of {@link GateState#bus}: what it feeds to each net, and what it would feed next. */
	private static final int NOW = 0;
	private static final int NEXT = 2;
	private static final int SETS = 4;
	/** Ticks from a change to its answer. */
	private static final int DELAY = 2;

	/** The sides of FRONT and BACK whose cable is lit on a channel, whatever the gate itself feeds there. */
	private final IntUnaryOperator beside;

	BusRule(IntUnaryOperator beside) {
		this.beside = beside;
	}

	/** The side of each net. */
	static int[] nets() {
		return NETS.clone();
	}

	/** Where {@link GateState#strengths} keeps a net on a channel, 1-16; -1 for a channel it does not carry. */
	static int slot(int net, int channel) {
		return channel >= 1 && channel <= CHANNELS ? net * CHANNELS + channel - 1 : -1;
	}

	/** The sides it feeds on a channel. */
	static int powering(GateState state, int channel) {
		if (channel < 1 || channel > CHANNELS) {
			return 0;
		}
		int[] bus = state.bus();
		int sides = 0;
		for (int net = 0; net < NETS.length; net++) {
			sides |= (bus[NOW + net] >> channel - 1 & 1) != 0 ? NETS[net] : 0;
		}
		return sides;
	}

	/** Whether two states feed the same channels. */
	static boolean feedSame(GateState one, GateState other) {
		int[] a = one.bus();
		int[] b = other.bus();
		return a[NOW] == b[NOW] && a[NOW + 1] == b[NOW + 1];
	}

	@Override
	public GateState placed() {
		return EMPTY.withStrengths(new int[NETS.length * CHANNELS]).withBus(new int[SETS]);
	}

	@Override
	public int inputSides() {
		return RIGHT | LEFT;
	}

	/** It gives no plain redstone. */
	@Override
	public int lit(GateState state) {
		return 0;
	}

	@Override
	public GateState onInput(GateState state, int inputs, long now) {
		return state.isDue(now) ? state : afterTick(state, inputs, now);
	}

	@Override
	public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
		boolean right = (state.inputs() & RIGHT) != 0;
		boolean left = (state.inputs() & LEFT) != 0;
		boolean toFront = state.config() == 0 ? right : left;
		boolean toBack = state.config() == 0 ? left : right;
		int[] bus = state.bus();
		bus[NOW] = toFront ? bus[NEXT] : 0;
		bus[NOW + 1] = toBack ? bus[NEXT + 1] : 0;
		GateState next = state.withTickAt(GateState.NO_TICK).with(POWERED, right).with(ACTIVE, left).withBus(bus);
		// The original reads the cables once before they follow. A cable that has just lost its signal still has it
		// then, and that asks for a tick more, which is kept: it sets the beat of the next change.
		return feedSame(state, next) ? next : copied(next, litBeside(), now);
	}

	@Override
	public GateState afterTick(GateState state, int inputs, long now) {
		return copied(inputs == state.inputs() ? state : state.withInputs(inputs).ask(now, DELAY), now);
	}

	/** The channels lit on the cable of each net. */
	private int[] litBeside() {
		int[] lit = new int[NETS.length];
		for (int channel = 1; channel <= CHANNELS; channel++) {
			int sides = beside.applyAsInt(channel);
			for (int net = 0; net < NETS.length; net++) {
				lit[net] |= (sides & NETS[net]) != 0 ? 1 << channel - 1 : 0;
			}
		}
		return lit;
	}

	private static GateState copied(GateState state, long now) {
		int[] strengths = state.strengths();
		int[] lit = new int[NETS.length];
		for (int slot = 0; slot < strengths.length; slot++) {
			lit[slot / CHANNELS] |= strengths[slot] > 0 ? 1 << slot % CHANNELS : 0;
		}
		return copied(state, lit, now);
	}

	/** Works out what would pass next: to each side what is on the other, fed by the gate itself or by its cable. */
	private static GateState copied(GateState state, int[] cables, long now) {
		int[] bus = state.bus();
		int[] lit = {bus[NOW] | cables[0], bus[NOW + 1] | cables[1]};
		GateState next = state;
		if (bus[NEXT] != lit[1] || bus[NEXT + 1] != lit[0]) {
			next = state.withBus(new int[] {bus[NOW], bus[NOW + 1], lit[1], lit[0]});
		}
		return lit[1] == bus[NOW] && lit[0] == bus[NOW + 1] ? next : next.ask(now, DELAY);
	}
}
