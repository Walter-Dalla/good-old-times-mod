package com.goodoldtimes.portalgun.rule;

import java.util.Optional;

import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

/**
 * The portal shot at the moon, with no game class: when the look is on the moon, what the linked
 * portal pulls and how, and what happens to a player who reaches it. The spec is the section
 * "Portal lunar" of {@code docs/modpack/portal-gun-portais.md}.
 *
 * <p>The celestial fraction {@code f} is 0 at noon and 0.5 at midnight.
 */
public final class MoonRule {
	/** Length in blocks of the look that must meet nothing, liquids included. */
	public static final double AIM_RAY = 300.0;
	/** Ticks from the shot to the opening of the moon portal. */
	public static final int COUNTDOWN = 60;

	/** Cells drawn per tick by each cell of the linked portal. */
	public static final int PICKS = 15;
	/** The three distances of a pick are random integers from 0 to this one, included. */
	public static final int PICK_REACH = 8;
	/** How far the suction reaches from the cell's centre. */
	public static final double RADIUS = 7.5;
	/** The entities around are looked for one tick in this many. */
	public static final int ENTITY_SCAN_ODDS = 15;
	/** A picked cell of air makes smoke one time in this many. */
	public static final int SMOKE_ODDS = 30;

	/** A pulled thing this near the cell's centre has arrived. */
	public static final double ARRIVAL = 1.0;
	/** Blocks a player who arrives is moved up. */
	public static final double PLAYER_LIFT = 400.0;
	/** Vertical speed of a player who arrives. */
	public static final double PLAYER_RISE = 1.0;
	/** Fall distance of a player who arrives. */
	public static final double PLAYER_FALL_DISTANCE = -250.0;
	/** Damage a player takes on arrival, after the health is set to 1. */
	public static final float PLAYER_DAMAGE = 20.0F;
	/** Magnification the view has at once when the camera turns to the moon ({@link ZoomRule#forceOut}). */
	public static final double ZOOM_FROM = 9.0;
	/** Ticks of the clock of the zoom out from there. */
	public static final int ZOOM_OUT = 21;
	/**
	 * The moon portal closes when a player dies of the arrival with a respawn point this near the
	 * portal that pulled them.
	 */
	public static final double RESPAWN_GUARD = 8.0;

	private static final double FIRST_FRACTION = 0.26;
	private static final double LAST_FRACTION = 0.74;
	private static final float PITCH_TOLERANCE = 2.5F;

	private MoonRule() {
	}

	/**
	 * Whether the look is on the moon. The caller also asks for the overworld and for a free
	 * {@link #AIM_RAY}.
	 *
	 * @param f     the celestial fraction
	 * @param yaw   the player's yaw as the game keeps it; its sign picks one of the two names of the
	 *              moon's side
	 * @param pitch the player's pitch, negative = up
	 */
	public static boolean aimed(double f, float yaw, float pitch) {
		// The original reads a float against double edges: the floats nearest to 0.26 and 0.74 are out.
		float fraction = (float) f;
		if (fraction < FIRST_FRACTION || fraction > LAST_FRACTION) {
			return false;
		}
		double offYaw = yaw % 360.0F - moonYaw(f, yaw);
		float offPitch = pitch - moonPitch(f);
		return Math.abs(offYaw) <= yawTolerance(f) && Math.abs(offPitch) <= PITCH_TOLERANCE;
	}

	/** The yaw of the moon's side: 270 or -90 up to midnight, 90 or -270 after it, by the sign of {@code yaw}. */
	public static float moonYaw(double f, float yaw) {
		if (f > 0.5) {
			return yaw > 0.0F ? 90.0F : -270.0F;
		}
		return yaw > 0.0F ? 270.0F : -90.0F;
	}

	/** The pitch of the moon: -4 at the ends of the night, about -90.8 at midnight. */
	public static float moonPitch(double f) {
		return (mirrored(f) - 0.26F) / 0.26F * -94.0F - 4.0F;
	}

	/**
	 * How far the yaw may be from {@link #moonYaw}, in degrees. The base comes from the mirrored
	 * fraction, the exponent from {@code f} itself: wider after midnight than before it.
	 */
	public static double yawTolerance(double f) {
		return Math.pow(toleranceBase(mirrored(f)), 4.92574 * (float) f);
	}

	private static double toleranceBase(float mirrored) {
		if (mirrored <= 0.475) {
			return 2.71828183;
		}
		if (mirrored <= 0.4875) {
			return 3.88377;
		}
		if (mirrored <= 0.4935) {
			return 4.91616;
		}
		return mirrored <= 0.4965 ? 5.40624 : 9.8;
	}

	/** The fraction counted from the nearer noon, in float as the original. */
	private static float mirrored(double f) {
		float fraction = (float) f;
		return fraction > 0.5F ? 1.0F - fraction : fraction;
	}

	/**
	 * The offset from the portal's cell of one suction pick, in the half-space in front of the
	 * portal; empty for the cell itself and beyond {@link #RADIUS}. The caller skips the portal's
	 * other cell.
	 *
	 * @param set  {@link PortalPlane#set}
	 * @param type {@link PortalPlane#type}, read on a wall only
	 * @param rx   a random integer from 0 to {@link #PICK_REACH}, as {@code ry} and {@code rz}
	 * @param negX a random sign, as {@code negY} and {@code negZ}; the axis the portal faces ignores
	 *             its own
	 */
	public static Optional<Pos> pick(int set, int type, int rx, int ry, int rz, boolean negX, boolean negY, boolean negZ) {
		boolean wall = set == PortalPlane.WALL;
		int x = signed(rx, negX, wall && type == 4, wall && type == 2);
		int y = signed(ry, negY, set == PortalPlane.FLOOR, set == PortalPlane.CEILING);
		int z = signed(rz, negZ, wall && type == 1, wall && type == 3);
		int squared = x * x + y * y + z * z;
		return squared == 0 || squared > RADIUS * RADIUS ? Optional.empty() : Optional.of(new Pos(x, y, z));
	}

	private static int signed(int distance, boolean negative, boolean forcedPositive, boolean forcedNegative) {
		return forcedNegative || negative && !forcedPositive ? -distance : distance;
	}

	/**
	 * The new speed of a pulled thing, set, not added: a tenth of the way to the cell's centre less
	 * the speed it has, times {@link #RADIUS} / {@code distance}.
	 *
	 * @param dx       the cell's centre minus the thing's position, as {@code dz}
	 * @param dy       the cell's centre minus the middle height of the thing's box
	 * @param distance from the thing's own position (not the middle of its box) to the cell's
	 *                 centre; 0 counts as a hundredth of the radius
	 * @param vx       the speed it has, as {@code vy} and {@code vz}
	 */
	public static Point pull(double dx, double dy, double dz, double distance, double vx, double vy, double vz) {
		double part = distance == 0.0 ? 0.01 : distance / RADIUS;
		return new Point((dx - vx) / 10.0 / part, (dy - vy) / 10.0 / part, (dz - vz) / 10.0 / part);
	}
}
