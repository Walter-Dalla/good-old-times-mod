package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import org.junit.jupiter.api.Test;

/**
 * The bio generator's boxes against the 1.2.5 machine renderer, the expected numbers stepped in
 * jshell from its box statements turned by its angles for each orientation; the screen's sizes
 * stepped from the original's scaled store and tank.
 */
class BioGeneratorGeometryTest {
	private static final float EPSILON = 1e-5F;

	private static void assertBoxes(Facing facing, float[] lower, float[] upper, float[] resource, float[] product) {
		assertArrayEquals(lower, BioGeneratorGeometry.box(BioGeneratorGeometry.LOWER_PLATE, facing), EPSILON, "lower plate " + facing);
		assertArrayEquals(upper, BioGeneratorGeometry.box(BioGeneratorGeometry.UPPER_PLATE, facing), EPSILON, "upper plate " + facing);
		assertArrayEquals(resource, BioGeneratorGeometry.box(BioGeneratorGeometry.RESOURCE_TANK, facing), EPSILON, "resource tank " + facing);
		assertArrayEquals(product, BioGeneratorGeometry.box(BioGeneratorGeometry.PRODUCT_TANK, facing), EPSILON, "product tank " + facing);
	}

	@Test
	void facingWestLaysTheMachineOnItsSide() {
		assertBoxes(Facing.WEST,
				new float[] {12, 0, 0, 16, 16, 16},
				new float[] {0, 0, 0, 4, 16, 16},
				new float[] {0, 2, 2, 16, 14, 8},
				new float[] {0, 2, 8, 16, 14, 14});
	}

	@Test
	void facingNorthIsAQuarterClockwise() {
		assertBoxes(Facing.NORTH,
				new float[] {0, 0, 12, 16, 16, 16},
				new float[] {0, 0, 0, 16, 16, 4},
				new float[] {8, 2, 0, 14, 14, 16},
				new float[] {2, 2, 0, 8, 14, 16});
	}

	@Test
	void facingEastIsAHalfTurn() {
		assertBoxes(Facing.EAST,
				new float[] {0, 0, 0, 4, 16, 16},
				new float[] {12, 0, 0, 16, 16, 16},
				new float[] {0, 2, 8, 16, 14, 14},
				new float[] {0, 2, 2, 16, 14, 8});
	}

	@Test
	void facingSouthIsThreeQuartersClockwise() {
		assertBoxes(Facing.SOUTH,
				new float[] {0, 0, 0, 16, 16, 4},
				new float[] {0, 0, 12, 16, 16, 16},
				new float[] {2, 2, 0, 8, 14, 16},
				new float[] {8, 2, 0, 14, 14, 16});
	}

	@Test
	void turnPerFacing() {
		assertEquals(0.0F, Facing.WEST.turnDegrees(), EPSILON);
		assertEquals(90.0F, Facing.NORTH.turnDegrees(), EPSILON);
		assertEquals(180.0F, Facing.EAST.turnDegrees(), EPSILON);
		assertEquals(270.0F, Facing.SOUTH.turnDegrees(), EPSILON);
	}

	@Test
	void facingByDirectionNameFallsBackToWest() {
		assertEquals(Facing.WEST, BioGeneratorGeometry.facing("WEST"));
		assertEquals(Facing.NORTH, BioGeneratorGeometry.facing("NORTH"));
		assertEquals(Facing.EAST, BioGeneratorGeometry.facing("EAST"));
		assertEquals(Facing.SOUTH, BioGeneratorGeometry.facing("SOUTH"));
		assertEquals(Facing.WEST, BioGeneratorGeometry.facing("UP"));
		assertEquals(Facing.WEST, BioGeneratorGeometry.facing("DOWN"));
	}

	@Test
	void tankLevelIsKeptWithinTheFiveLooks() {
		assertEquals(0, BioGeneratorGeometry.tankLevel(-1));
		assertEquals(0, BioGeneratorGeometry.tankLevel(0));
		assertEquals(3, BioGeneratorGeometry.tankLevel(3));
		assertEquals(4, BioGeneratorGeometry.tankLevel(4));
		assertEquals(4, BioGeneratorGeometry.tankLevel(7));
	}

	@Test
	void resourceTankSheetPerLevel() {
		assertEquals("bio_generator_tank_empty", BioGeneratorGeometry.tankSheet(0));
		assertEquals("bio_generator_tank_low", BioGeneratorGeometry.tankSheet(1));
		assertEquals("bio_generator_tank_medium", BioGeneratorGeometry.tankSheet(2));
		assertEquals("bio_generator_tank_high", BioGeneratorGeometry.tankSheet(3));
		assertEquals("bio_generator_tank_maximum", BioGeneratorGeometry.tankSheet(4));
	}

	@Test
	void energyBarIsTheStoreScaledTo49() {
		assertEquals(0, BioGeneratorGeometry.energyBarWidth(0, 30000));
		assertEquals(0, BioGeneratorGeometry.energyBarWidth(612, 30000));
		assertEquals(1, BioGeneratorGeometry.energyBarWidth(613, 30000));
		assertEquals(24, BioGeneratorGeometry.energyBarWidth(15000, 30000));
		assertEquals(48, BioGeneratorGeometry.energyBarWidth(29999, 30000));
		assertEquals(49, BioGeneratorGeometry.energyBarWidth(30000, 30000));
		assertEquals(0, BioGeneratorGeometry.energyBarWidth(100, 0));
	}

	@Test
	void gaugeRowsAreTheTankScaledTo58() {
		assertEquals(0, BioGeneratorGeometry.gaugeRows(0));
		assertEquals(0, BioGeneratorGeometry.gaugeRows(172));
		assertEquals(1, BioGeneratorGeometry.gaugeRows(173));
		assertEquals(29, BioGeneratorGeometry.gaugeRows(5000));
		assertEquals(57, BioGeneratorGeometry.gaugeRows(9999));
		assertEquals(58, BioGeneratorGeometry.gaugeRows(10000));
	}
}
