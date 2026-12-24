package com.goodoldtimes.redpower.micro;

/**
 * What RedPower 2's screwdriver turns, to where, and what it costs. No Minecraft class: a direction
 * is its number in 1.2.5, which the game still uses (0 down, 1 up, 2 north, 3 south, 4 west, 5 east).
 * Spec: {@code docs/modpack/redpower-2-chave-de-fenda.md}.
 */
public final class ScrewdriverRule {
	/** 1.2.5's own 200 plus one, because it broke a tool only past the number. */
	public static final int USES = 201;
	/** Damage of a hit, in all. */
	public static final int ATTACK_DAMAGE = 6;
	/** Uses one turn costs; a refused one costs nothing. */
	public static final int TURN_COST = 1;
	/** Uses one hit on a creature costs. */
	public static final int HIT_COST = 8;
	/** The answer for what does not turn. */
	public static final int REFUSED = -1;

	/** The input side of a repeater for each value of the two low bits of its 1.2.5 metadata. */
	private static final int[] REPEATER_INPUTS = {3, 4, 2, 5};

	private ScrewdriverRule() {
	}

	/**
	 * The new input side of a repeater, one step clockwise seen from above.
	 *
	 * @param input its input side, a horizontal direction
	 */
	public static int repeater(int input) {
		for (int bits = 0; bits < REPEATER_INPUTS.length; bits++) {
			if (REPEATER_INPUTS[bits] == input) {
				return REPEATER_INPUTS[bits + 1 & 3];
			}
		}
		throw new IllegalArgumentException("no repeater has its input at " + input);
	}

	/** The new facing of a dispenser: north, west, south, east; from down to north and from up to south. */
	public static int dispenser(int facing) {
		return (facing & 3 ^ facing >> 2) + 2;
	}

	/** The new facing of a piston, the six directions in number order; {@link #REFUSED} when it is extended. */
	public static int piston(int facing, boolean extended) {
		if (extended) {
			return REFUSED;
		}
		return next(facing, 5);
	}

	/** The rotation after {@code rotation}, back to 0 past {@code max}; {@link #REFUSED} when {@code max} is 0. */
	public static int next(int rotation, int max) {
		if (max == 0) {
			return REFUSED;
		}
		return rotation + 1 > max ? 0 : rotation + 1;
	}
}
