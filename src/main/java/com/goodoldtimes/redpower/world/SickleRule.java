package com.goodoldtimes.redpower.world;

import java.util.ArrayList;
import java.util.List;

/**
 * What a sickle cuts, with no game class: every plant in the square of {@link #RADIUS} around the
 * broken block, at its height only.
 */
public final class SickleRule {
	/** How far the cut reaches from the broken block on x and on z. */
	public static final int RADIUS = 2;

	/** A block position. */
	public record Cell(int x, int y, int z) {
	}

	/** The world as the sickle sees it. */
	public interface World {
		boolean isPlant(int x, int y, int z);

		/** Takes the plant away; false when it stayed. */
		boolean remove(int x, int y, int z);

		/** Drops what the plant just removed from this place gives to the player who breaks it. */
		void drop(int x, int y, int z);
	}

	private SickleRule() {
	}

	/** The 25 cells in the order they are cut: x by x and, inside each, z by z, both rising. */
	public static List<Cell> cells(int x, int y, int z) {
		List<Cell> cells = new ArrayList<>();
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				cells.add(new Cell(x + dx, y, z + dz));
			}
		}
		return cells;
	}

	/**
	 * Cuts the plants around the broken block. Returns whether any was cut: the sickle then loses one
	 * use, however many they were.
	 */
	public static boolean harvest(World world, int x, int y, int z) {
		boolean cut = false;
		for (Cell cell : cells(x, y, z)) {
			if (world.isPlant(cell.x(), cell.y(), cell.z()) && world.remove(cell.x(), cell.y(), cell.z())) {
				world.drop(cell.x(), cell.y(), cell.z());
				cut = true;
			}
		}
		return cut;
	}
}
