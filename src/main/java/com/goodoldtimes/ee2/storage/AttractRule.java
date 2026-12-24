package com.goodoldtimes.ee2.storage;

import java.util.List;

import com.goodoldtimes.ee2.storage.StorageEffects.Slot;

/**
 * The attraction of a storage with a Black Hole Band or a Void Ring: how dropped items fly to it, when it takes
 * them, and the slot they go to.
 */
public final class AttractRule {
	/** Around the chest's block position. */
	public static final Params CHEST = new Params(-0.5, 1.25, 2);
	/**
	 * Around the block the eyes of the player who carries the bag are in: {@code floor(x), floor(y + 1.62),
	 * floor(z)} from the position of the feet, sneaking or not. The y of the original's player was the eye.
	 */
	public static final Params BAG = new Params(-0.55, 0.55, 1);

	private static final double REACH = 6;
	private static final double MAX_PULL = 0.1;

	private AttractRule() {
	}

	/** Speed added to an entity, in blocks per tick. */
	public record Vec(double x, double y, double z) {
	}

	/**
	 * The geometry of one storage. Every position is that of the entity's centre relative to the corner, the
	 * lowest corner of the block the storage is in.
	 *
	 * @param grabMin lower limit of the grab box on each axis, from the corner
	 * @param grabMax its upper limit
	 * @param lootBallPulls times a loot ball is pulled in one tick; a dropped item is pulled once
	 */
	public record Params(double grabMin, double grabMax, int lootBallPulls) {
		/** Limits of the search box on each axis, from the corner. */
		public static final double SEARCH_MIN = -10;
		public static final double SEARCH_MAX = 10;
		/** The point entities are pulled to, on each axis, from the corner. */
		public static final double CENTRE = 0.5;

		/** The speed one pull adds, or null out of reach: more than 6 blocks from the centre. */
		public Vec pull(double dx, double dy, double dz) {
			double x = CENTRE - dx;
			double y = CENTRE - dy;
			double z = CENTRE - dz;
			double q = x * x + y * y + z * z;
			q *= q;
			if (q > Math.pow(REACH, 4)) {
				return null;
			}
			if (q == 0) {
				return new Vec(0, 0, 0); // the original divided by zero here and lost the entity
			}
			return new Vec(speed(x, q), speed(y, q), speed(z, q));
		}

		/**
		 * Whether the box of an entity overlaps the grab box; touching its face is not enough.
		 *
		 * @param halfWidth half the entity's width, 0.125 for a dropped item and for a loot ball
		 * @param halfHeight half its height, the same 0.125 for both
		 */
		public boolean grabs(double dx, double dy, double dz, double halfWidth, double halfHeight) {
			return overlaps(dx, halfWidth) && overlaps(dy, halfHeight) && overlaps(dz, halfWidth);
		}

		private boolean overlaps(double offset, double half) {
			return offset + half > grabMin && offset - half < grabMax;
		}

		private static double speed(double delta, double q) {
			return Math.clamp(delta * 0.02F / q * Math.pow(REACH, 3), -MAX_PULL, MAX_PULL) * 1.2;
		}
	}

	/** A stack to be taken in, with the key of {@link Slot#mergeKey}. {@code maxCount} is the size of a full stack of it. */
	public record Piece(String mergeKey, int count, int maxCount) {
	}

	/**
	 * The slot that takes the whole stack, or -1: a stack is never split. It is the first visible slot that is
	 * empty or holds a stack with the same merge key and room for all of it. The original deleted a stack that no slot took; here
	 * it stays in the world.
	 */
	public static int fit(List<Slot> slots, Piece piece, int visible) {
		for (int i = 0; i < Math.min(visible, slots.size()); i++) {
			Slot slot = slots.get(i);
			if (slot.isEmpty() || slot.mergeKey().equals(piece.mergeKey()) && slot.count() <= piece.maxCount() - piece.count()) {
				return i;
			}
		}
		return -1;
	}
}
