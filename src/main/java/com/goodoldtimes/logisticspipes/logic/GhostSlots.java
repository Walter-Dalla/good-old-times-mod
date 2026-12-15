package com.goodoldtimes.logisticspipes.logic;

import org.jspecify.annotations.Nullable;

/** What a click does to a ghost slot, which shows an item and a count without holding either. */
public final class GhostSlots {
	/** The highest count doubling reaches, whatever the limit of the slot. */
	public static final int DOUBLING_LIMIT = 127;

	private static final int STEP = 1;
	private static final int SHIFT_STEP = 10;

	private GhostSlots() {
	}

	/**
	 * The slot after the click. The stack on the cursor never changes.
	 *
	 * @param slot         what the slot shows, null when empty
	 * @param carried      the item on the cursor, null when there is none
	 * @param carriedCount how many are on the cursor, not read when there is none
	 * @param limit        the highest count the slot takes
	 * @return null when the slot ends up empty
	 */
	public static <K> @Nullable Ghost<K> click(@Nullable Ghost<K> slot, @Nullable K carried, int carriedCount,
			boolean rightButton, boolean shift, int limit) {
		if (carried == null) {
			return slot == null || !rightButton ? null : resized(slot, shift, limit);
		}
		if (slot == null) {
			return new Ghost<>(carried, rightButton ? 1 : Math.min(carriedCount, limit));
		}
		if (!slot.item().equals(carried)) {
			return new Ghost<>(carried, Math.min(carriedCount, limit));
		}
		int step = shift ? SHIFT_STEP : STEP;
		if (rightButton) {
			// A step that does not fit whole is refused, not cut.
			return slot.count() + step <= limit ? new Ghost<>(carried, slot.count() + step) : slot;
		}
		return slot.count() > step ? new Ghost<>(carried, slot.count() - step) : null;
	}

	private static <K> @Nullable Ghost<K> resized(Ghost<K> slot, boolean doubled, int limit) {
		int count = doubled
				? Math.min(slot.count() * 2, Math.min(DOUBLING_LIMIT, limit))
				: slot.count() / 2;
		return count > 0 ? new Ghost<>(slot.item(), count) : null;
	}

	/** The item a slot shows and its count, at least 1. */
	public record Ghost<K>(K item, int count) {
	}
}
