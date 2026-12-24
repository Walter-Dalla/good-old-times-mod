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
	/** Half angle, in radians, within which a turret looks through a portal: 48.6 degrees from the body's facing to the portal's middle. */
	public static final double PORTAL_CONE = Math.PI * 27.0 / 100.0;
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
	/** A turret looks through a portal this far to either side of its middle. */
	private static final double PORTAL_HALF_WIDTH = 0.4;
	/** The middle of a wall portal is this far from the wall. */
	private static final double PORTAL_DEPTH = 0.05;
	private static final double PORTAL_HEIGHT = 2.0;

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
		OTHER_LIVING,
		/** Not alive, and also another turret, the gun pedestal and the radio. */
		NOT_LIVING
	}

	/** Whether a turret attacks {@code target}, in the pack's {@link #MODE}. */
	public static boolean attacks(Target target) {
		return target == Target.OTHER_LIVING;
	}

	/** {@link #inCone(double, float, float, double, double, double)} with the cone of a creature, {@link #CONE}. */
	public static boolean inCone(float bodyYaw, float pitch, double dx, double dy, double dz) {
		return inCone(CONE, bodyYaw, pitch, dx, dy, dz);
	}

	/**
	 * Whether a point is inside the sight cone: the angle in space between the look of the body's yaw
	 * with the head's pitch, and the way from the turret's eye to the target's eye.
	 *
	 * @param cone half angle in radians: {@link #CONE}, or {@link #PORTAL_CONE} for a portal's middle
	 * @param dx   target's eye minus turret's eye
	 */
	public static boolean inCone(double cone, float bodyYaw, float pitch, double dx, double dy, double dz) {
		Point look = ProjectileRule.start(0.0, 0.0, 0.0, bodyYaw, pitch).direction();
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double cosine = (dx * look.x() + dy * look.y() + dz * look.z()) / length;
		return Math.acos(Math.min(1.0, cosine)) < cone;
	}

	/**
	 * A portal on a wall, by the block position of its lower cell.
	 *
	 * @param type as in {@link PortalPlane}
	 */
	public record Opening(int x, int y, int z, int type) {
		/** The middle of the lower cell's surface. */
		public Point middle() {
			return new Point(x + switch (type) {
				case 2 -> 1.0 - PORTAL_DEPTH;
				case 4 -> PORTAL_DEPTH;
				default -> 0.5;
			}, y + 0.5, z + switch (type) {
				case 1 -> PORTAL_DEPTH;
				case 3 -> 1.0 - PORTAL_DEPTH;
				default -> 0.5;
			});
		}

		/** Where the head points to look through it. */
		public Point aim() {
			Point middle = middle();
			return new Point(middle.x(), y + PORTAL_HEIGHT / 2.0, middle.z());
		}

		private boolean alongX() {
			return type % 2 == 1;
		}
	}

	/**
	 * Whether a creature is in what a turret sees through a pair of wall portals: sideways, its position
	 * is between the two lines from the turret past either side of {@code in}, carried on from the
	 * same sides of {@code out}; up and down, its box touches the band between the lines past the
	 * bottom and the top of {@code in}.
	 *
	 * <p>For a turret exactly in the plane of {@code in} the quotient is infinite. The original takes
	 * its arc tangent, a quarter turn, whose tangent in floating point is about 1.6E16: finite, so both
	 * borders fly off to the same side and nothing is seen. Past the very side of the portal the
	 * quotient is 0 / 0, and nothing is seen either.
	 *
	 * @param turret its feet
	 * @param eyeY   height of its eye in the world
	 * @param feet   the creature's
	 * @param top    top of the creature's box in the world
	 */
	public static boolean seenThrough(Opening in, Opening out, Point turret, double eyeY, Point feet, double top) {
		Point entry = in.middle();
		Point exit = out.middle();
		double aside = in.alongX() ? entry.x() - turret.x() : entry.z() - turret.z();
		double ahead = in.alongX() ? entry.z() - turret.z() : entry.x() - turret.x();
		double half = in.type() <= 2 ? PORTAL_HALF_WIDTH : -PORTAL_HALF_WIDTH;
		double beyond = out.alongX() ? exit.z() - feet.z() : exit.x() - feet.x();
		double carried = in.alongX() == out.alongX() ? -beyond : beyond;
		double exitHalf = out.type() <= 2 ? -PORTAL_HALF_WIDTH : PORTAL_HALF_WIDTH;
		double middle = out.alongX() ? exit.x() : exit.z();
		double one = middle + exitHalf + Math.tan(Math.atan((aside + half) / ahead)) * carried;
		double other = middle - exitHalf + Math.tan(Math.atan((aside - half) / ahead)) * carried;
		double at = out.alongX() ? feet.x() : feet.z();
		if (!(at >= Math.min(one, other) && at <= Math.max(one, other))) {
			return false;
		}
		double spread = distance(exit, feet) / distance(entry, turret);
		return top >= out.y() + (in.y() - eyeY) * spread
				&& feet.y() <= out.y() + PORTAL_HEIGHT + (in.y() + PORTAL_HEIGHT - eyeY) * spread;
	}

	/** The way from a turret to a creature seen through a portal: to the middle of {@code in}, and on from the middle of {@code out}. */
	public static double wayThrough(Opening in, Opening out, Point turret, Point feet) {
		return distance(turret, in.middle()) + distance(out.middle(), feet);
	}

	/**
	 * A creature near the exit of a portal.
	 *
	 * @param length the way to it, {@link #wayThrough}
	 * @param passes whether the turret sees it through the portal
	 */
	public record Beyond(double length, boolean passes) {
	}

	/** The creature chosen through a portal: the index of the portal, and the creature's in that portal's list. */
	public record PortalChoice(int portal, int creature) {
	}

	/**
	 * The creature a turret takes through the portals it looks through, as the original's loop leaves it:
	 * the nearest seen through the last portal that shows one, even when an earlier portal shows a nearer
	 * one. It wins over the creature seen directly if the way to the very last creature seen, chosen or
	 * not, is shorter than {@code direct}.
	 *
	 * @param portals for each portal in order, the creatures near its exit in order
	 * @param direct  distance of the creature seen directly, infinite with none
	 */
	public static Optional<PortalChoice> throughPortals(List<List<Beyond>> portals, double direct) {
		PortalChoice choice = null;
		double lastSeen = 0.0;
		for (int portal = 0; portal < portals.size(); portal++) {
			List<Beyond> creatures = portals.get(portal);
			double shortest = Double.POSITIVE_INFINITY;
			for (int creature = 0; creature < creatures.size(); creature++) {
				Beyond beyond = creatures.get(creature);
				if (!beyond.passes()) {
					continue;
				}
				lastSeen = beyond.length();
				if (lastSeen < shortest) {
					shortest = lastSeen;
					choice = new PortalChoice(portal, creature);
				}
			}
		}
		return choice != null && lastSeen < direct ? Optional.of(choice) : Optional.empty();
	}

	private static double distance(Point a, Point b) {
		double dx = a.x() - b.x();
		double dy = a.y() - b.y();
		double dz = a.z() - b.z();
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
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
