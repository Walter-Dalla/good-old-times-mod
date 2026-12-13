package com.goodoldtimes.advancedmachines;

/**
 * The supplement slot of the rotary macerator, free of any game class. Some pairs of normal result
 * and supplement give a special result for a batch of placements; the supplement loses one item
 * when the batch ends. The world side sorts the items into the small enums below.
 */
public final class RotarySupplement {
	/** The normal macerating result of the input, as far as the supplement cares. */
	public enum Normal {
		IRON_DUST,
		COPPER_DUST,
		COAL_DUST,
		/** Any other result. */
		OTHER
	}

	/** The item in the supplement slot, as far as the pairs care. */
	public enum Supplement {
		/** Coal or charcoal. */
		COAL,
		/** An item whose own macerating result is tin dust. */
		TIN_DUST_SOURCE,
		WATER_CELL,
		/** Anything else. */
		OTHER
	}

	/** What the machine makes. */
	public enum Result {
		/** The normal macerating result. */
		NORMAL(0),
		/** No result: the machine stalls. */
		NONE(0),
		/** Refined iron dust, the normal count; batch of 128. */
		REFINED_IRON_DUST(128),
		/** Bronze dust, the normal count; batch of 4. */
		BRONZE_DUST(4),
		/** One hydrated coal dust; batch of 8. */
		HYDRATED_COAL_DUST(8);

		private final int batch;

		Result(int batch) {
			this.batch = batch;
		}

		/** Placements a batch of this special result lasts; 0 for NORMAL and NONE. */
		public int batch() {
			return batch;
		}

		/** Count of the result, given the count of the normal one. */
		public int count(int normalCount) {
			return switch (this) {
				case NONE -> 0;
				case HYDRATED_COAL_DUST -> 1;
				default -> normalCount;
			};
		}
	}

	private int left;

	/** Placements left in the batch; 0 with no batch. Not saved, as in 4.1. */
	public int left() {
		return left;
	}

	/** The special result of a pair, or null when the two do not pair. */
	public static Result special(Normal normal, Supplement supplement) {
		if (normal == null || supplement == null) {
			return null;
		}
		if (normal == Normal.IRON_DUST && supplement == Supplement.COAL) {
			return Result.REFINED_IRON_DUST;
		}
		if (normal == Normal.COPPER_DUST && supplement == Supplement.TIN_DUST_SOURCE) {
			return Result.BRONZE_DUST;
		}
		if (normal == Normal.COAL_DUST && supplement == Supplement.WATER_CELL) {
			return Result.HYDRATED_COAL_DUST;
		}
		return null;
	}

	/**
	 * The result for the input now. A pair with no batch going starts one.
	 *
	 * @param normal     the input's normal macerating result, null when it has none
	 * @param supplement the supplement slot, null when empty
	 */
	public Result result(Normal normal, Supplement supplement) {
		if (normal == null) {
			return Result.NONE;
		}
		if (supplement == null) {
			return Result.NORMAL;
		}
		Result special = special(normal, supplement);
		if (left > 0) {
			return special == null ? Result.NONE : special;
		}
		if (special == null) {
			return Result.NORMAL;
		}
		left = special.batch();
		return special;
	}

	/**
	 * Once per output slot that received items from an operation.
	 *
	 * @param supplementPresent whether the supplement slot has an item now
	 * @return whether the supplement loses one item (the batch's last placement)
	 */
	public boolean placed(boolean supplementPresent) {
		if (left == 0) {
			return false;
		}
		if (!supplementPresent) {
			left = 0;
			return false;
		}
		boolean consume = left == 1;
		left--;
		return consume;
	}

	/**
	 * The player clicked the supplement slot.
	 *
	 * @param supplementPresent whether the supplement slot has an item
	 * @return whether the supplement loses one item: a batch going is ended at that cost
	 */
	public boolean slotClicked(boolean supplementPresent) {
		if (!supplementPresent || left == 0) {
			return false;
		}
		left = 0;
		return true;
	}
}
