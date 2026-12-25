package com.goodoldtimes.ee2.armor;

import com.goodoldtimes.ic2.item.ArmorRule;
import com.goodoldtimes.ic2.item.ArmorRule.Slot;

/**
 * What each piece of matter armour holds of a hit, as a {@link ArmorRule.Piece} of the armour step
 * ({@code docs/modpack/equivalent-exchange-2-armaduras.md}, Absorção). Pure: no game class.
 */
public final class MatterArmorRule {
	private static final double OUTER_SHARE = 0.2;
	private static final double MIDDLE_SHARE = 0.3;
	/** Above the 0 of every other piece: on a fall the boots act alone first. */
	private static final int FALL_PRIORITY = 1;

	/** The three sets, with their limits in {@link ArmorRule#SCALE}ths of a damage point. */
	public enum Matter {
		DARK(100, 150, 5),
		RED(150, 225, 10),
		RED_PLUS(250, 375, 15);

		private final int outerLimit;
		private final int middleLimit;
		private final int fallLimit;

		/**
		 * @param outerLimit  of the helmet and of the boots
		 * @param middleLimit of the chestplate and of the leggings
		 * @param fallLimit   of the boots on a fall
		 */
		Matter(int outerLimit, int middleLimit, int fallLimit) {
			this.outerLimit = outerLimit;
			this.middleLimit = middleLimit;
			this.fallLimit = fallLimit;
		}
	}

	/** Where a hit comes from, as far as armour cares. */
	public enum Cause {
		FALL,
		/** Hunger, drowning, the void: common armour holds none of it, these pieces hold it as any other. */
		PAST_ARMOR,
		OTHER
	}

	private MatterArmorRule() {
	}

	/** The boots on a fall leave the shared part: they hold up to their small limit, and the other pieces share the rest. */
	public static ArmorRule.Piece piece(Matter matter, Slot slot, Cause cause) {
		if (slot == Slot.BOOTS && cause == Cause.FALL) {
			return new ArmorRule.Piece(FALL_PRIORITY, 1.0, matter.fallLimit);
		}
		return isOuter(slot) ? new ArmorRule.Piece(0, OUTER_SHARE, matter.outerLimit) : new ArmorRule.Piece(0, MIDDLE_SHARE, matter.middleLimit);
	}

	/** Points the piece shows on the armour bar, the same in the three sets; they hold nothing. */
	public static int shown(Slot slot) {
		return isOuter(slot) ? 4 : 6;
	}

	private static boolean isOuter(Slot slot) {
		return slot == Slot.HELMET || slot == Slot.BOOTS;
	}
}
