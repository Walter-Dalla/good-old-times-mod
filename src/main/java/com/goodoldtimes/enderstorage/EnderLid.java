package com.goodoldtimes.enderstorage;

/**
 * The lid of an ender chest: one step per tick towards open while players have the frequency
 * open, towards closed otherwise, with the chest sounds, and the angle the renderer draws.
 *
 * <p>The block entity keeps {@code lidAngle}, {@code prevLidAngle}, {@code numUsingPlayers} and
 * {@code ticksSinceSync}, all starting at 0 when the chest is created.
 */
public final class EnderLid {
	/** Volume of the open and close sounds; the pitch is the caller's random 0.9…1.0. */
	public static final float SOUND_VOLUME = 0.5F;

	private static final float SPEED = 0.1F;
	private static final float CLOSE_SOUND_AT = 0.5F;
	/** The original's value of pi. */
	private static final double PI = 3.141593;

	private EnderLid() {
	}

	/** Result of one tick: the new angle and the sounds to play. */
	public record Step(float angle, boolean openSound, boolean closeSound) {
	}

	/** One tick of the lid at {@code angle} (0 closed, 1 open) with {@code users} players on the frequency. */
	public static Step step(float angle, int users) {
		boolean openSound = users > 0 && angle == 0.0F;
		boolean closeSound = false;
		if (users == 0 && angle > 0.0F || users > 0 && angle < 1.0F) {
			float before = angle;
			if (users > 0) {
				angle += SPEED;
			} else {
				angle -= SPEED;
			}
			if (angle > 1.0F) {
				angle = 1.0F;
			}
			if (angle < CLOSE_SOUND_AT && before >= CLOSE_SOUND_AT) {
				closeSound = true;
			}
			if (angle < 0.0F) {
				angle = 0.0F;
			}
		}
		return new Step(angle, openSound, closeSound);
	}

	/**
	 * Whether the server sends the user count to clients this tick. {@code ticksSinceSync} is the
	 * counter already incremented for this tick; {@code sentUsers} is the count last sent.
	 */
	public static boolean syncDue(int ticksSinceSync, int sentUsers, int users) {
		return ticksSinceSync % 20 == 0 || users != sentUsers;
	}

	/** Drawn lid rotation in radians around the hinge: 0 closed, about −π/2 open. */
	public static double radians(float angle) {
		float a = 1.0F - angle;
		a = 1.0F - a * a * a;
		return a * PI * -0.5;
	}
}
