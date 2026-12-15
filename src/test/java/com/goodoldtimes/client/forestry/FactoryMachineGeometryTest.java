package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import com.goodoldtimes.client.forestry.FactoryMachineGeometry.Tanks;
import org.junit.jupiter.api.Test;

/**
 * The boxes of the processing machines against the 1.2.5 machine renderer, the expected numbers
 * stepped in jshell from its box statements turned by its angles for each orientation, and the
 * sheet each box takes.
 */
class FactoryMachineGeometryTest {
	private static final float EPSILON = 1e-5F;

	private static void assertBoxes(Facing facing, float[] lower, float[] upper, float[] resource, float[] product) {
		assertArrayEquals(lower, FactoryMachineGeometry.box(FactoryMachineGeometry.LOWER_PLATE, facing), EPSILON, "lower plate " + facing);
		assertArrayEquals(upper, FactoryMachineGeometry.box(FactoryMachineGeometry.UPPER_PLATE, facing), EPSILON, "upper plate " + facing);
		assertArrayEquals(resource, FactoryMachineGeometry.box(FactoryMachineGeometry.RESOURCE_TANK, facing), EPSILON, "resource tank " + facing);
		assertArrayEquals(product, FactoryMachineGeometry.box(FactoryMachineGeometry.PRODUCT_TANK, facing), EPSILON, "product tank " + facing);
	}

	@Test
	void boxesFacingWest() {
		assertBoxes(Facing.WEST,
				new float[] {12, 0, 0, 16, 16, 16},
				new float[] {0, 0, 0, 4, 16, 16},
				new float[] {0, 2, 2, 16, 14, 8},
				new float[] {0, 2, 8, 16, 14, 14});
	}

	@Test
	void boxesFacingNorth() {
		assertBoxes(Facing.NORTH,
				new float[] {0, 0, 12, 16, 16, 16},
				new float[] {0, 0, 0, 16, 16, 4},
				new float[] {8, 2, 0, 14, 14, 16},
				new float[] {2, 2, 0, 8, 14, 16});
	}

	@Test
	void boxesFacingEast() {
		assertBoxes(Facing.EAST,
				new float[] {0, 0, 0, 4, 16, 16},
				new float[] {12, 0, 0, 16, 16, 16},
				new float[] {0, 2, 8, 16, 14, 14},
				new float[] {0, 2, 2, 16, 14, 8});
	}

	@Test
	void boxesFacingSouth() {
		assertBoxes(Facing.SOUTH,
				new float[] {0, 0, 0, 16, 16, 4},
				new float[] {0, 0, 12, 16, 16, 16},
				new float[] {2, 2, 0, 8, 14, 16},
				new float[] {8, 2, 0, 14, 14, 16});
	}

	@Test
	void facingByDirectionName() {
		assertEquals(Facing.NORTH, FactoryMachineGeometry.facing("NORTH"));
		assertEquals(Facing.EAST, FactoryMachineGeometry.facing("EAST"));
		assertEquals(Facing.SOUTH, FactoryMachineGeometry.facing("SOUTH"));
		assertEquals(Facing.WEST, FactoryMachineGeometry.facing("WEST"));
		assertEquals(Facing.WEST, FactoryMachineGeometry.facing("UP"));
	}

	@Test
	void fiveLevelSuffixes() {
		assertEquals(5, FactoryMachineGeometry.TANK_LEVELS);
		assertEquals("empty", FactoryMachineGeometry.levelSuffix(0));
		assertEquals("low", FactoryMachineGeometry.levelSuffix(1));
		assertEquals("medium", FactoryMachineGeometry.levelSuffix(2));
		assertEquals("high", FactoryMachineGeometry.levelSuffix(3));
		assertEquals("maximum", FactoryMachineGeometry.levelSuffix(4));
		assertEquals("empty", FactoryMachineGeometry.levelSuffix(-1));
		assertEquals("maximum", FactoryMachineGeometry.levelSuffix(5));
	}

	@Test
	void machineWithBothTanksShowsBothLevels() {
		assertEquals("fermenter_base", FactoryMachineGeometry.baseSheet("fermenter"));
		assertEquals("fermenter_tank_resource_low", FactoryMachineGeometry.resourceSheet("fermenter", Tanks.BOTH, 1));
		assertEquals("fermenter_tank_product_high", FactoryMachineGeometry.productSheet("fermenter", Tanks.BOTH, 3));
	}

	@Test
	void machineWithOneTankShowsTheOtherEmpty() {
		assertEquals("bottler_tank_resource_maximum", FactoryMachineGeometry.resourceSheet("bottler", Tanks.RESOURCE, 4));
		assertEquals("bottler_tank_product_empty", FactoryMachineGeometry.productSheet("bottler", Tanks.RESOURCE, 4));
		assertEquals("squeezer_tank_resource_empty", FactoryMachineGeometry.resourceSheet("squeezer", Tanks.PRODUCT, 4));
		assertEquals("squeezer_tank_product_medium", FactoryMachineGeometry.productSheet("squeezer", Tanks.PRODUCT, 2));
	}

	@Test
	void machineWithoutTanksShowsBothEmpty() {
		assertEquals("forestry_centrifuge_base", FactoryMachineGeometry.baseSheet("forestry_centrifuge"));
		assertEquals("forestry_centrifuge_tank_resource_empty", FactoryMachineGeometry.resourceSheet("forestry_centrifuge", Tanks.NONE, 4));
		assertEquals("forestry_centrifuge_tank_product_empty", FactoryMachineGeometry.productSheet("forestry_centrifuge", Tanks.NONE, 4));
	}
}
