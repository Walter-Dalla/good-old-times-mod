package com.goodoldtimes.forestry.cultivation;

import java.util.function.IntUnaryOperator;

/**
 * How humus wears out under a farm, with no game class: a plant one layer above and beside it raises
 * its grade on one random tick in {@link #DEGRADE_CHANCE}; past {@link #MAX_GRADE} it is sand.
 */
public final class HumusRule {
	/** The last grade that is still humus; fresh humus is 0. */
	public static final int MAX_GRADE = 2;
	/** A random tick beside a plant raises the grade on one draw in this many. */
	public static final int DEGRADE_CHANCE = 70;

	/** The 3 x 3 one layer above the humus. */
	@FunctionalInterface
	public interface Neighbours {
		/**
		 * Whether the block at this offset is a log or a sapling of the game, or any farm germling.
		 * Rubber wood and the rubber sapling are neither.
		 */
		boolean isPlant(int dx, int dz);
	}

	private HumusRule() {
	}

	/**
	 * Whether this random tick raises the grade. The cells are met from west to east and, in each
	 * column, from north to south; the first plant decides alone: right above the humus it protects it.
	 *
	 * @param chance answers a draw in {@code [0, bound)}; asked only when the plant met wears the humus
	 */
	public static boolean decide(Neighbours above, IntUnaryOperator chance) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (above.isPlant(dx, dz)) {
					return (dx != 0 || dz != 0) && chance.applyAsInt(DEGRADE_CHANCE) == 0;
				}
			}
		}
		return false;
	}

	/** Whether humus of this grade becomes sand, not humus of the next grade, when it wears. */
	public static boolean becomesSand(int grade) {
		return grade >= MAX_GRADE;
	}
}
