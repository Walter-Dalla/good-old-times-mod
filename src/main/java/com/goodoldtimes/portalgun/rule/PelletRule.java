package com.goodoldtimes.portalgun.rule;

import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

/**
 * The energy pellet, its launcher and its catcher, with no game class: the launcher's timeline, what
 * turns the pellet, what ends it and its hum. The spec is the section "Esfera de energia" of
 * {@code docs/modpack/portal-gun-energia.md}.
 *
 * <p>Faces are numbered as {@code Direction.get3DDataValue()}: 0 down, 1 up, 2 north (-z),
 * 3 south (+z), 4 west (-x), 5 east (+x).
 */
public final class PelletRule {
	/** Blocks per tick, along the launcher's facing. */
	public static final double SPEED = 0.2751;
	/** Width of the pellet's box. The original's box is flat, at the height of the pellet's position. */
	public static final double SIZE = 0.4;
	/** The pellet is born this far outside the launcher's face. */
	public static final double START_GAP = 0.001;
	/** This many bounces start the fade. */
	public static final int MAX_BOUNCES = 10;
	/** This many blocks from the launcher start the fade. */
	public static final double MAX_DISTANCE = 300.0;
	/** This many ticks of flight start the fade. */
	public static final int MAX_TICKS = 1200;
	/** The fade counter the pellet ends at. */
	public static final int FADE = 15;
	/** The fade counter a heat beam sets on every tick it crosses the pellet. */
	public static final int BEAM_FADE = 10;
	/** Ticks from the launch sound to the pellet. */
	public static final int CHARGE = 10;
	/** Ticks from the launch sound to the end of the launch. */
	public static final int LAUNCH_ENDS = 20;
	/** Ticks from the end of a pellet to its launcher's next launch. */
	public static final int REFIRE = 20;
	/** Ticks between two pieces of the hum. */
	public static final int HUM_PERIOD = 2;
	/** Pieces of the hum, played in order. */
	public static final int HUM_PIECES = 17;
	/** A catcher takes a pellet that moves into its face faster than this. */
	public static final double CATCH_SPEED = 0.1;
	/** Pack option {@code hepMode = 1}: a living thing touched has its health set to 1 and takes {@link #KILL_DAMAGE}. */
	public static final int KILL_MODE = 1;
	/** Damage dealt after the health is set to 1. */
	public static final int KILL_DAMAGE = 20;
	/** Pack option {@code hepCanBeReleased = 1}: a sneaking click puts a caught pellet back in flight. */
	public static final boolean CAN_BE_RELEASED = true;

	/** Half the side of a test cube, the square the pellet is turned by. */
	private static final double CUBE_HALF = 0.4625;
	/** Below this horizontal speed (and above {@link #STEEP}) the pellet meets a cube from above or below. */
	private static final double FLAT = 0.1;
	/** Above this vertical speed (and below {@link #FLAT}) the pellet meets a cube from above or below. */
	private static final double STEEP = 0.2;

	private PelletRule() {
	}

	/** Where a pellet is born in front of a launcher (or a catcher that releases it): its position, which its path is traced from. */
	public static Point start(int facing, int x, int y, int z) {
		double out = 0.5 + START_GAP;
		Point normal = normal(facing);
		return new Point(x + 0.5 + normal.x() * out, y + 0.5 + normal.y() * out, z + 0.5 + normal.z() * out);
	}

	/** The speed of a pellet leaving a block that faces {@code facing}. */
	public static Point velocity(int facing) {
		Point normal = normal(facing);
		return new Point(normal.x() * SPEED, normal.y() * SPEED, normal.z() * SPEED);
	}

	/** The speed after a block face: the axis of {@code face} flips. */
	public static Point bounce(double vx, double vy, double vz, int face) {
		return switch (face >> 1) {
			case 0 -> new Point(vx, -vy, vz);
			case 1 -> new Point(vx, vy, -vz);
			default -> new Point(-vx, vy, vz);
		};
	}

	/** Whether the pellet's life is over and its fade counter goes up this tick. */
	public static boolean fades(int bounces, double distanceFromLauncher, int ticks) {
		return bounces >= MAX_BOUNCES || distanceFromLauncher >= MAX_DISTANCE || ticks >= MAX_TICKS;
	}

