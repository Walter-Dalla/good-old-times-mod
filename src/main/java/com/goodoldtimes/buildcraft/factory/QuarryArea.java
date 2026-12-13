package com.goodoldtimes.buildcraft.factory;

import com.goodoldtimes.buildcraft.builders.Box;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The box a quarry works in, both corners inclusive, free of any game class. The frame stands on
 * its outer edges: the bottom and top rings and the four corner pillars; the quarry digs the
 * columns inside the rings.
 */
public record QuarryArea(int xMin, int yMin, int zMin, int xMax, int yMax, int zMax) {
	/** Width and depth of the default box. */
	public static final int DEFAULT_SIZE_XZ = 11;
	/** Height of the default box (the minimum height of any box). */
	public static final int DEFAULT_SIZE_Y = 5;

	/** A block position, shared by the quarry and the mark rules of the builders package. */
	public record Cell(int x, int y, int z) {
	}

	/** A chunk position (block coordinates shifted right by 4). */
	public record Chunk(int x, int z) {
	}

	/** The horizontal direction from the player to the quarry when it was placed. */
	public enum Looking {
		POSITIVE_X,
		NEGATIVE_X,
		POSITIVE_Z,
		NEGATIVE_Z;

		/** The direction of a horizontal unit step (one of the two steps is 0). */
		public static Looking of(int stepX, int stepZ) {
			if (stepX > 0) {
				return POSITIVE_X;
			}
			if (stepX < 0) {
				return NEGATIVE_X;
			}
			return stepZ > 0 ? POSITIVE_Z : NEGATIVE_Z;
		}
	}

	/**
	 * The box a quarry at {@code (x, y, z)} takes when no area is marked: 11 x 5 x 11, starting at
	 * the quarry's height, on the far side of the quarry from the player and centred on it
	 * sideways.
	 */
	public static QuarryArea defaultBox(int x, int y, int z, Looking looking) {
		int half = DEFAULT_SIZE_XZ / 2;
		int xMin;
		int zMin;
		switch (looking) {
			case POSITIVE_X -> {
				xMin = x + 1;
				zMin = z - half;
			}
			case NEGATIVE_X -> {
				xMin = x - DEFAULT_SIZE_XZ;
				zMin = z - half;
			}
			case POSITIVE_Z -> {
				xMin = x - half;
				zMin = z + 1;
			}
			default -> {
				xMin = x - half;
				zMin = z - DEFAULT_SIZE_XZ;
			}
		}
		return new QuarryArea(xMin, y, zMin, xMin + DEFAULT_SIZE_XZ - 1, y + DEFAULT_SIZE_Y - 1,
				zMin + DEFAULT_SIZE_XZ - 1);
	}

	/**
	 * The box a quarry at {@code (x, y, z)} takes from the area of its marks (null when it has none):
	 * the default box when the marks are missing or less than 3 wide or deep; otherwise the marks' box,
	 * where it stands, raised to the minimum height when it is lower.
	 */
	public static QuarryArea fromMarks(Box marks, int x, int y, int z, Looking looking) {
		if (marks == null || marks.sizeX() < 3 || marks.sizeZ() < 3) {
			return defaultBox(x, y, z, looking);
		}
		int yMax = Math.max(marks.yMax(), marks.yMin() + DEFAULT_SIZE_Y - 1);
		return new QuarryArea(marks.xMin(), marks.yMin(), marks.zMin(), marks.xMax(), yMax, marks.zMax());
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

	/** Whether the frame stands on this cell: an edge of the bottom or top layer, or a corner pillar. */
	public boolean isFrame(int x, int y, int z) {
		if (!contains(x, y, z)) {
			return false;
		}
		boolean edgeX = x == xMin || x == xMax;
		boolean edgeZ = z == zMin || z == zMax;
		if (y == yMin || y == yMax) {
			return edgeX || edgeZ;
		}
		return edgeX && edgeZ;
	}

	/** The frame cells, bottom layer up, x then z inside a layer. */
	public List<Cell> frameCells() {
		List<Cell> cells = new ArrayList<>();
		for (int y = yMin; y <= yMax; y++) {
			for (int x = xMin; x <= xMax; x++) {
				for (int z = zMin; z <= zMax; z++) {
					if (isFrame(x, y, z)) {
						cells.add(new Cell(x, y, z));
					}
				}
			}
		}
		return cells;
	}

	/** Width (x) of the dug area, inside the frame. */
	public int digSizeX() {
		return sizeX() - 2;
	}

	/** Depth (z) of the dug area, inside the frame. */
	public int digSizeZ() {
		return sizeZ() - 2;
	}

	/**
	 * Every chunk the box touches, x then z, then the quarry's own chunk when the box does not
	 * touch it; each once.
	 */
	public List<Chunk> chunks(int quarryX, int quarryZ) {
		Set<Chunk> chunks = new LinkedHashSet<>();
		for (int cx = xMin >> 4; cx <= xMax >> 4; cx++) {
			for (int cz = zMin >> 4; cz <= zMax >> 4; cz++) {
				chunks.add(new Chunk(cx, cz));
			}
		}
		chunks.add(new Chunk(quarryX >> 4, quarryZ >> 4));
		return List.copyOf(chunks);
	}
}
