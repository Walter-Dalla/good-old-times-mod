package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.client.forestry.ForestryEngineGeometry.Facing;
import com.goodoldtimes.forestry.energy.HeatStage;
import org.junit.jupiter.api.Test;

/**
 * The Forestry engine's moving parts against the 1.2.5 renderer, the expected numbers stepped
 * from its stroke, bellows and piston statements in jshell.
 */
class ForestryEngineGeometryTest {
	private static final float EPSILON = 1e-5F;

	@Test
	void strokeStepGoesOutAndBack() {
		assertEquals(0.0F, ForestryEngineGeometry.step(0.0F), EPSILON);
		assertEquals(2.995F, ForestryEngineGeometry.step(0.25F), EPSILON);
		assertEquals(5.99F, ForestryEngineGeometry.step(0.5F), EPSILON);
		assertEquals(2.995F, ForestryEngineGeometry.step(0.75F), EPSILON);
		assertEquals(0.0F, ForestryEngineGeometry.step(1.0F), EPSILON);
	}

	@Test
	void pastTheEndOfTheStrokeThePistonRests() {
		assertEquals(0.0F, ForestryEngineGeometry.step(1.03F), EPSILON);
	}

	@Test
	void oneBellowsSliceEveryTwoSixteenths() {
		assertEquals(2, ForestryEngineGeometry.slices(ForestryEngineGeometry.step(0.0F)));
		assertEquals(3, ForestryEngineGeometry.slices(ForestryEngineGeometry.step(0.25F)));
		assertEquals(4, ForestryEngineGeometry.slices(ForestryEngineGeometry.step(0.5F)));
		assertArrayEquals(new float[] {3, 9, 3, 13, 11, 13}, ForestryEngineGeometry.slice(2), EPSILON);
	}

	@Test
	void pistonBoxFollowsTheFacing() {
		float half = 0.5F;
		assertArrayEquals(new float[] {2, 11.99F, 2, 14, 15.99F, 14}, ForestryEngineGeometry.pistonBox(Facing.UP, half), EPSILON);
		assertArrayEquals(new float[] {2, 0.01F, 2, 14, 4.01F, 14}, ForestryEngineGeometry.pistonBox(Facing.DOWN, half), EPSILON);
		assertArrayEquals(new float[] {2, 2, 11.99F, 14, 14, 15.99F}, ForestryEngineGeometry.pistonBox(Facing.SOUTH, half), EPSILON);
		assertArrayEquals(new float[] {2, 2, 0.01F, 14, 14, 4.01F}, ForestryEngineGeometry.pistonBox(Facing.NORTH, half), EPSILON);
		assertArrayEquals(new float[] {11.99F, 2, 2, 15.99F, 14, 14}, ForestryEngineGeometry.pistonBox(Facing.EAST, half), EPSILON);
		assertArrayEquals(new float[] {0.01F, 2, 2, 4.01F, 14, 14}, ForestryEngineGeometry.pistonBox(Facing.WEST, half), EPSILON);
		assertArrayEquals(new float[] {3.005F, 2, 2, 7.005F, 14, 14}, ForestryEngineGeometry.pistonBox(Facing.WEST, 0.75F), EPSILON);
		assertArrayEquals(new float[] {2, 6, 2, 14, 10, 14}, ForestryEngineGeometry.pistonBox(Facing.UP, 0.0F), EPSILON);
	}

	@Test
	void theBoilerSitsOppositeTheFacing() {
		assertArrayEquals(new float[] {10, 0, 0, 16, 16, 16}, ForestryEngineGeometry.box(ForestryEngineGeometry.BOILER, Facing.WEST), EPSILON);
		assertArrayEquals(new float[] {0, 0, 0, 16, 16, 6}, ForestryEngineGeometry.box(ForestryEngineGeometry.BOILER, Facing.SOUTH), EPSILON);
		assertArrayEquals(new float[] {4, 0, 4, 12, 12, 12}, ForestryEngineGeometry.box(ForestryEngineGeometry.TRUNK, Facing.DOWN), EPSILON);
	}

	@Test
	void flameRowsFollowTheBurnTimeLeft() {
		assertEquals(12, ForestryEngineGeometry.flameRows(5000, 5000));
		assertEquals(6, ForestryEngineGeometry.flameRows(2500, 5000));
		assertEquals(0, ForestryEngineGeometry.flameRows(416, 5000));
		assertEquals(1, ForestryEngineGeometry.flameRows(417, 5000));
		assertEquals(0, ForestryEngineGeometry.flameRows(1, 6000));
		assertEquals(0, ForestryEngineGeometry.flameRows(0, 0));
	}

	@Test
	void gaugeRowsFollowTheTankUnits() {
		int capacity = 10000;
		assertEquals(58, ForestryEngineGeometry.gaugeRows(10000, capacity));
		assertEquals(29, ForestryEngineGeometry.gaugeRows(5000, capacity));
		assertEquals(5, ForestryEngineGeometry.gaugeRows(1000, capacity));
		assertEquals(0, ForestryEngineGeometry.gaugeRows(172, capacity));
		assertEquals(1, ForestryEngineGeometry.gaugeRows(173, capacity));
		assertEquals(0, ForestryEngineGeometry.gaugeRows(0, capacity));
	}

	@Test
	void trunkSheetByStage() {
		assertEquals("forestry_engine_trunk_low", ForestryEngineGeometry.trunkSheet(HeatStage.COOL));
		assertEquals("forestry_engine_trunk_medium", ForestryEngineGeometry.trunkSheet(HeatStage.WARMED_UP));
		assertEquals("forestry_engine_trunk_high", ForestryEngineGeometry.trunkSheet(HeatStage.OPERATING));
		assertEquals("forestry_engine_trunk_highest", ForestryEngineGeometry.trunkSheet(HeatStage.OVERHEATING));
		assertEquals("forestry_engine_trunk_low", ForestryEngineGeometry.trunkSheet(HeatStage.EXPLODING));
	}
}
