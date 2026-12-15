package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;

/**
 * Shapes and sheets of the Forestry processing machines as the 1.2.5 machine renderer draws them.
 * <p>
 * Every machine has the form of the bio generator ({@link BioGeneratorGeometry}): two plates and
 * two tank boxes between them, written upright in sixteenths of a block, {x0, y0, z0, x1, y1, z1},
 * laid on their side and turned to the facing. All four boxes are drawn in every machine; what
 * {@link Tanks} changes is the sheet: a tank box the machine does not use always looks empty.
 */
final class FactoryMachineGeometry {
	static final float[] LOWER_PLATE = BioGeneratorGeometry.LOWER_PLATE;
	static final float[] UPPER_PLATE = BioGeneratorGeometry.UPPER_PLATE;
	static final float[] RESOURCE_TANK = BioGeneratorGeometry.RESOURCE_TANK;
	static final float[] PRODUCT_TANK = BioGeneratorGeometry.PRODUCT_TANK;

	/** Number of looks of a tank, empty to maximum. */
	static final int TANK_LEVELS = BioGeneratorGeometry.TANK_LEVELS;

	private static final String[] LEVEL_SUFFIXES = {"empty", "low", "medium", "high", "maximum"};

	/** The tanks of a machine whose boxes show their level. */
	enum Tanks {
		NONE(false, false), RESOURCE(true, false), PRODUCT(false, true), BOTH(true, true);

		final boolean resource;
		final boolean product;

		Tanks(boolean resource, boolean product) {
			this.resource = resource;
			this.product = product;
		}
	}

	private FactoryMachineGeometry() {
	}

	/** The facing named {@code direction} (the name of the game's direction), west for any that is not horizontal. */
	static Facing facing(String direction) {
		return BioGeneratorGeometry.facing(direction);
	}

	/** The upright {@code box} as it stands for {@code facing}. */
	static float[] box(float[] box, Facing facing) {
		return BioGeneratorGeometry.box(box, facing);
	}

	/** The sheet of both plates of {@code machine} (its registry path). */
	static String baseSheet(String machine) {
		return machine + "_base";
	}

	/** The sheet of the resource tank box of {@code machine} at {@code level}. */
	static String resourceSheet(String machine, Tanks tanks, int level) {
		return machine + "_tank_resource_" + levelSuffix(tanks.resource ? level : 0);
	}

	/** The sheet of the product tank box of {@code machine} at {@code level}. */
	static String productSheet(String machine, Tanks tanks, int level) {
		return machine + "_tank_product_" + levelSuffix(tanks.product ? level : 0);
	}

	/** The end of a tank sheet's name at {@code level}, kept within 0 (empty) to 4 (maximum). */
	static String levelSuffix(int level) {
		return LEVEL_SUFFIXES[BioGeneratorGeometry.tankLevel(level)];
	}
}
