package com.goodoldtimes.forestry;

/**
 * How bog earth turns into peat, with no game class: water in the 3 x 3 of its own layer and one
 * chance in {@link #MATURE_CHANCE} per random tick raise its maturity by one, up to
 * {@link #MAX_MATURITY}; mature, it gives peat and dirt, otherwise a fresh bog earth.
 */
public final class BogEarthRule {
	/** The maturity at which bog earth has become peat. */
	public static final int MAX_MATURITY = 3;
	/** A moistened random tick raises the maturity on one draw in this many. */
	public static final int MATURE_CHANCE = 13;

	/** What a broken bog earth gives. */
	public enum Drops {
		/** One bog earth, maturity lost. */
		BOG_EARTH,
		/** One peat and one dirt. */
		PEAT_AND_DIRT
	}

	/** Whether the block at the offset {@code dx}, {@code dz} of the bog earth's own layer is water. */
	@FunctionalInterface
	public interface Layer {
		boolean isWater(int dx, int dz);
	}

	private BogEarthRule() {
	}

	/** True when any of the nine blocks of the 3 x 3 centred on the bog earth, itself included, is water. */
	public static boolean moistened(Layer layer) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (layer.isWater(dx, dz)) {
					return true;
				}
			}
		}
		return false;
	}

	/** The nine cells row by row (north to south, west to east), the bog earth in the middle. */
	public static boolean moistened(boolean... cells) {
		if (cells.length != 9) {
			throw new IllegalArgumentException("nine cells expected, got " + cells.length);
		}
		return moistened((dx, dz) -> cells[(dz + 1) * 3 + dx + 1]);
	}

	/**
	 * The maturity after a moistened tick whose draw in {@code [0, MATURE_CHANCE)} was {@code roll}:
	 * one more when the draw is 0 and the bog earth is not yet mature.
	 */
	public static int mature(int maturity, int roll) {
		return roll == 0 && maturity < MAX_MATURITY ? maturity + 1 : maturity;
	}

	/** What a bog earth of this maturity gives when broken. */
	public static Drops drops(int maturity) {
		return maturity >= MAX_MATURITY ? Drops.PEAT_AND_DIRT : Drops.BOG_EARTH;
	}
}
