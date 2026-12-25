package com.goodoldtimes.ee2.energy;

import java.util.Objects;

import com.goodoldtimes.ee2.KleinStarRule;

/**
 * A stack in a slot of a collector or relay, as plain data; never empty.
 *
 * @param points what each Klein star of the stack holds; 0 in any other item
 * @param data everything else that tells the stack from a plain one of its id (wear, name...), compared with
 *     {@code equals}; null = a plain one
 */
public record EnergyStack(String id, int count, long points, Object data) {
	/** The most of any fuel in one slot, and of whatever a rule merges. */
	static final int MAX = 64;

	public EnergyStack {
		if (count < 1) {
			throw new IllegalArgumentException(id + " x" + count);
		}
	}

	/** A plain stack. */
	public static EnergyStack of(String id, int count) {
		return new EnergyStack(id, count, 0, null);
	}

	public EnergyStack withCount(int count) {
		return new EnergyStack(id, count, points, data);
	}

	/** One item less; null when it was the last. */
	EnergyStack less() {
		return count == 1 ? null : withCount(count - 1);
	}

	boolean isStar() {
		return starLevel() > 0;
	}

	/** Level of a Klein star, 1 to 6; 0 for any other item. */
	int starLevel() {
		return KleinStarRule.levelOf(id);
	}

	/** Points the star still takes. */
	long room() {
		return Math.max(0, KleinStarRule.capacity(starLevel()) - points);
	}

	EnergyStack withPoints(long points) {
		return new EnergyStack(id, count, points, data);
	}

	/**
	 * Whether the two are the same item to the original, which merged them in one slot: for Klein stars, when they
	 * show the same charge.
	 */
	boolean matches(EnergyStack other) {
		return other != null && id.equals(other.id) && Objects.equals(data, other.data) && shownCharge() == other.shownCharge();
	}

	private long shownCharge() {
		return isStar() ? KleinStarRule.wear(points, KleinStarRule.capacity(starLevel())) : 0;
	}
}
