package com.goodoldtimes.ee2.energy;

import java.util.List;
import java.util.Objects;

import com.goodoldtimes.ee2.KleinStarRule;

/**
 * A stack in a slot of a collector or relay, as plain data; never empty.
 *
 * @param points what each Klein star of the stack holds; 0 in any other item
 * @param data everything else that tells the stack from a plain one of its id (wear, name...), compared with
 *     {@code equals}; null = a plain one
 */
public record MachineStack(String id, int count, long points, Object data) {
	/** The most of any fuel in one slot, and of whatever a rule merges. */
	static final int MAX = 64;

	/** Level 1 first. */
	private static final List<String> KLEIN_STARS = List.of("good-old-times:klein_star_ein", "good-old-times:klein_star_zwei",
			"good-old-times:klein_star_drei", "good-old-times:klein_star_vier", "good-old-times:klein_star_sphere",
			"good-old-times:klein_star_omega");
	/** The original kept a star's charge as wear, in thousandths of the capacity. */
	private static final int CHARGE_STEPS = 1000;

	public MachineStack {
		if (count < 1) {
			throw new IllegalArgumentException(id + " x" + count);
		}
	}

	/** A plain stack. */
	public static MachineStack of(String id, int count) {
		return new MachineStack(id, count, 0, null);
	}

	public MachineStack withCount(int count) {
		return new MachineStack(id, count, points, data);
	}

	/** One item less; null when it was the last. */
	MachineStack less() {
		return count == 1 ? null : withCount(count - 1);
	}

	boolean isStar() {
		return starLevel() > 0;
	}

	/** Level of a Klein star, 1 to 6; 0 for any other item. */
	int starLevel() {
		return KLEIN_STARS.indexOf(id) + 1;
	}

	/** Points the star still takes. */
	long room() {
		return Math.max(0, KleinStarRule.capacity(starLevel()) - points);
	}

	MachineStack withPoints(long points) {
		return new MachineStack(id, count, points, data);
	}

	/**
	 * Whether the two are the same item to the original, which merged them in one slot: for Klein stars, when they
	 * show the same charge.
	 */
	boolean matches(MachineStack other) {
		return other != null && id.equals(other.id) && Objects.equals(data, other.data) && shownCharge() == other.shownCharge();
	}

	/** The steps of the star's bar; -1 when it is empty, which is told apart from less than one step. */
	private long shownCharge() {
		if (points == 0) {
			return -1;
		}
		return Math.min(CHARGE_STEPS, points / (KleinStarRule.capacity(starLevel()) / CHARGE_STEPS));
	}
}
