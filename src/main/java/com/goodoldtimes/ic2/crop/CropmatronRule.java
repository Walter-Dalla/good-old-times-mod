package com.goodoldtimes.ic2.crop;

/**
 * The crop-matron: an EU sink that walks a 9 × 3 × 9 box around itself, one position per game
 * tick, and cares for each crop stick it finds with the fertilizer, hydration cells and weed-ex of
 * its nine slots. The spec is the "Crop-matron" section of
 * {@code docs/modpack/industrialcraft-2-plantacoes.md}.
 */
public final class CropmatronRule {
	/** EU the crop-matron holds at most. */
	public static final int CAPACITY = 1000;
	/** Largest packet it takes; above it the crop-matron blows up. */
	public static final int MAX_INPUT = 32;
	/** Energy needed for a scan step. */
	public static final int SCAN_FROM = 31;
	/** EU a scan step costs. */
	public static final int SCAN_COST = 1;
	/** EU each care given to a crop costs. */
	public static final int CARE_COST = 10;
	/** How far the scan reaches on x and z, each way. */
	public static final int REACH = 4;
	/** How far the scan reaches up and down. */
	public static final int HEIGHT = 1;
	/** Positions in a full round: 9 × 9 × 3. */
	public static final int ROUND = (2 * REACH + 1) * (2 * REACH + 1) * (2 * HEIGHT + 1);
	/** Slots of each row. */
	public static final int ROW_SLOTS = 3;
	/** All the slots: three rows. */
	public static final int SLOTS = 3 * ROW_SLOTS;

	/** The three rows of slots, in slot order; the first slot of a row is the one used. */
	public enum Row {
		FERTILIZER,
		HYDRATION,
		WEED_EX;

		/** The row's first slot: 0, 3 or 6. */
		public int first() {
			return ordinal() * ROW_SLOTS;
		}
	}

	/** What the crop-matron's rule asks the world. */
	public interface Site {
		/** Whether a crop stick stands at this offset from the crop-matron. */
		boolean cropAt(int dx, int dy, int dz);

		boolean slotEmpty(int slot);

		/** Moves the whole stack of {@code from} into the empty {@code to}. */
		void moveSlot(int from, int to);

		/** Whether the first slot of {@code row} holds the row's item. */
		boolean holds(Row row);

		/**
		 * The crop stick at the offset takes the care of {@code row}'s first slot, as given by a
		 * machine; when it does, the item is used: one fertilizer, the water given from the cell, one
		 * use of the weed-ex can.
		 *
		 * @return whether the crop took it
		 */
		boolean apply(Row row, int dx, int dy, int dz);
	}

	private int energy;
	private int scanX = -REACH;
	private int scanY = -HEIGHT;
	private int scanZ = -REACH;

	public int energy() {
		return energy;
	}

	public void setEnergy(int energy) {
		this.energy = energy;
	}

	/** The offset scanned last on x. */
	public int scanX() {
		return scanX;
	}

	public int scanY() {
		return scanY;
	}

	public int scanZ() {
		return scanZ;
	}

	/** Whether the energy net may send a packet: room for a whole packet. */
	public boolean demandsEnergy() {
		return energy <= CAPACITY - MAX_INPUT;
	}

	/** Adds a packet of at most {@link #MAX_INPUT}; answers the part that did not fit. */
	public int inject(int amount) {
		energy += amount;
		if (energy > CAPACITY) {
			int left = energy - CAPACITY;
			energy = CAPACITY;
			return left;
		}
		return 0;
	}

	/**
	 * One game tick: with {@link #SCAN_FROM} EU or more, a step to the next position (x first, then
	 * z, then y, each wrapping) for {@link #SCAN_COST}; a crop stick there first makes each row
	 * shift its stacks one slot toward its first, then gets fertilizer, hydration and weed-ex, each
	 * for {@link #CARE_COST} when it takes it.
	 *
	 * @return whether the crop-matron scanned (its energy changed)
	 */
	public boolean tick(Site site) {
		if (energy < SCAN_FROM) {
			return false;
		}
		advance();
		energy -= SCAN_COST;
		if (!site.cropAt(scanX, scanY, scanZ)) {
			return true;
		}
		shiftSlots(site);
		for (Row row : Row.values()) {
			if (site.holds(row) && site.apply(row, scanX, scanY, scanZ)) {
				energy -= CARE_COST;
			}
		}
		return true;
	}

	private void advance() {
		scanX++;
		if (scanX <= REACH) {
			return;
		}
		scanX = -REACH;
		scanZ++;
		if (scanZ <= REACH) {
			return;
		}
		scanZ = -REACH;
		scanY++;
		if (scanY > HEIGHT) {
			scanY = -HEIGHT;
		}
	}

	/** In each row, slot 1 into an empty slot 0, then slot 2 into an empty slot 1: one step per scan. */
	private static void shiftSlots(Site site) {
		for (Row row : Row.values()) {
			for (int slot = row.first() + 1; slot < row.first() + ROW_SLOTS; slot++) {
				if (!site.slotEmpty(slot) && site.slotEmpty(slot - 1)) {
					site.moveSlot(slot, slot - 1);
				}
			}
		}
	}

	/** The energy gauge in {@code size} steps: energy × size ÷ {@link #CAPACITY}, rounded down, at most {@code size}. */
	public static int gauge(int energy, int size) {
		if (energy <= 0) {
			return 0;
		}
		return Math.min(size, energy * size / CAPACITY);
	}
}
