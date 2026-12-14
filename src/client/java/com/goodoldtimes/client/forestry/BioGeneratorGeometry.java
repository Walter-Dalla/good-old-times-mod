package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.energy.BioGeneratorRule;

/**
 * Shapes of the bio generator as the 1.2.5 machine renderer lays them out, in sixteenths of a
 * block, and the sizes its screen draws.
 * <p>
 * Standing upright, the machine is two plates (16 x 4 x 16) at the bottom and the top, with two
 * tanks (12 x 16 x 6) between them side by side: the resource tank on the north half and the
 * product tank on the south one. In the world it never stands upright: the original lays it on its
 * side (a quarter turn about the Z axis, the plates becoming the east and the west walls), which is
 * how it faces west, and turns that form about the vertical axis for the other facings. Each box is
 * written upright, {x0, y0, z0, x1, y1, z1}; {@link #box} turns it to a facing.
 */
final class BioGeneratorGeometry {
	/** Size of a block, in sixteenths. */
	static final float BLOCK = 16.0F;
	/** A quarter turn, in degrees. */
	static final float QUARTER = 90.0F;

	/** The plate at the bottom of the upright form (east wall when facing west). */
	static final float[] LOWER_PLATE = {0, 0, 0, 16, 4, 16};
	/** The plate at the top of the upright form (west wall when facing west). */
	static final float[] UPPER_PLATE = {0, 12, 0, 16, 16, 16};
	static final float[] RESOURCE_TANK = {2, 0, 2, 14, 16, 8};
	static final float[] PRODUCT_TANK = {2, 0, 8, 14, 16, 14};

	/** Width of the screen's energy bar when the store is full, in pixels. */
	static final int ENERGY_BAR_WIDTH = 49;

	/** The four facings of the generator and the turn from the west form, in quarters clockwise seen from above. */
	enum Facing {
		WEST(0), NORTH(1), EAST(2), SOUTH(3);

		final int quarterTurns;

		Facing(int quarterTurns) {
			this.quarterTurns = quarterTurns;
		}

		/** Clockwise turn from the west form seen from above, in degrees: 0, 90, 180 or 270. */
		float turnDegrees() {
			return quarterTurns * QUARTER;
		}
	}

	private BioGeneratorGeometry() {
	}

	/**
	 * The upright {@code box} as it stands for {@code facing}: laid on its side (its height going
	 * from east to west along x, its x range going up), then turned clockwise about the block's
	 * vertical centre line once per quarter of the facing.
	 */
	static float[] box(float[] box, Facing facing) {
		// On its side: x' = 16 - y, y' = x, z' = z.
		float[] out = {BLOCK - box[4], box[0], box[2], BLOCK - box[1], box[3], box[5]};
		for (int i = 0; i < facing.quarterTurns; i++) {
			// A quarter clockwise seen from above: x' = 16 - z, z' = x.
			out = new float[] {BLOCK - out[5], out[1], out[0], BLOCK - out[2], out[4], out[3]};
		}
		return out;
	}

	/** Number of looks of the resource tank, empty to maximum. */
	static final int TANK_LEVELS = 5;

	/**
	 * The facing named {@code direction} (the name of the game's direction); any name other than
	 * north, east or south, a vertical one included, gives west, the block's default.
	 */
	static Facing facing(String direction) {
		return switch (direction) {
			case "NORTH" -> Facing.NORTH;
			case "EAST" -> Facing.EAST;
			case "SOUTH" -> Facing.SOUTH;
			default -> Facing.WEST;
		};
	}

	/** {@code level} kept within the tank's looks, 0 to 4. */
	static int tankLevel(int level) {
		return Math.clamp(level, 0, TANK_LEVELS - 1);
	}

	/** The sheet of the resource tank at {@code level} (0 to 4, from the block entity's tank level). */
	static String tankSheet(int level) {
		return switch (level) {
			case 1 -> "bio_generator_tank_low";
			case 2 -> "bio_generator_tank_medium";
			case 3 -> "bio_generator_tank_high";
			case 4 -> "bio_generator_tank_maximum";
			default -> "bio_generator_tank_empty";
		};
	}

	/** Pixels of the energy bar: the store scaled to 49, rounded down. */
	static int energyBarWidth(int stored, int capacity) {
		return ForestryEngineGeometry.scaled(stored, capacity, ENERGY_BAR_WIDTH);
	}

	/** Rows of the tank gauge filled by {@code units}, 0 to 58, the tank holding {@link BioGeneratorRule#TANK_CAPACITY}. */
	static int gaugeRows(int units) {
		return ForestryEngineGeometry.gaugeRows(units, BioGeneratorRule.TANK_CAPACITY);
	}
}