	/** Whether the pellet bursts this tick with no fade: water (with a bubble) or lava. */
	public static boolean endsAtOnce(boolean inWater, boolean inLava) {
		return inWater || inLava;
	}

	/**
	 * The pellet's fade.
	 *
	 * @param pastLife a heat beam crossed the pellet: it fades from now on, whatever {@link #fades} says
	 * @param ticks    the fade counter
	 */
	public record Fade(boolean pastLife, int ticks) {
		public static final Fade NONE = new Fade(false, 0);

		/** A heat beam crosses the pellet this tick. */
		public Fade crossedByBeam() {
			return new Fade(true, BEAM_FADE);
		}

		/** One tick of the pellet; {@code fades} is {@link PelletRule#fades}. */
		public Fade step(boolean fades) {
			return pastLife || fades ? new Fade(pastLife, ticks + 1) : this;
		}

		/** The pellet bursts and its launcher starts the refire delay. */
		public boolean ended() {
			return ticks >= FADE;
		}
	}

	/** What a catcher does to a pellet whose path meets it. */
	public enum Catch {
		/** The catcher takes the pellet. */
		CATCH,
		/** The catcher turns the pellet as any block face does. */
		BOUNCE,
		/** The pellet flies on through the catcher. */
		PASS
	}

	/** How fast a pellet moves into the face of a block that faces {@code facing}; negative = away from it. */
	public static double speedIntoFace(int facing, double vx, double vy, double vz) {
		return switch (facing) {
			case 0 -> vy;
			case 1 -> -vy;
			case 2 -> vz;
			case 3 -> -vz;
			case 4 -> vx;
			default -> -vx;
		};
	}

	/**
	 * A pellet's path meets a catcher.
	 *
	 * @param speedIntoFace               {@link #speedIntoFace} of the catcher's facing
	 * @param catcherActive               the catcher already holds a pellet
	 * @param pelletInsideTheCatcherCell  the pellet's position is in the catcher's own cell
	 */
	public static Catch catcher(double speedIntoFace, boolean catcherActive, boolean pelletInsideTheCatcherCell) {
		if (!(speedIntoFace > CATCH_SPEED)) {
			return Catch.PASS;
		}
		if (!catcherActive) {
			return Catch.CATCH;
		}
		return pelletInsideTheCatcherCell ? Catch.BOUNCE : Catch.PASS;
	}

	/**
	 * A launcher's state, all of it saved.
	 *
	 * @param launching a launch is going on
	 * @param timer     the tick of the launch the next step plays, 0 … {@link #LAUNCH_ENDS}
	 * @param refire    ticks to the next launch after a pellet ended, 0 = none pending
	 * @param powered   the signal of the last step
	 */
	public record Launcher(boolean launching, int timer, int refire, boolean powered) {
		public static final Launcher IDLE = new Launcher(false, 0, 0, false);

		/** A pellet of this launcher ended, in whatever way but a catcher: the refire delay starts. */
		public Launcher pelletEnded() {
			return new Launcher(launching, timer, REFIRE, powered);
		}
	}

	/**
	 * What one tick of a launcher does.
	 *
	 * @param next     the new state
	 * @param charges  a launch starts: the launch sound
	 * @param releases the pellet leaves
	 * @param ends     the launch is over
	 */
	public record LauncherStep(Launcher next, boolean charges, boolean releases, boolean ends) {
	}

	/**
	 * One tick of a launcher: a rising signal launches, and so does the end of the refire delay while
	 * the signal is on; a launch under way is never restarted, and goes on when the signal drops. A
	 * pellet still flying does not hold back a new rising signal.
	 */
	public static LauncherStep launcher(Launcher state, boolean signal) {
		boolean launching = state.launching();
		int timer = state.timer();
		int refire = state.refire();
		boolean wanted = signal && !state.powered();
		if (refire > 0) {
			refire--;
			wanted |= refire == 0 && signal;
		}
		if (wanted && !launching) {
			launching = true;
			timer = 0;
		}
		if (!launching) {
			return new LauncherStep(new Launcher(false, 0, refire, signal), false, false, false);
		}
		boolean ends = timer >= LAUNCH_ENDS;
		Launcher next = ends ? new Launcher(false, 0, refire, signal) : new Launcher(true, timer + 1, refire, signal);
		return new LauncherStep(next, timer == 0, timer == CHARGE, ends);
	}

