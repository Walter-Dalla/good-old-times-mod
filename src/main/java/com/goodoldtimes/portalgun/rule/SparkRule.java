package com.goodoldtimes.portalgun.rule;

import java.util.function.DoubleSupplier;

/**
 * The sparks of a shot that cannot open a portal, with no game class: their start, their fall and
 * when they die. Collisions come from the caller. The spec is the section "Projétil" of
 * {@code docs/modpack/portal-gun.md}.
 */
public final class SparkRule {
	/** Sparks per invalid shot. */
	public static final int COUNT = 35;
	/** Sprites to pick from. */
	public static final int SPRITES = 4;
	/** Factor on the particle's usual size. */
	public static final float SIZE_FACTOR = 1.2F;
	/** Taken from the vertical speed at the start of each tick. */
	public static final float GRAVITY = 0.06F;
	/** All three speeds are multiplied by this after each move. */
	public static final float DRAG = 0.98F;
	/** Horizontal speeds are multiplied by this on the ground. */
	public static final float GROUND_DRAG = 0.7F;

	private SparkRule() {
	}

	/** One spark's state. */
	public static final class Spark {
		private double vx;
		private double vy;
		private double vz;
		private final int sprite;
		private int lifetime;
		private boolean alive = true;

		Spark(double vx, double vy, double vz, int sprite, int lifetime) {
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
			this.sprite = sprite;
			this.lifetime = lifetime;
		}

		public double vx() {
			return vx;
		}

		public double vy() {
			return vy;
		}

		public double vz() {
			return vz;
		}

		/** Speeds after the caller's collision handling (a blocked axis goes to zero). */
		public void setVelocity(double vx, double vy, double vz) {
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
		}

		/** 0 … {@link #SPRITES} - 1. */
		public int sprite() {
			return sprite;
		}

		/** Ticks left; counts down, and the spark dies on the tick after it reaches 0. */
		public int lifetime() {
			return lifetime;
		}

		public boolean alive() {
			return alive;
		}
	}

	/** What the move found. */
	public record Contact(boolean onGround, boolean insideBlock) {
		public static final Contact FREE = new Contact(false, false);
	}

	/** Moves the spark by its speeds in the world and reports where it ended. */
	@FunctionalInterface
	public interface Motion {
		/**
		 * @param spark read {@link Spark#vx()}, {@link Spark#vy()}, {@link Spark#vz()}; may zero a
		 *              blocked axis through {@link Spark#setVelocity}
		 * @return {@code insideBlock} = the cell at the new position holds a solid block, or a
		 *         liquid whose surface is above the spark
		 */
		Contact move(Spark spark);
	}

	/**
	 * A new spark from uniform randoms in [0, 1), drawn in this order: two for x, two for y, two for
	 * z, one for the sprite, one for the lifetime.
	 */
	public static Spark spawn(DoubleSupplier random) {
		double vx = (random.getAsDouble() - random.getAsDouble()) * 0.1;
		double vy = (random.getAsDouble() - random.getAsDouble()) * 0.75 + 0.1;
		double vz = (random.getAsDouble() - random.getAsDouble()) * 0.1;
		int sprite = (int) (random.getAsDouble() * SPRITES);
		int lifetime = (int) (12.0 / (random.getAsDouble() * 0.8 + 0.2));
		return new Spark(vx, vy, vz, sprite, lifetime);
	}

	/**
	 * One tick: gravity, the move, drag, the lifetime, the ground (one random, only on the ground)
	 * and the block test. A dead spark does nothing.
	 */
	public static void tick(Spark spark, Motion motion, DoubleSupplier random) {
		if (!spark.alive) {
			return;
		}
		spark.vy -= GRAVITY;
		Contact contact = motion.move(spark);
		spark.vx *= DRAG;
		spark.vy *= DRAG;
		spark.vz *= DRAG;
		if (spark.lifetime-- <= 0) {
			spark.alive = false;
		}
		if (contact.onGround()) {
			if (random.getAsDouble() < 0.5) {
				spark.alive = false;
			}
			spark.vx *= GROUND_DRAG;
			spark.vz *= GROUND_DRAG;
		}
		if (contact.insideBlock()) {
			spark.alive = false;
		}
	}

	/**
	 * The light a spark is drawn with: the light of its place blended towards full by the fourth
	 * power of {@code age / lifetime}. The original never advances a spark's age, so it is drawn
	 * with the light of its place.
	 */
	public static float brightness(float base, int age, int lifetime) {
		float f = (float) age / lifetime;
		f *= f;
		f *= f;
		return base * (1.0F - f) + f;
	}
}
