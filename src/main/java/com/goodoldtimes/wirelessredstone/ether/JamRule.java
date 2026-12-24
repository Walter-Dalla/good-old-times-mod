package com.goodoldtimes.wirelessredstone.ether;

import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/**
 * The clock of something a jammer reaches, with no game class. The spec is the section
 * "Interferência" of {@code docs/modpack/wireless-redstone.md}.
 *
 * <p>The clock is one number per target. Zero or below, the target waits for its first bolt; above
 * zero, it is jammed and the number is the ticks left. The bolt itself jams: when it reaches the
 * target, the clock becomes a {@link #term}. A bolt cut on the way frees the target: its clock is
 * forgotten, and starts again only when the target is drawn once more.
 *
 * <p>Each tick the caller first runs {@link #tick} on every clock, then draws again
 * ({@link #start}) those for which {@link #isDrawnAgain} answers yes.
 *
 * <p>A random source is a function from a bound to a number from 0 to the bound, excluded, such as
 * {@code random::nextInt}.
 */
public enum JamRule {
	/** A transmitter or a receiver. */
	BLOCK(200, 400, 0, 600, true),
	/** A player: once jammed, keeps the term, and is hit again every 10 seconds. */
	PLAYER(100, 100, 200, 10, true),
	/** Any other living creature: drawn again even while jammed, so the wait starts over at once. */
	MOB(100, 100, 200, 10, false);

	/** A jammer reaches what is nearer than this, in blocks. */
	public static final double RANGE = 10.0;
	/** The middle of a jam's term, and what the clock shows from a bolt fired at zero until it arrives. */
	public static final int TIMEOUT = 1200;
	/** How far the term may be from {@link #TIMEOUT}. */
	public static final int TERM_SPREAD = 400;

	/** What a tick of the clock asks for. */
	public enum Event {
		/** Nothing. */
		NONE,
		/** The nearest jammer fires a bolt at the target. */
		BOLT,
		/** The clock is over and no jammer is near: the target is free and its clock is forgotten. */
		FREE
	}

	/** The clock after a tick, and what that tick asks for. */
	public record Step(int clock, Event event) {
	}

	private final int wait;
	private final int firePeriod;
	private final int retryPeriod;
	private final int drawPeriod;
	private final boolean keepsJam;

	JamRule(int wait, int firePeriod, int retryPeriod, int drawPeriod, boolean keepsJam) {
		this.wait = wait;
		this.firePeriod = firePeriod;
		this.retryPeriod = retryPeriod;
		this.drawPeriod = drawPeriod;
		this.keepsJam = keepsJam;
	}

	/**
	 * The clock of a target that enters a jammer's range, or that is drawn again. For a block also at
	 * each change of a transmitter within range, whatever its clock was: a fast pulse is never jammed.
	 */
	public int start(IntUnaryOperator random) {
		return -random.applyAsInt(wait);
	}

	/** The clock of a target a bolt has just jammed: 800 to 1599 ticks. */
	public static int term(IntUnaryOperator random) {
		return TIMEOUT + random.applyAsInt(TERM_SPREAD * 2) - TERM_SPREAD;
	}

	/** Whether the target is jammed. */
	public static boolean isJammed(int clock) {
		return clock > 0;
	}

	/** Whether something at this distance, squared, is within a jammer's range. */
	public static boolean isInRange(double distanceSquared) {
		return distanceSquared < RANGE * RANGE;
	}

	/**
	 * Runs one tick.
	 *
	 * @param jammerNear whether a working jammer has the target in range now; asked only when the
	 *                   clock comes to a point where it matters
	 */
	public Step tick(int clock, BooleanSupplier jammerNear) {
		int now = clock - 1;
		boolean over = now == 0 || now < 0 && now % firePeriod == 0;
		boolean retry = now > 0 && retryPeriod > 0 && now % retryPeriod == 0;
		if (!over && !retry) {
			return new Step(now, Event.NONE);
		}
		boolean near = jammerNear.getAsBoolean();
		if (over && !near) {
			return new Step(0, Event.FREE);
		}
		return new Step(now == 0 ? TIMEOUT : now, near ? Event.BOLT : Event.NONE);
	}

	/**
	 * Whether a target within a jammer's range is drawn again at this time of the world, by
	 * {@link #start}: a waiting block every 600 ticks, a creature every 10.
	 *
	 * @param clock the target's clock, 0 when it has none yet
	 */
	public boolean isDrawnAgain(long worldTime, int clock) {
		return worldTime % drawPeriod == 0 && !(keepsJam && isJammed(clock));
	}
}
