package com.goodoldtimes.client.redpower;

import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateState;

/**
 * Where the pointer of a gate points, in turns from its FRONT toward its RIGHT, which is clockwise for who looks at the
 * plate. No Minecraft class. {@code tools/oracle/run.sh redpower-gate-draw} compares it with the original.
 *
 * <p>The timer goes once around in its interval and waits at the end for its answer; the state cell goes a fifth of a
 * turn, and farther when its answer is late; the sequencer goes once around in four intervals of the day clock.
 */
public final class GatePointer {
	/** What the sequencer adds to the time of day: at one turn a day it points at the sun. */
	private static final long MORNING = 6000;
	private static final int SIDES = 4;
	/** Where the pointer of the counter stands at 0, and how much farther at the maximum. */
	private static final double LOWEST = 0.58;
	private static final double RANGE = 0.34;
	/** How far the pointer of the state cell goes in its interval, and what of it a cell that gives its pulse still shows. */
	private static final double FIFTH = 0.2;

	private GatePointer() {
	}

	/**
	 * The pointer of a gate that moves by itself; 0 for another kind.
	 *
	 * @param flags of {@link GateState}
	 * @param start when its count began, by the time of the game
	 */
	public static double turns(GateKind kind, int flags, int config, long start, int interval, boolean running, long gameTime, long dayTime,
			double partialTick) {
		double elapsed = gameTime - start + partialTick;
		return switch (kind) {
			case TIMER -> timer(elapsed, interval, running);
			case SEQUENCER -> sequencer(dayTime, partialTick, interval, config);
			case STATE_CELL -> stateCell(elapsed, interval, config, (flags & GateState.ACTIVE) != 0, (flags & GateState.POWERED) != 0,
					(flags & GateState.DISABLED) != 0);
			default -> 0;
		};
	}

	/**
	 * The pointer of a timer.
	 *
	 * @param elapsed the ticks since its count began, with the part of the present one
	 * @param running false while it waits, or gives its pulse
	 */
	public static double timer(double elapsed, int interval, boolean running) {
		return running ? Math.min(1, elapsed / Math.max(1, interval)) : 0;
	}

	/**
	 * The pointer of a sequencer.
	 *
	 * @param dayTime the clock of the day
	 * @param config 1 when it goes round the other way
	 */
	public static double sequencer(long dayTime, double partialTick, int interval, int config) {
		long round = (long) SIDES * Math.max(1, interval);
		double turned = (Math.floorMod(dayTime + MORNING, round) + partialTick) / round;
		return config == 1 ? -turned : turned;
	}

	/**
	 * The pointer of a state cell, which starts from LEFT, or from RIGHT in the other configuration, and goes toward FRONT.
	 *
	 * @param elapsed as for {@link #timer}
	 */
	public static double stateCell(double elapsed, int interval, int config, boolean active, boolean powered, boolean disabled) {
		double gone = !active || disabled ? 0 : powered ? FIFTH : FIFTH * elapsed / Math.max(1, interval);
		return config > 0 ? 0.25 - gone : 0.75 + gone;
	}

	/** The pointer of a counter, which moves only with its number. */
	public static double counter(int count, int max) {
		return LOWEST + RANGE * count / Math.max(1, max);
	}

	/** Whether the pointer of a kind moves by itself, from one frame to the next. */
	public static boolean moves(GateKind kind) {
		return kind == GateKind.TIMER || kind == GateKind.SEQUENCER || kind == GateKind.STATE_CELL;
	}
}
