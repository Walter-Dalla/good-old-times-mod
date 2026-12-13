package com.goodoldtimes.ic2.item;

/**
 * The quantum suit's effects with numbers in and out, one method per piece, run once per tick for
 * each player in the order helmet, chestplate, leggings, boots. The per-player state is a
 * {@link State} the caller creates and drops. Each piece pays only from its own charge. Spec: the
 * "Traje quântico" section of {@code docs/modpack/industrialcraft-2-armaduras.md}.
 */
public final class QuantumRule {
	/** The chestplate puts out the player's fire every tick, with or without charge, for no EU. */
	public static final boolean CHESTPLATE_PUTS_OUT_FIRE = true;
	public static final int AIR_COST = 1000;
	/** The helmet refills air below this. */
	public static final int AIR_BELOW = 100;
	public static final int AIR_ADDED = 200;
	public static final int FOOD_COST = 10000;
	/** The helmet feeds while the food level is below this. */
	public static final int FOOD_BELOW = 18;
	public static final int FOOD_POINTS = 1;
	public static final float FOOD_SATURATION_MODIFIER = 0.9F;
	public static final int SPEED_COST = 1000;
	/** The leggings pay {@link #SPEED_COST} once every this many active ticks. */
	public static final int SPEED_TICKS = 10;
	public static final float GROUND_SPEED = 0.22F;
	public static final float WATER_SPEED = 0.1F;
	public static final float WATER_RISE = 0.1F;
	/** On the ground the leggings push only while |x speed| + |z speed| is above this. */
	public static final float MOVING_ABOVE = 0.1F;
	public static final int JUMP_COST = 1000;
	public static final float JUMP_BOOST = 0.3F;
	public static final double JUMP_DECAY = 0.75;
	/** A full-charge boosted jump multiplies the horizontal speeds by this. */
	public static final double FIRST_JUMP_SPEEDUP = 3.5;
	/** Cap of the positive horizontal speeds while the boots are worn. */
	public static final float SPEED_CAP = 6.0F;
	/** The boots soak falls while they hold this much. */
	public static final int FALL_COST = 1000;
	/** A stored fall below this costs nothing. */
	public static final float FALL_SAFE = 3.0F;
	/** A stored fall worth more than this many damage points costs {@link #FALL_COST}. */
	public static final int FALL_PAID_ABOVE = 8;

	/** One player's state between ticks; a new one is the state of a player just arrived. */
	public static final class State {
		private int speedTicker;
		private float jumpCharge = 1.0F;
		private float fallStorage;

		public int speedTicker() {
			return speedTicker;
		}

		public float jumpCharge() {
			return jumpCharge;
		}

		public float fallStorage() {
			return fallStorage;
		}
	}

	/**
	 * What the helmet does this tick; it also always removes poison.
	 *
	 * @param air   the new air value
	 * @param feed  give {@link #FOOD_POINTS} with {@link #FOOD_SATURATION_MODIFIER}
	 * @param spent EU to take from the helmet
	 */
	public record Helmet(int air, boolean feed, int spent) {
	}

	/**
	 * What the leggings do this tick.
	 *
	 * @param push  speed added towards where the player looks, horizontal
	 * @param rise  added to the vertical speed
	 * @param spent EU to take from the leggings
	 */
	public record Leggings(double push, double rise, int spent) {
		public static final Leggings NONE = new Leggings(0, 0, 0);
	}

	/**
	 * What the boots do this tick: the player's new speeds and fall distance.
	 *
	 * @param spent EU to take from the boots
	 */
	public record Boots(double xSpeed, double ySpeed, double zSpeed, float fallDistance, int spent) {
	}

	private QuantumRule() {
	}

