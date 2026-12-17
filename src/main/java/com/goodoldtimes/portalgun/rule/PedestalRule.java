package com.goodoldtimes.portalgun.rule;

/**
 * The gun pedestal, with no game class: where it stands, how it turns and fires the gun it holds,
 * and when it gives the gun back. The spec is the section "Pedestal" of
 * {@code docs/modpack/portal-gun-dispositivos.md}.
 */
public final class PedestalRule {
	/** Width of the pedestal's box, in blocks. */
	public static final float WIDTH = 0.4F;
	/** Height of the pedestal's box, in blocks. */
	public static final float HEIGHT = 1.4F;
	/** No pedestal may be placed closer than this to another one, in blocks. */
	public static final double SPACING = 0.2;
	/** Degrees turned per tick. */
	public static final float TURN = 1.5F;
	/** Tick of the firing cycle in which the shot leaves; the firing sound is at tick 0. */
	public static final int FIRE_AT = 20;
	/** Tick of the firing cycle in which the turn sound plays and the pedestal turns on. */
	public static final int CYCLE = 80;
	/** Hits that knock the pedestal down ({@link HitCounter}). */
	public static final int HITS = 5;
	/** Ticks after a hit in which the next one still counts with it ({@link HitCounter}). */
	public static final int HIT_WINDOW = 20;
	/** A player takes the gun when the eyes are closer than this to the pedestal's foot, in blocks. */
	public static final float GIVE_DISTANCE = 1.75F;

	private static final float QUARTER = 90.0F;

	private PedestalRule() {
	}

	/**
	 * Whether a pedestal may be placed.
	 *
	 * @param topFace                   the clicked face is the top one
	 * @param supportSolidOrGlowstone   the block under the pedestal is a full opaque one, glowstone included, TNT not
	 * @param otherPedestalWithin02     another pedestal stands closer than {@link #SPACING}
	 * @param cellAboveOpaque           the pedestal's cell holds an opaque full block
	 * @param secondCellAboveOpaque     the cell above that one holds an opaque full block
	 */
	public static boolean canPlace(boolean topFace, boolean supportSolidOrGlowstone, boolean otherPedestalWithin02,
			boolean cellAboveOpaque, boolean secondCellAboveOpaque) {
		return topFace && supportSolidOrGlowstone && !otherPedestalWithin02 && !cellAboveOpaque && !secondCellAboveOpaque;
	}

	/** The yaw of a new pedestal, -90, 0, 90 or 180: a quarter turn before the player's nearest one. */
	public static float yawAtPlacement(float playerYaw) {
		int quarter = (int) Math.floor(playerYaw * 4.0F / 360.0F + 0.5) & 3;
		return quarter * 90 - 90;
	}

	/**
	 * What the pedestal knows at the start of a tick.
	 *
	 * @param yaw         its facing, in degrees
	 * @param hasGun      it holds a gun
	 * @param powered     the block under it has a redstone signal
	 * @param firing      a firing cycle is running (taking the gun away ends it)
	 * @param firingTimer the tick of the firing cycle that runs next
	 */
	public record State(float yaw, boolean hasGun, boolean powered, boolean firing, int firingTimer) {
	}

	/** What happens in a tick besides turning. */
	public enum Event {
		NONE,
		/** The firing sound plays. */
		FIRING_SOUND,
		/** The stored gun's shot leaves along the axis nearest to the pedestal's yaw + 180. */
		SHOT,
		/** The turn sound plays. */
		TURN_SOUND
	}

	/** The state after a tick and what happened in it. */
	public record Step(State state, Event event) {
	}

	/**
	 * One tick. Powered with a gun, the pedestal turns, and from each quarter turn it takes one more
	 * step and runs a firing cycle standing still. Otherwise it turns to the next quarter turn and
	 * rests. A cycle that started ends even when the power is cut.
	 */
	public static Step step(State state) {
		float yaw = state.yaw();
		boolean firing = state.firing();
		int timer = state.firingTimer();
		Event event = Event.NONE;
		boolean atQuarter = yaw % QUARTER == 0.0F;
		if (!state.hasGun() || !state.powered() && !firing) {
			if (!atQuarter) {
				yaw += TURN;
			}
		} else if (firing) {
			if (timer == 0) {
				event = Event.FIRING_SOUND;
			} else if (timer == FIRE_AT) {
				event = Event.SHOT;
			} else if (timer == CYCLE) {
				event = Event.TURN_SOUND;
				yaw += TURN;
				firing = false;
			}
			timer++;
		} else {
			if (atQuarter) {
				firing = true;
				timer = 0;
			}
			yaw += TURN;
		}
		return new Step(new State(yaw % 360.0F, state.hasGun(), state.powered(), firing, timer), event);
	}

	/** Whether a player takes the gun just by being there; {@code distance} as in {@link #GIVE_DISTANCE}. */
	public static boolean gives(boolean hasGun, float distance) {
		return hasGun && distance < GIVE_DISTANCE;
	}
}
