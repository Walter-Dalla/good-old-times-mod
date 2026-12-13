package com.goodoldtimes.buildcraft.builders;

/**
 * The patterns of the BuildCraft 3.1.5 filler, free of any game class. Each call of
 * {@link #iterate} does at most one block (places one or breaks one) and answers whether the
 * pattern is done. No pattern keeps anything between calls: every call reads the cells again.
 * The order of the constants is the order the original registered them; {@link #id()} follows it.
 */
public enum FillerPattern {
	/** Fills the whole box, bottom layer first. */
	FILL {
		@Override
		public boolean iterate(FillerCells cells, Bounds box, boolean hasMaterial) {
			return fill(cells, box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax(), hasMaterial);
		}
	},
	/**
	 * Fills every hole under the box floor down to solid ground, deepest layer first, then clears
	 * from the box floor up to {@link FillerCells#topY()}, whatever the box top.
	 */
	FLATTEN {
		@Override
		public boolean iterate(FillerCells cells, Bounds box, boolean hasMaterial) {
			int sizeX = box.xMax() - box.xMin() + 1;
			int sizeZ = box.zMax() - box.zMin() + 1;
			boolean[][] closed = new boolean[sizeX][sizeZ];
			int[] last = null;
			for (int y = box.yMin() - 1; y >= cells.bottomY(); y--) {
				boolean layerHasHole = false;
				for (int x = box.xMin(); x <= box.xMax(); x++) {
					for (int z = box.zMin(); z <= box.zMax(); z++) {
						if (closed[x - box.xMin()][z - box.zMin()]) {
							continue;
						}
						if (cells.soft(x, y, z)) {
							layerHasHole = true;
							last = new int[] {x, y, z};
						} else {
							closed[x - box.xMin()][z - box.zMin()] = true;
						}
					}
				}
				if (!layerHasHole) {
					break;
				}
			}
			if (last != null) {
				if (hasMaterial) {
					cells.place(last[0], last[1], last[2]);
				}
				return false;
			}
			return empty(cells, box.xMin(), box.yMin(), box.zMin(), box.xMax(), cells.topY(), box.zMax());
		}
	},
	/** Breaks every block of the box, bottom layer first; skips soft and unbreakable cells. */
	REMOVE {
		@Override
		public boolean iterate(FillerCells cells, Bounds box, boolean hasMaterial) {
			return empty(cells, box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax());
		}
	};

	/** The box a pattern works on, corners included. */
	public record Bounds(int xMin, int yMin, int zMin, int xMax, int yMax, int zMax) {
	}

	/**
	 * One step of the pattern.
	 *
	 * @param hasMaterial whether the filler holds material to place; without it the pattern
	 *                    finds its cell, places nothing and is not done
	 * @return whether the pattern is done
	 */
	public abstract boolean iterate(FillerCells cells, Bounds box, boolean hasMaterial);

	/** The pattern number the original synchronised: 1 to 6; 0 is no pattern. */
	public int id() {
		return ordinal() + 1;
	}

	/**
	 * Finds the first soft cell scanning heights upward, then x, then z, and places there when
	 * there is material. Done when there is no soft cell.
	 */
	static boolean fill(FillerCells cells, int xMin, int yMin, int zMin, int xMax, int yMax, int zMax,
			boolean hasMaterial) {
		for (int y = yMin; y <= yMax; y++) {
			for (int x = xMin; x <= xMax; x++) {
				for (int z = zMin; z <= zMax; z++) {
					if (cells.soft(x, y, z)) {
						if (hasMaterial) {
							cells.place(x, y, z);
						}
						return false;
					}
				}
			}
		}
		return true;
	}

	/**
	 * Finds the lowest layer holding a block that is neither soft nor unbreakable and breaks the
	 * last such block of that layer in x-then-z order. Done when there is none.
	 */
	static boolean empty(FillerCells cells, int xMin, int yMin, int zMin, int xMax, int yMax, int zMax) {
		for (int y = yMin; y <= yMax; y++) {
			int[] last = null;
			for (int x = xMin; x <= xMax; x++) {
				for (int z = zMin; z <= zMax; z++) {
					if (!cells.soft(x, y, z) && !cells.unbreakable(x, y, z)) {
						last = new int[] {x, z};
					}
				}
			}
			if (last != null) {
				cells.breakBlock(last[0], y, last[1]);
				return false;
			}
		}
		return true;
	}
}
