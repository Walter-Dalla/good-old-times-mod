package com.goodoldtimes.portalgun.rule;

import java.util.List;
import java.util.Optional;

import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

/**
 * Who a turret shoots at, what it sees and how it turns, with no game class. Its states and voices
 * are in {@link TurretCycle}. The spec is the section "Alvo" of
 * {@code docs/modpack/portal-gun-torretas.md}.
 *
 * <p>Yaw and pitch are the game's degrees: yaw 0 = +z, 90 = -x; pitch 90 = down.
 */
public final class TurretRule {
	/** Pack option {@code turretMode = 2}: everything alive but players and tamed pets. */
	public static final int MODE = 2;
	/** Pack option {@code turretRange = 20}: a target is nearer than this many blocks. */
	public static final double RANGE = 20.0;
	/** Blocks within which a turret notices company, and counts other turrets. */
	public static final double NEAR = 5.0;
	/** Pack option {@code serenadeRange = 75}: singing turrets need a player nearer than this many blocks. */
	public static final double SERENADE_RANGE = 75.0;
	/** Half angle of the sight cone, in radians: 54 degrees either side of the body's facing. */
	public static final double CONE = Math.PI * 3.0 / 10.0;
	/** Degrees the head may be off the body at the start of a tick. */
	public static final float HEAD_LIMIT = 40.0F;
	/** Degrees the head turns in a tick, sideways and up or down. */
	public static final float TURN = 10.0F;
	/** Ticks of world time between two looks for a target, for company and for other turrets. */
	public static final int SCAN_PERIOD = 10;
	/** Pack option {@code differentChance = 10}: a guard turret item places a singing one 1 time in 11. */
	public static final int DIFFERENT_CHANCE = 10;
	/** Pack option {@code turretSeesThroughPortals = 1}. */
	public static final boolean SEES_THROUGH_PORTALS = true;
	/** Pack option {@code turretSeesThroughGlass = 0}: glass and panes block the sight. */
	public static final int SEES_THROUGH_GLASS = 0;
	/** Pack option {@code turretDrops = 1}: a turret that dies by damage leaves its item. */
	public static final boolean DROPS = true;
	/** Pack option {@code turretExplosionMag = 15}. */
	public static final int EXPLOSION = 15;
	/** Power of a burning turret's explosion: the option over 10, in integers. */
	public static final int EXPLOSION_POWER = EXPLOSION / 10;
	/** Width of a turret's box. */
	public static final float WIDTH = 0.5F;
	/** Height of a turret's box. */
	public static final float HEIGHT = 1.4F;
	/** Height of a turret's eye above its feet. */
	public static final float EYE_HEIGHT = 0.98F;

	/** The head aims this many degrees to the left of the target's middle. */
	private static final float AIM_LEFT = 0.1F;
	/** The head aims this many degrees above the target's middle. */
	private static final float AIM_UP = 1.0F;

	private TurretRule() {
	}

	/** The three turrets. */
	public enum Kind {
		GUARD("guard"),
		SINGING("singing"),
		FAULTY("faulty");

		private final String serial;

		Kind(String serial) {
			this.serial = serial;
		}

		/** The name in saved data. */
		public String serial() {
			return serial;
		}
	}

	/** What an entity is to a turret that looks for a target. */
	public enum Target {
		PLAYER,
		TAMED_PET,
		/** An animal that is not a tamed pet, or a villager. */
		PEACEFUL,
		MONSTER,
		OTHER_LIVING,
		/** Not alive, and also another turret, the gun pedestal and the radio. */
		NOT_LIVING
	}

	/** Whether a turret attacks {@code target}; each mode from 2 up spares more: players and pets, peaceful ones, monsters. */
	public static boolean attacks(int mode, Target target) {
		return switch (target) {
			case PLAYER, TAMED_PET -> mode < 2;
			case PEACEFUL -> mode < 3;
			case MONSTER -> mode < 4;
			case OTHER_LIVING -> true;
			case NOT_LIVING -> false;
		};
	}

	/**
	 * Whether a point is inside the sight cone: the angle in space between the look of the body's yaw
	 * with the head's pitch, and the way from the turret's eye to the target's eye.
	 *
	 * @param dx target's eye minus turret's eye
	 */
	public static boolean inCone(float bodyYaw, float pitch, double dx, double dy, double dz) {
		Point look = ProjectileRule.start(0.0, 0.0, 0.0, bodyYaw, pitch).direction();
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double cosine = (dx * look.x() + dy * look.y() + dz * look.z()) / length;
		return Math.acos(Math.min(1.0, cosine)) < CONE;
	}

	/** A possible target and its distance from the turret's feet. */
	public record Candidate(int id, double distance) {
	}

	/** The nearest candidate inside {@link #RANGE}; the first of two at the same distance. */
	public static Optional<Candidate> nearest(List<Candidate> candidates) {
		Candidate nearest = null;
		for (Candidate candidate : candidates) {
			if (candidate.distance() < (nearest == null ? RANGE : nearest.distance())) {
				nearest = candidate;
			}
		}
		return Optional.ofNullable(nearest);
	}

	/** A head's yaw and pitch. */
	public record Angles(float yaw, float pitch) {
	}

	/**
	 * Where the head wants to point for a target.
	 *
	 * @param dx middle of the target's box minus the turret's eye
	 */
	public static Angles towards(double dx, double dy, double dz) {
		double flat = (float) Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Math.atan2(dz, dx) * 180.0 / (float) Math.PI) - 90.0F;
		float up = (float) (Math.atan2(dy, flat) * 180.0 / (float) Math.PI);
		return new Angles(yaw - AIM_LEFT, -(up + AIM_UP));
	}

	/**
	 * One tick of the head: first it is brought back to {@link #HEAD_LIMIT} from the body, then it
	 * turns up to {@link #TURN} towards the target. So a head held at the limit by a target further
	 * to the side ends each tick, and fires, up to 10 degrees past it.
	 */
	public static Angles aim(float yaw, float pitch, float targetYaw, float targetPitch, float bodyYaw) {
		float limited = Math.max(bodyYaw - HEAD_LIMIT, Math.min(bodyYaw + HEAD_LIMIT, yaw));
		return new Angles(turn(limited, targetYaw), turn(pitch, targetPitch));
	}

	private static float turn(float from, float to) {
		float way = (to - from) % 360.0F;
		if (way < -180.0F) {
			way += 360.0F;
		} else if (way >= 180.0F) {
			way -= 360.0F;
		}
		return from + Math.max(-TURN, Math.min(TURN, way));
	}

	/**
	 * Whether a turret item places a singing turret.
	 *
	 * @param roll uniform in 0 … {@link #DIFFERENT_CHANCE}, both included; only the guard's item reads it
	 */
	public static boolean placesSinging(Kind item, int roll) {
		return item == Kind.SINGING || item == Kind.GUARD && roll == 0;
	}

	/**
	 * The body yaw of a turret just placed, 0 … 315: the player's yaw to the nearest 45 degrees, so
	 * it looks the way the player does; a singing one is turned around, towards the player.
	 *
	 * @param placed the turret that stands there, not the item
	 */
	public static float placementYaw(float playerYaw, Kind placed) {
		float yaw = playerYaw % 360.0F;
		float over = yaw % 45.0F;
		yaw -= over;
		if (over > 22.5F) {
			yaw += 45.0F;
		} else if (over < -22.5F) {
			yaw -= 45.0F;
		}
		if (placed == Kind.SINGING) {
			yaw += 180.0F;
		}
		return (yaw + 360.0F) % 360.0F;
	}
}
