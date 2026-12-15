package com.goodoldtimes.redpower.world;

/**
 * How flax is planted, grows, stands and drops, with no game class. Stages 0 to 3 grow in one block;
 * the grown plant is two blocks, {@link #LOWER_HALF} under {@link #UPPER_HALF}.
 */
public final class FlaxRule {
	/** The stage of a seed just planted. */
	public static final int PLANTED = 0;
	/** The stage of the lower block of the grown plant. */
	public static final int LOWER_HALF = 4;
	/** The stage of the upper block of the grown plant. */
	public static final int UPPER_HALF = 5;
	/** The least light above the plant that lets it grow. */
	public static final int MIN_LIGHT = 9;
	/** A random tick that meets the conditions grows the plant on one draw in this many. */
	public static final int GROWTH_CHANCE = 30;

	private static final int SEED_ROLLS = 3;
	private static final int SEED_ROLL_SIDES = 8;
	private static final int STRING_ROLL_SIDES = 3;

	/** A draw in {@code [0, bound)}. */
	@FunctionalInterface
	public interface Dice {
		int nextInt(int bound);
	}

	private FlaxRule() {
	}

	/** Whether a seed used on the top of a block takes: moist farmland with two blocks of air over it. */
	public static boolean canPlant(boolean moistFarmlandBelow, boolean airAt, boolean airAbove) {
		return moistFarmlandBelow && airAt && airAbove;
	}

	/**
	 * Whether a random tick takes the plant from {@code stage} to {@code stage + 1}. The dice is drawn
	 * only when every other condition holds. See {@link #placesUpperHalf} for the block above.
	 */
	public static boolean grows(int stage, int lightAbove, boolean moistFarmlandBelow, boolean airAbove, Dice dice) {
		return canGrow(stage, lightAbove, moistFarmlandBelow, airAbove) && dice.nextInt(GROWTH_CHANCE) == 0;
	}

	/** Whether bone meal takes the plant straight to {@link #LOWER_HALF}, with the upper half above it. */
	public static boolean fertilize(int stage, int lightAbove, boolean moistFarmlandBelow, boolean airAbove) {
		return canGrow(stage, lightAbove, moistFarmlandBelow, airAbove);
	}

	/** Whether a plant that has just reached {@code newStage} also puts {@link #UPPER_HALF} in the block above. */
	public static boolean placesUpperHalf(int newStage) {
		return newStage == LOWER_HALF;
	}

	/**
	 * Whether the plant stays up: the upper half on a lower half, the others on farmland (moist or
	 * dry), and a plant still growing only with air above.
	 */
	public static boolean survives(int stage, boolean farmlandBelow, boolean lowerHalfBelow, boolean airAbove) {
		if (stage == UPPER_HALF) {
			return lowerHalfBelow;
		}
		return farmlandBelow && (stage == LOWER_HALF || airAbove);
	}

	/** How much string one broken block of the plant gives. */
	public static int strings(int stage, int fortune, Dice dice) {
		if (stage < LOWER_HALF) {
			return 0;
		}
		return 1 + dice.nextInt(STRING_ROLL_SIDES) + dice.nextInt(1 + fortune);
	}

	/** How many seeds one broken block of the plant gives: each draw is a seed more often the riper the plant. */
	public static int seeds(int stage, int fortune, Dice dice) {
		int ripeness = Math.min(stage, LOWER_HALF);
		int seeds = 0;
		for (int roll = 0; roll < SEED_ROLLS + fortune; roll++) {
			if (dice.nextInt(SEED_ROLL_SIDES) <= ripeness) {
				seeds++;
			}
		}
		return seeds;
	}

	/** The height of the plant's shape, in blocks. */
	public static float height(int stage) {
		return Math.min(1.0F, 0.1F + 0.25F * stage);
	}

	private static boolean canGrow(int stage, int lightAbove, boolean moistFarmlandBelow, boolean airAbove) {
		return stage < LOWER_HALF && lightAbove >= MIN_LIGHT && moistFarmlandBelow && airAbove;
	}
}
