package com.goodoldtimes.portalgun.rule;

/**
 * The portal projectile's numbers, with no game class: where it starts, how fast it goes, its
 * rotation and where it lands after crossing iron bars. The spec is the section "Projétil" of
 * {@code docs/modpack/portal-gun.md}.
 *
 * <p>Order inside one step, for the entity: first the ray against blocks from the position to the
 * end of the step (a hit ends the step there); with no hit, the whole step is moved, then water
 * (four bubbles, a splash, the end) and lava (the end) are tested. Iron bars are always crossed
 * with {@link #afterPassThrough} and end the tick; glass and panes are ordinary blocks while
 * {@link GunRule#SHOOT_THROUGH_GLASS} is false.
 */
public final class ProjectileRule {
	/** Width and height of the projectile's box. */
	public static final double SIZE = 0.5;
	/** Blocks per tick. */
	public static final float SPEED = 5.0F;
	/** Steps the tick is split into, each one block long. */
	public static final int STEPS = 5;

	/** The original's double constant, a hair above 0.11. */
	private static final double EYE_DROP = 0.11000000149011611;
	private static final float SIDE_SHIFT = 0.16F;

	/**
	 * The game's sine table of 1.2.5: 65536 samples of one turn, read by truncating the angle. The
	 * start direction is computed with it, as the original does.
	 */
	private static final float[] SINE = new float[65536];

	static {
		for (int i = 0; i < SINE.length; i++) {
			SINE[i] = (float) Math.sin(i * Math.PI * 2.0 / 65536.0);
		}
	}

	private ProjectileRule() {
	}

	/** A point or a vector. */
	public record Point(double x, double y, double z) {
	}

	/**
	 * Spawn point and unit direction of a shot.
	 *
	 * @param direction of length 1; the velocity is {@code direction * SPEED} and one step is the
	 *                  velocity divided by {@link #STEPS}
	 */
	public record Start(Point position, Point direction) {
		public Point velocity() {
			return new Point(direction.x * SPEED, direction.y * SPEED, direction.z * SPEED);
		}

		public Point step() {
			Point v = velocity();
			return new Point(v.x / STEPS, v.y / STEPS, v.z / STEPS);
		}
	}

	/**
	 * Start of a shot from a player's eyes: 0.11 lower and 0.16 to the right of the look, heading
	 * along the look.
	 *
	 * @param yaw   degrees, 0 = +z, 90 = -x (the game's convention)
	 * @param pitch degrees, negative = up
	 */
	public static Start start(double eyeX, double eyeY, double eyeZ, float yaw, float pitch) {
		float yawRad = yaw / 180.0F * 3.141593F;
		float pitchRad = pitch / 180.0F * 3.141593F;
		double x = eyeX - cos(yawRad) * SIDE_SHIFT;
		double y = eyeY - EYE_DROP;
		double z = eyeZ - sin(yawRad) * SIDE_SHIFT;
		double vx = -sin(yawRad) * cos(pitchRad);
		double vz = cos(yawRad) * cos(pitchRad);
		double vy = -sin(pitchRad);
		float length = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
		return new Start(new Point(x, y, z), new Point(vx / length, vy / length, vz / length));
	}

	/** Horizontal rotation of a projectile moving with ({@code vx}, {@code vz}), in the 1.2.5 entity convention. */
	public static float yaw(double vx, double vz) {
		return (float) (Math.atan2(vx, vz) * 180.0 / (float) Math.PI);
	}

	/** Vertical rotation of a projectile moving with ({@code vx}, {@code vy}, {@code vz}); positive = rising. */
	public static float pitch(double vx, double vy, double vz) {
		float horizontal = (float) Math.sqrt(vx * vx + vz * vz);
		return (float) (Math.atan2(vy, horizontal) * 180.0 / (float) Math.PI);
	}

	/** Where the projectile goes after hitting iron bars at {@code hit} during {@code step}: a quarter step past the hit. */
	public static Point afterPassThrough(Point hit, Point step) {
		return new Point(hit.x + step.x / 4.0, hit.y + step.y / 4.0, hit.z + step.z / 4.0);
	}

	private static float sin(float radians) {
		return SINE[(int) (radians * 10430.378F) & 65535];
	}

	private static float cos(float radians) {
		return SINE[(int) (radians * 10430.378F + 16384.0F) & 65535];
	}
}
