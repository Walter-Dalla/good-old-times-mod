package com.goodoldtimes.forestry.cultivation;

/**
 * The forester, with no game class: each firing grows one sapling or wheat around it for one
 * catalyst. Cells are offsets from the mill.
 */
public final class ForesterRule {
	/** The only item its slot is for. */
	public static final String CATALYST = "good-old-times:catalyst";
	/** The part of a turn one update makes. */
	public static final float SPEED = 0.01F;

	private static final int SIZE_XZ = 21;
	private static final int SIZE_Y = 3;
	private static final int OFFSET_XZ = -10;
	private static final int OFFSET_Y = -1;

	/** The mill around the rule: its turn, its slot and the world. */
	public interface Host extends HarvesterKind.Blocks {
		/** The charge of the mill; 0 at rest. */
		int charge();

		/** Starts the mill. */
		void arm(float speed);

		/** The id of the item in the slot, or null when it is empty. */
		String item();

		/** Takes one item out of the slot. */
		void useOne();

		/** Tries to make the plant a tree, or wheat fully grown; it may have no room. */
		void grow(int dx, int dy, int dz);
	}

	/** What the forester grows. */
	private enum Plant {
		TREE,
		RUBBER_TREE,
		WHEAT
	}

	private final Host host;
	private final AreaCursor cursor = new AreaCursor(SIZE_XZ, SIZE_Y, SIZE_XZ);

	public ForesterRule(Host host) {
		this.host = host;
	}

	/**
	 * One work step: a mill at rest is armed when it has catalyst.
	 *
	 * @return whether it uses its energy: always at rest, even with nothing to arm it
	 */
	public boolean work() {
		if (host.charge() != 0) {
			return false;
		}
		if (hasCatalyst()) {
			host.arm(SPEED);
		}
		return true;
	}

	/**
	 * The firing: goes on with the walk until a plant grows, the area ends or there is no catalyst.
	 * Only the end of the area takes the walk back to its start.
	 */
	public void fire() {
		while (!cursor.finished() && hasCatalyst()) {
			cursor.advance();
			if (growAt(cursor.x() + OFFSET_XZ, cursor.y() + OFFSET_Y, cursor.z() + OFFSET_XZ)) {
				host.useOne();
				break;
			}
		}
		if (cursor.finished()) {
			cursor.reset();
		}
	}

	private boolean hasCatalyst() {
		return CATALYST.equals(host.item());
	}

	private boolean growAt(int dx, int dy, int dz) {
		Plant plant = plantAt(dx, dy, dz);
		if (plant == null) {
			return false;
		}
		host.grow(dx, dy, dz);
		return switch (plant) {
			// Not "is a log": some trees leave something else there, and would grow for free.
			case TREE -> plantAt(dx, dy, dz) != Plant.TREE;
			case RUBBER_TREE -> host.idAt(dx, dy, dz).equals(HarvesterKind.RUBBER_WOOD);
			case WHEAT -> isWheat(dx, dy, dz) && host.ageAt(dx, dy, dz) == HarvesterKind.WHEAT_RIPE_AGE;
		};
	}

	/** The plant to grow in the cell, or null. The farm mushroom is none, nor is IC2's rubber sapling. */
	private Plant plantAt(int dx, int dy, int dz) {
		if (isWheat(dx, dy, dz)) {
			return host.ageAt(dx, dy, dz) < HarvesterKind.WHEAT_RIPE_AGE ? Plant.WHEAT : null;
		}
		String id = host.idAt(dx, dy, dz);
		if (id.equals(HarvesterKind.RUBBER_GERMLING)) {
			return Plant.RUBBER_TREE;
		}
		return id.equals(HarvesterKind.SAPLING_GERMLING) || HarvesterKind.isGameSapling(host, dx, dy, dz) ? Plant.TREE : null;
	}

	private boolean isWheat(int dx, int dy, int dz) {
		return host.idAt(dx, dy, dz).equals(HarvesterKind.WHEAT_BLOCK);
	}

	/** Whether automation may put the item in the slot. */
	public boolean canInsert(String item) {
		return CATALYST.equals(item);
	}

	/** Whether automation may take from the slot: never. */
	public boolean canExtract() {
		return false;
	}

	public AreaCursor.Saved save() {
		return cursor.save();
	}

	/** For loading: the walk goes on where it stopped. */
	public void load(AreaCursor.Saved saved) {
		cursor.load(saved.x(), saved.y(), saved.z(), saved.finished());
	}
}
