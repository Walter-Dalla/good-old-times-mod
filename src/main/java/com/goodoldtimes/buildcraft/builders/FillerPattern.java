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
	},
	/**
	 * Fills the six faces of the box, each finished before the next: floor, the x-min wall, the
	 * z-min wall, the x-max wall, the z-max wall, the roof.
	 */
	WALLS {
		@Override
		public boolean iterate(FillerCells cells, Bounds box, boolean m) {
			int x0 = box.xMin();
			int y0 = box.yMin();
			int z0 = box.zMin();
			int x1 = box.xMax();
			int y1 = box.yMax();
			int z1 = box.zMax();
			return fill(cells, x0, y0, z0, x1, y0, z1, m)
					&& fill(cells, x0, y0, z0, x0, y1, z1, m)
					&& fill(cells, x0, y0, z0, x1, y1, z0, m)
					&& fill(cells, x1, y0, z0, x1, y1, z1, m)
					&& fill(cells, x0, y0, z1, x1, y1, z1, m)
					&& fill(cells, x0, y1, z0, x1, y1, z1, m);
		}
	},
	/**
	 * Fills layers that shrink by one on every side per layer, starting at the floor when the
	 * filler is at or below it, else at the top and going down.
	 */
	PYRAMID {
		@Override
		public boolean iterate(FillerCells cells, Bounds box, boolean hasMaterial) {
			int halfX = (box.xMax() - box.xMin() + 1) / 2;
			int halfZ = (box.zMax() - box.zMin() + 1) / 2;
			boolean up = cells.machineY() <= box.yMin();
			int height = up ? box.yMin() : box.yMax();
			for (int inset = 0; inset <= halfX && inset <= halfZ && height >= box.yMin() && height <= box.yMax(); inset++) {
				if (!fill(cells, box.xMin() + inset, height, box.zMin() + inset, box.xMax() - inset, height,
						box.zMax() - inset, hasMaterial)) {
					return false;
				}
				height += up ? 1 : -1;
			}
			return true;
		}
	},
	/**
	 * Stairs, one layer per height, starting at the floor when the filler is at or below it, else
	 * at the top. A filler touching a side face of the box (one block out, checked x-min, x-max,
	 * z-min, z-max in that order) gets stairs along that axis; any other filler gets stairs along
	 * the diagonal of the box.
	 */
	STAIRS {
		@Override
		public boolean iterate(FillerCells cells, Bounds box, boolean hasMaterial) {
			int sizeX = box.xMax() - box.xMin() + 1;
			int sizeZ = box.zMax() - box.zMin() + 1;
			boolean up = cells.machineY() <= box.yMin();
			int height = up ? box.yMin() : box.yMax();
			int heightStep = up ? 1 : -1;
			int fx = cells.machineX();
			int fz = cells.machineZ();
			int side = fx == box.xMin() - 1 ? 0 : fx == box.xMax() + 1 ? 1 : fz == box.zMin() - 1 ? 2
					: fz == box.zMax() + 1 ? 3 : -1;
			if (side >= 0) {
				return alongAFace(cells, box, hasMaterial, side, up, height, sizeX, sizeZ);
			}
			// The corner the diagonal hangs from; a coordinate of the filler strictly inside the
			// box span leaves it at 0, as the original did, so those stairs land around 0.
			int cornerX = fx <= box.xMin() ? box.xMin() : fx >= box.xMax() ? box.xMax() : 0;
			int cornerZ = fz <= box.zMin() ? box.zMin() : fz >= box.zMax() ? box.zMax() : 0;
			int spanX = up ? sizeX - 1 : 0;
			int spanZ = up ? sizeZ - 1 : 0;
			int spanStep = up ? -1 : 1;
			while (spanX >= 0 && spanX < sizeX && spanZ >= 0 && spanZ < sizeZ && height >= box.yMin()
					&& height <= box.yMax()) {
				int x1;
				int x2;
				int z1;
				int z2;
				if (up) {
					x1 = fx >= box.xMax() ? cornerX - sizeX + 1 : cornerX + sizeX - 1 - spanX;
					x2 = x1 + spanX;
					z1 = fz >= box.zMax() ? cornerZ - sizeZ + 1 : cornerZ + sizeZ - 1 - spanZ;
					z2 = z1 + spanZ;
				} else {
					x1 = fx <= box.xMin() ? cornerX : cornerX - spanX;
					x2 = x1 + spanX;
					z1 = fz <= box.zMin() ? cornerZ : cornerZ - spanZ;
					z2 = z1 + spanZ;
				}
				if (!fill(cells, x1, height, z1, x2, height, z2, hasMaterial)) {
					return false;
				}
				spanX += spanStep;
				spanZ += spanStep;
				height += heightStep;
			}
			return true;
		}

		/**
		 * The layers of stairs along one axis. Going up, the first layer is the whole box and the
		 * side facing the filler moves in by one per layer; going down, the first layer is the
		 * one-wide strip on the filler's side and the opposite edge moves out by one per layer.
		 *
		 * @param side 0 x-min, 1 x-max, 2 z-min, 3 z-max
		 */
		private boolean alongAFace(FillerCells cells, Bounds box, boolean hasMaterial, int side, boolean up,
				int height, int sizeX, int sizeZ) {
			int x1 = box.xMin();
			int x2 = box.xMax();
			int z1 = box.zMin();
			int z2 = box.zMax();
			if (!up) {
				switch (side) {
					case 0 -> x2 = x1;
					case 1 -> x1 = x2;
					case 2 -> z2 = z1;
					default -> z1 = z2;
				}
			}
			while (x2 >= x1 && z2 >= z1 && x2 - x1 < sizeX && z2 - z1 < sizeZ && height >= box.yMin()
					&& height <= box.yMax()) {
				if (!fill(cells, x1, height, z1, x2, height, z2, hasMaterial)) {
					return false;
				}
				int move = up ? 1 : -1;
				switch (side) {
					case 0 -> {
						if (up) {
							x1++;
						} else {
							x2++;
						}
					}
					case 1 -> {
						if (up) {
							x2--;
						} else {
							x1--;
						}
					}
					case 2 -> {
						if (up) {
							z1++;
						} else {
							z2++;
						}
					}
					default -> {
						if (up) {
							z2--;
						} else {
							z1--;
						}
					}
				}
				height += move;
			}
			return true;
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
