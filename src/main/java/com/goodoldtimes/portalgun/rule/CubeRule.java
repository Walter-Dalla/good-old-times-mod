package com.goodoldtimes.portalgun.rule;

import java.util.function.DoubleSupplier;

/**
 * The cubes and the vent that drops them, with no game class. The spec is the sections "Cubos" and
 * "Dutos" of {@code docs/modpack/portal-gun-dispositivos.md}. Every random is a uniform number in
 * [0, 1) from the caller.
 */
public final class CubeRule {
	/** Side of the cube's box, in blocks. */
	public static final float SIZE = 0.925F;
	/** Taken from the vertical speed each tick. */
	public static final float GRAVITY = 0.04F;
	/** All three speeds are multiplied by this each tick, after the gravity. */
	public static final float DRAG = 0.98F;
	/** Hits that turn the cube into its item ({@link HitCounter}). */
	public static final int HITS = 5;
	/** Ticks after a hit in which the next one still counts with it ({@link HitCounter}). */
	public static final int HIT_WINDOW = 20;
	/** Added to the vertical speed by each hit. */
	public static final double HIT_HOP = 0.1;
	/** Ticks a prism cube stays lit after the last beam. */
	public static final int LIT_TICKS = 3;
	/** Ticks between two heals of a player who carries a friendly cube. */
	public static final int HEAL_PERIOD = 100;
	/** Health given by each heal, however many friendly cubes the player carries. */
	public static final int HEAL = 1;
	/** Heart particles of a click on a friendly cube. */
	public static final int HEARTS = 11;
	/** The cube's pitch is multiplied by this each tick on the ground, when it is not bouncy. */
	public static final double GROUND_PITCH = 0.8;

	private static final float GROUND_SPEED = 0.8F;
	private static final int SPINS = 23;

	private CubeRule() {
	}

	/** The kinds of cube. */
	public enum Kind {
		WEIGHT("weight"),
		FRIENDLY("friendly"),
		PRISM("prism");

		private final String serialName;

		Kind(String serialName) {
			this.serialName = serialName;
		}

		/** The name it is saved with. */
		public String serialName() {
			return serialName;
		}
	}

	/** A cube's speed, in blocks per tick. */
	public record Motion(double vx, double vy, double vz) {
	}

	/** The vertical speed after a tick of fall, which comes after the move; x and z only take the {@link #DRAG}. */
	public static double fall(double vy) {
		return (vy - GRAVITY) * DRAG;
	}

	/**
	 * The speed after a tick on the ground, for a cube that is not bouncy: each component keeps a
	 * random part of up to 0.8. Three randoms: x, y, z.
	 */
	public static Motion landed(double vx, double vy, double vz, DoubleSupplier random) {
		return new Motion(vx * ((float) random.getAsDouble() * GROUND_SPEED), vy * ((float) random.getAsDouble() * GROUND_SPEED),
				vz * ((float) random.getAsDouble() * GROUND_SPEED));
	}

	/**
	 * The speed a bouncy cube takes on contact, whatever it had. Four randoms: the vertical speed, its
	 * sign (down from 0.5), x, z.
	 *
	 * @param pitch the cube's pitch in degrees; its sine and cosine are taken as if it were radians,
	 *              as in the original
	 */
	public static Motion bounce(float pitch, DoubleSupplier random) {
		double vy = random.getAsDouble() * sign(random);
		double vx = random.getAsDouble() * Math.sin(pitch);
		double vz = random.getAsDouble() * Math.cos(pitch);
		return new Motion(vx, vy, vz);
	}

	/**
	 * The degrees a cube turns per tick, in yaw and pitch, after a contact: 0 to 22 either way. A cube
	 * at rest on the ground stops turning. Two randoms: the size, the sign.
	 */
	public static float spin(DoubleSupplier random) {
		return (int) (random.getAsDouble() * SPINS) * sign(random);
	}

	private static int sign(DoubleSupplier random) {
		return random.getAsDouble() < 0.5 ? 1 : -1;
	}