	/** The hum piece after {@code piece}: 1 … {@link #HUM_PIECES}, then 1 again. */
	public static int nextHum(int piece) {
		return piece >= HUM_PIECES ? 1 : piece + 1;
	}

	/**
	 * The speed after a test cube. A steep pellet only turns its vertical speed. Any other is mirrored
	 * by the side of the cube its line of flight meets nearest to it, sides turned by the cube's yaw;
	 * the vertical speed stays.
	 *
	 * <p>The original finds the meeting point with slopes, which a side parallel to x or z does not
	 * have, and falls back to the side that faces +z at yaw 0. So a cube squared to the axes lets a
	 * pellet along x through at yaw 0 and 180, and one along z at 90 and 270. This is kept; only the
	 * arithmetic is done relative to the cube, so that it does not lose precision far from the origin.
	 *
	 * @param x    position of the pellet relative to the cube's centre
	 * @param z    position of the pellet relative to the cube's centre
	 * @param yaw  the cube's yaw in degrees
	 */
	public static Point bounceOffCube(double x, double z, double vx, double vy, double vz, float yaw) {
		if (Math.abs(vx) + Math.abs(vz) < FLAT && Math.abs(vy) > STEEP) {
			return new Point(vx, -vy, vz);
		}
		double sin = CUBE_HALF * Math.sin(Math.toRadians(yaw));
		double cos = CUBE_HALF * Math.cos(Math.toRadians(yaw));
		double[] cornerX = {cos - sin, -sin - cos, sin - cos, sin + cos};
		double[] cornerZ = {sin + cos, cos - sin, -sin - cos, sin - cos};
		int side = sideMet(x, z, vx, vz, cornerX, cornerZ);
		int end = (side + 1) % 4;
		double alongX = (cornerX[side] - cornerX[end]) / (2.0 * CUBE_HALF);
		double alongZ = (cornerZ[side] - cornerZ[end]) / (2.0 * CUBE_HALF);
		double along = vx * alongX + vz * alongZ;
		return new Point(2.0 * along * alongX - vx, vy, 2.0 * along * alongZ - vz);
	}

	/** The side (from corner i to corner i + 1) the line of flight meets nearest to the pellet, or 0 when there is none or two are as near (a corner). */
	private static int sideMet(double x, double z, double vx, double vz, double[] cornerX, double[] cornerZ) {
		double slope = (z + vz - z) / (x + vx - x);
		if (Double.isInfinite(slope)) {
			// A line along z has no slope over x: the same search with the axes exchanged.
			return sideMet(z, x, vz, vx, cornerZ, cornerX);
		}
		int nearest = 0;
		float nearestDistance = Float.POSITIVE_INFINITY;
		for (int i = 0; i < 4; i++) {
			int j = (i + 1) % 4;
			float sideSlope = (float) ((cornerZ[i] - cornerZ[j]) / (cornerX[i] - cornerX[j]));
			float meetX = (float) ((z - slope * x + sideSlope * cornerX[i] - cornerZ[i]) / (sideSlope - slope));
			float meetZ = (float) (sideSlope * (meetX - cornerX[i]) + cornerZ[i]);
			if (between(meetX, cornerX[i], cornerX[j]) && between(meetZ, cornerZ[i], cornerZ[j])) {
				double offX = x - meetX;
				double offZ = z - meetZ;
				float distance = (float) Math.sqrt(offX * offX + offZ * offZ);
				if (distance < nearestDistance) {
					nearest = i;
					nearestDistance = distance;
				} else if (distance == nearestDistance) {
					nearest = 0;
				}
			}
		}
		return nearest;
	}

	/** False for a value that is not a number, which is how a side with no slope is never met. */
	private static boolean between(double value, double a, double b) {
		return a <= value && b >= value || a >= value && b <= value;
	}

	private static Point normal(int facing) {
		return switch (facing) {
			case 0 -> new Point(0, -1, 0);
			case 1 -> new Point(0, 1, 0);
			case 2 -> new Point(0, 0, -1);
			case 3 -> new Point(0, 0, 1);
			case 4 -> new Point(-1, 0, 0);
			default -> new Point(1, 0, 0);
		};
	}
}