	/**
	 * The helmet: air first, then food.
	 *
	 * @param charge    EU in the helmet
	 * @param air       the player's air now
	 * @param foodLevel the player's food level now
	 */
	public static Helmet helmet(int charge, int air, int foodLevel) {
		int left = charge;
		int newAir = air;
		if (left >= AIR_COST && air < AIR_BELOW) {
			newAir = air + AIR_ADDED;
			left -= AIR_COST;
		}
		boolean feed = left >= FOOD_COST && foodLevel < FOOD_BELOW;
		if (feed) {
			left -= FOOD_COST;
		}
		return new Helmet(newAir, feed, charge - left);
	}

	/**
	 * Whether the player starves under the helmet: after the helmet's tick it holds less than
	 * {@link #FOOD_COST}, so it cannot feed, and the food level is 0.
	 *
	 * @param charge    EU left in the helmet after its tick
	 * @param foodLevel the player's food level after the helmet's tick
	 */
	public static boolean starves(int charge, int foodLevel) {
		return charge < FOOD_COST && foodLevel == 0;
	}

	/**
	 * The leggings' speed push.
	 *
	 * @param charge        EU in the leggings
	 * @param speedOnSprint the pack's setting: push while sprinting (true) or while Boost is held
	 * @param jumping       jump key held (only matters in water)
	 */
	public static Leggings leggings(State state, int charge, boolean onGround, boolean inWater, double xSpeed,
			double zSpeed, boolean sprinting, boolean boost, boolean jumping, boolean speedOnSprint) {
		boolean moving = onGround && Math.abs(xSpeed) + Math.abs(zSpeed) > MOVING_ABOVE || inWater;
		boolean asked = speedOnSprint ? sprinting : boost;
		if (charge < SPEED_COST || !moving || !asked) {
			return Leggings.NONE;
		}

		int spent = 0;
		if (++state.speedTicker >= SPEED_TICKS) {
			state.speedTicker = 0;
			spent = SPEED_COST;
		}
		float speed = inWater ? WATER_SPEED : GROUND_SPEED;
		double rise = inWater && jumping ? WATER_RISE : 0;
		return new Leggings(speed, rise, spent);
	}

	/**
	 * The boots: jump recharge, boosted jump, speed cap and fall soaking, in that order.
	 *
	 * @param charge       EU in the boots
	 * @param fallDistance the player's fall distance now
	 */
	public static Boots boots(State state, int charge, boolean onGround, boolean inWater, double xSpeed, double ySpeed,
			double zSpeed, boolean jump, boolean boost, float fallDistance) {
		int left = charge;
		double x = xSpeed;
		double y = ySpeed;
		double z = zSpeed;

		if (left >= JUMP_COST && onGround && state.jumpCharge < 1.0F) {
			state.jumpCharge = 1.0F;
			left -= JUMP_COST;
		}

		if (y >= 0.0 && state.jumpCharge > 0.0F && !inWater) {
			if (jump && boost) {
				if (state.jumpCharge == 1.0F) {
					x *= FIRST_JUMP_SPEEDUP;
					z *= FIRST_JUMP_SPEEDUP;
				}
				y += state.jumpCharge * JUMP_BOOST;
				state.jumpCharge = (float) (state.jumpCharge * JUMP_DECAY);
			} else if (state.jumpCharge < 1.0F) {
				state.jumpCharge = 0.0F;
			}
		}

		if (x > SPEED_CAP) {
			x = SPEED_CAP;
		}
		if (z > SPEED_CAP) {
			z = SPEED_CAP;
		}

		float fall = fallDistance;
		if (left >= FALL_COST) {
			float storage = state.fallStorage;
			if (!(fall < 1.0F) || storage != 0.0F) {
				if (storage > 0.0F && inWater) {
					storage = 0.0F;
				}
				if (fall >= 1.0F) {
					fall -= 1.0F;
					storage++;
				}
				if (onGround) {
					if (storage >= FALL_SAFE && (int) Math.ceil(storage - FALL_SAFE) > FALL_PAID_ABOVE) {
						left -= FALL_COST;
					}
					storage = 0.0F;
				}
				state.fallStorage = storage;
			}
		} else {
			state.fallStorage = 0.0F;
		}

		return new Boots(x, y, z, fall, charge - left);
	}
}