	/**
	 * The yaw of a placed cube: the quarter turn nearest to the player's, plus 0.1. Exactly between
	 * two, the one nearer to 0 wins.
	 */
	public static float placementYaw(float playerYaw) {
		float yaw = playerYaw % 360.0F;
		float rest = yaw % 90.0F;
		yaw -= rest;
		if (rest > 45.0F) {
			yaw += 90.0F;
		} else if (rest < -45.0F) {
			yaw -= 90.0F;
		}
		return yaw + 0.1F;
	}

	/**
	 * Whether a hit counts, hops the cube and may drop its item.
	 *
	 * @param fromVent the cube came from a vent; the mark is for ever, also after the release
	 */
	public static boolean takesHits(boolean fromVent) {
		return !fromVent;
	}

	/** Whether a click turns the cube into a friendly one, using up the poppy. */
	public static boolean becomesFriendly(Kind kind, boolean holdsPoppy, boolean fromVent) {
		return kind == Kind.WEIGHT && holdsPoppy && !fromVent;
	}

	/** Whether a click is answered with {@link #HEARTS}; ask after {@link #becomesFriendly}, with the new kind. */
	public static boolean showsHearts(Kind kind, boolean fromVent) {
		return kind == Kind.FRIENDLY && !fromVent;
	}

	/** Whether cyan dye makes the cube bouncy: where a click shows hearts, the dye is never reached. */
	public static boolean takesDye(Kind kind, boolean fromVent) {
		return !showsHearts(kind, fromVent);
	}

	/**
	 * The vent's cycle. The vent keeps a stored cube and remembers the last one it released; when it is
	 * idle with no stored cube, it makes one.
	 */
	public static final class Vent {
		/** The timer of a vent with no cycle running, also after a reload. */
		public static final int IDLE = -1;
		/** Tick of the open sound; a missing stored cube is made here. */
		public static final int OPEN_AT = 0;
		/** Tick in which the stored cube falls and becomes the released one. */
		public static final int RELEASE_AT = 10;
		/** Tick of the close sound. */
		public static final int CLOSE_AT = 25;
		/** Tick from which the vent looks closed again. */
		public static final int LOOKS_CLOSED_AT = 40;
		/** Tick in which a new cube is stored and the vent goes idle. */
		public static final int REFILL_AT = 50;

		private Vent() {
		}

		/** What the vent does in a tick of its cycle. */
		public enum Event {
			NONE,
			OPEN,
			RELEASE,
			CLOSE,
			REFILL
		}

		/**
		 * The vent after a tick.
		 *
		 * @param timer           the timer for the next tick, or {@link #IDLE}
		 * @param powered         the signal it remembers (saved), the next tick's {@code wasPowered}
		 * @param open            it looks open
		 * @param destroyReleased the cube released before is destroyed, before the event
		 * @param event           what happens in this tick
		 */
		public record Step(int timer, boolean powered, boolean open, boolean destroyReleased, Event event) {
		}

		/**
		 * One tick. An idle vent starts a cycle when the signal appears, destroying the cube it released
		 * before, and while the signal stays when that cube is gone. A running cycle ignores the signal.
		 *
		 * @param timer         the cycle's tick, or {@link #IDLE}
		 * @param powered       the vent has a redstone signal now
		 * @param wasPowered    the signal it remembers
		 * @param releasedAlive the cube it released last still exists
		 */
		public static Step step(int timer, boolean powered, boolean wasPowered, boolean releasedAlive) {
			int now = timer;
			boolean remembered = wasPowered;
			boolean destroy = false;
			if (timer == IDLE) {
				remembered = powered;
				if (powered && (!wasPowered || !releasedAlive)) {
					now = OPEN_AT;
					destroy = releasedAlive;
				}
			}
			if (now == IDLE) {
				return new Step(IDLE, remembered, false, false, Event.NONE);
			}
			Event event = switch (now) {
				case OPEN_AT -> Event.OPEN;
				case RELEASE_AT -> Event.RELEASE;
				case CLOSE_AT -> Event.CLOSE;
				case REFILL_AT -> Event.REFILL;
				default -> Event.NONE;
			};
			return new Step(now >= REFILL_AT ? IDLE : now + 1, remembered, now < LOOKS_CLOSED_AT, destroy, event);
		}
	}
}
