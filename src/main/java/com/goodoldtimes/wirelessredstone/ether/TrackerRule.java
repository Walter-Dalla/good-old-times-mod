package com.goodoldtimes.wirelessredstone.ether;

import java.util.UUID;

/**
 * The life of a thrown tracker, with no game class: when it holds on, lets go, waits, turns into an
 * item and disappears. The spec is the section "Rastreador" of
 * {@code docs/modpack/wireless-redstone.md}.
 */
public final class TrackerRule {
	/** Ticks a loose tracker lasts after its clock comes to zero. */
	public static final int LOOSE_TICKS = 6000;
	/** Ticks a tracker that caught fire stays an item. */
	public static final int ITEM_TICKS = 1200;
	/** The narrowest thing it holds on to, in blocks. */
	public static final double MIN_WIDTH = 0.3;
	/** Its speed when thrown, in blocks a tick. */
	public static final float THROW_SPEED = 1.3F;
	/** What it gains downwards each tick. */
	public static final double GRAVITY = 0.05;
	/** Share of the horizontal speed left after each tick on the ground. */
	public static final double GROUND_DRAG = 0.8;
	/** Blocks it is moved away from a wall it bounces on. */
	public static final double BOUNCE_STEP = 0.1;
	/** Blocks from the tracker to a sticky piston whose pull takes it off. */
	public static final int PISTON_DISTANCE = 2;

	private static final int THROWN_CLOCK = 2;
	private static final int DETACHED_CLOCK = 5;

	/** What may harm the tracker. */
	public enum Harm {
		LAVA(true),
		VOID(true),
		/** It turns into an item. */
		FIRE(false),
		OTHER(false);

		private final boolean destroys;

		Harm(boolean destroys) {
			this.destroys = destroys;
		}

		/** Whether the tracker is lost by it; the rest does nothing to it. */
		public boolean destroys() {
			return destroys;
		}
	}

	/** What becomes of a tracker that holds on to a target. */
	public enum Hold {
		/** It goes on with the target, to another dimension too. */
		KEEP,
		/** The target is a player who died or left: it stays, silent, until the player is back. */
		WAIT,
		/** It lets go. */
		DROP
	}

	/**
	 * A tracker.
	 *
	 * @param target whom it holds on to, or null when loose. There is no "attached to nobody": a
	 *               tracker saved with its target finds it again
	 * @param item   whether it can be picked up now, and holds on to nothing
	 * @param clock  goes down by one a tick; at zero a loose tracker may hold on, and an item is a
	 *               tracker again
	 */
	public record State(UUID target, boolean item, int clock) {
		/** As it leaves the hand. */
		public static final State THROWN = new State(null, false, THROWN_CLOCK);

		public boolean isAttached() {
			return target != null;
		}

		/** Whether this is whom it holds on to, or waits for. */
		public boolean isTarget(UUID entity) {
			return entity.equals(target);
		}

		/** Whether it may hold on now to something this wide. */
		public boolean canAttachTo(float width) {
			return !isAttached() && !item && clock <= 0 && width >= MIN_WIDTH;
		}

		public State attachedTo(UUID entity) {
			return new State(entity, item, clock);
		}

		/** Let go: it holds on to nothing in the next ticks. */
		public State detached() {
			return new State(null, item, DETACHED_CLOCK);
		}

		/**
		 * Whether it transmits. A loose one does too, from its first tick, and so does an item on the
		 * ground; only one that waits for its target is silent.
		 */
		public boolean transmits(boolean targetPresent) {
			return !isAttached() || targetPresent;
		}

		/**
		 * The end of a tick.
		 *
		 * @param onFire        whether the tracker itself burns; the fire is put out
		 * @param targetPresent whether the target is there; the clock stops while it waits for one
		 */
		public State ticked(boolean onFire, boolean targetPresent) {
			boolean stillItem = item && clock != 0;
			int now = clock;
			if (onFire) {
				stillItem = true;
				now = ITEM_TICKS;
			}
			return new State(target, stillItem, transmits(targetPresent) ? now - 1 : now);
		}

		/** Whether it has been loose for too long and disappears. */
		public boolean isOver() {
			return !isAttached() && clock < -LOOSE_TICKS;
		}
	}

	private TrackerRule() {
	}

	/** Whether a tracker tuned to the frequency can be thrown. */
	public static boolean isThrown(int frequency) {
		return frequency != Ether.NO_FREQUENCY;
	}

	/**
	 * What an attached tracker does this tick.
	 *
	 * @param targetGone whether the target died or left the world; a change of dimension is not that
	 * @param isPlayer   whether the target is a player
	 * @param burning    whether the target is on fire
	 * @param pulled     whether a sticky piston that is retracting pulls it, by {@link #isPulledBy}
	 */
	public static Hold hold(boolean targetGone, boolean isPlayer, boolean burning, boolean pulled) {
		if (targetGone && isPlayer) {
			return Hold.WAIT;
		}
		return targetGone || burning || pulled ? Hold.DROP : Hold.KEEP;
	}

	/**
	 * Whether a retracting sticky piston takes the tracker off: it is {@link #PISTON_DISTANCE} cells
	 * away in a straight line and faces the tracker's cell.
	 *
	 * @param x      cells from the tracker to the piston, as {@code y} and {@code z}
	 * @param facingX the way the piston faces, as {@code facingY} and {@code facingZ}
	 */
	public static boolean isPulledBy(int x, int y, int z, int facingX, int facingY, int facingZ) {
		return Math.abs(facingX) + Math.abs(facingY) + Math.abs(facingZ) == 1
				&& x == -PISTON_DISTANCE * facingX && y == -PISTON_DISTANCE * facingY && z == -PISTON_DISTANCE * facingZ;
	}

	/**
	 * The speed on one horizontal axis after a move: a wall turns it round and takes nothing.
	 *
	 * @param before  the speed before the move
	 * @param blocked whether the move was stopped on this axis
	 */
	public static double bounced(double before, boolean blocked) {
		return blocked ? -before : before;
	}
}
