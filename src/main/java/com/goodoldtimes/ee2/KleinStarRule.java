package com.goodoldtimes.ee2;

import java.util.List;

/**
 * The rule of the Klein stars, batteries of EMC in six levels, each holding four times the one before
 * ({@code docs/modpack/equivalent-exchange-2-materiais.md} § Estrelas de Klein). Pure: no game class.
 */
public final class KleinStarRule {
	public static final int MIN_LEVEL = 1;
	public static final int MAX_LEVEL = 6;

	private static final long FIRST_CAPACITY = 50_000;
	/** Stars of one level that make one of the next, and how many times more the next one holds. */
	private static final int STEP = 4;
	/** The original drew the charge as wear: 1001 at the lowest charge, 1 on a full star. */
	private static final int MAX_DAMAGE = 1001;
	private static final int CHARGE_STEPS = 1000;
	/** Level 1 first. */
	private static final List<String> IDS = List.of("good-old-times:klein_star_ein", "good-old-times:klein_star_zwei",
			"good-old-times:klein_star_drei", "good-old-times:klein_star_vier", "good-old-times:klein_star_sphere",
			"good-old-times:klein_star_omega");

	private KleinStarRule() {
	}

	/**
	 * What an addition or a removal gave.
	 *
	 * @param points the points of the star afterwards, the same as before when it was refused
	 * @param done   whether it was accepted
	 */
	public record Change(long points, boolean done) {
	}

	/** Level of the star with this id, 1 to 6; 0 = not a Klein star. */
	public static int levelOf(String id) {
		return IDS.indexOf(id) + 1;
	}

	/** The most points a star of {@code level}, 1 to 6, holds. */
	public static long capacity(int level) {
		if (level < MIN_LEVEL || level > MAX_LEVEL) {
			throw new IllegalArgumentException("level " + level);
		}
		long capacity = FIRST_CAPACITY;
		for (int at = MIN_LEVEL; at < level; at++) {
			capacity *= STEP;
		}
		return capacity;
	}

	/** Puts {@code amount} in, only when all of it fits. */
	public static Change add(long points, long amount, long capacity) {
		return points <= capacity - amount ? new Change(points + amount, true) : new Change(points, false);
	}

	/** Takes {@code amount} out, only when the star holds all of it. */
	public static Change take(long points, long amount) {
		return points >= amount ? new Change(points - amount, true) : new Change(points, false);
	}

	/** An empty star shows no bar. */
	public static boolean barVisible(long points) {
		return points > 0;
	}

	/** How full the bar is, 0 to almost 1, in the original's steps of a thousandth of the capacity. */
	public static float barFill(long points, long capacity) {
		return points <= 0 ? 0.0F : (float) (MAX_DAMAGE - damage(points, capacity)) / MAX_DAMAGE;
	}

	/**
	 * Length of the bar out of {@code width}, rounded to the nearest from the original's wear as the game
	 * did: a full star fills it, half a star gives 6 of 13, and a charge too small for a pixel gives 0.
	 */
	public static int barWidth(long points, long capacity, int width) {
		return points <= 0 ? 0 : (int) Math.round(width - damage(points, capacity) * (double) width / MAX_DAMAGE);
	}

	/** The wear the original showed the charge as: 0 on an empty star, 1001 at the lowest charge, 1 on a full one. */
	public static long wear(long points, long capacity) {
		return points == 0 ? 0 : damage(points, capacity);
	}

	private static long damage(long points, long capacity) {
		return points > capacity ? 1 : MAX_DAMAGE - points / (capacity / CHARGE_STEPS);
	}
}
