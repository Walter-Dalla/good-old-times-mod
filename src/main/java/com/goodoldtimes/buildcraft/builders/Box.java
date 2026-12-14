package com.goodoldtimes.buildcraft.builders;

/** A box of blocks, both corners inclusive, free of any game class. */
public record Box(int xMin, int yMin, int zMin, int xMax, int yMax, int zMax) {
	/** The box of a single block. */
	public static Box of(int x, int y, int z) {
		return new Box(x, y, z, x, y, z);
	}

	public int sizeX() {
		return xMax - xMin + 1;
	}

	public int sizeY() {
		return yMax - yMin + 1;
	}

	public int sizeZ() {
		return zMax - zMin + 1;
	}

	/** Whether the cell is inside the box. */
	public boolean contains(int x, int y, int z) {
		return x >= xMin && x <= xMax && y >= yMin && y <= yMax && z >= zMin && z <= zMax;
	}
}
