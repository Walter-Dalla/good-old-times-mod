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
	/** Around the block position of the player who carries the bag. */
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

		/** Whether a point is in the grab box, its faces left out. */
		public boolean grabs(double dx, double dy, double dz) {
			return inGrabBox(dx) && inGrabBox(dy) && inGrabBox(dz);
		}

		private boolean inGrabBox(double offset) {
			return offset > grabMin && offset < grabMax;
		}

		private static double speed(double delta, double q) {
			return Math.clamp(delta * 0.02F / q * Math.pow(REACH, 3), -MAX_PULL, MAX_PULL) * 1.2;
		}
	}

	/** A stack to be taken in. {@code maxCount} is the size of a full stack of it. */
	public record Piece(String id, int count, int maxCount) {
	}

	/**
	 * The slot that takes the whole stack, or -1: a stack is never split. It is the first visible slot that is
	 * empty or holds the same item with room for all of it. The original deleted a stack that no slot took; here
	 * it stays in the world.
	 *
	 * <p>Two stacks merge when their ids are equal: the caller gives different ids to stacks of one item that
	 * must not merge (a name, an enchantment).
	 */
	public static int fit(List<Slot> slots, Piece piece, int visible) {
		for (int i = 0; i < Math.min(visible, slots.size()); i++) {
			Slot slot = slots.get(i);
			if (slot.isEmpty() || slot.id().equals(piece.id()) && slot.count() <= piece.maxCount() - piece.count()) {
				return i;
			}
		}
		return -1;
	}
}
