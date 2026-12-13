package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import org.junit.jupiter.api.Test;

/** The pipe renderers' sizes against the 1.2.5 pipe renderer's display lists. */
class PipeRenderGeometryTest {
	private static final float EPSILON = 1e-5F;

	@Test
	void aStackShowsOneToFourCopies() {
		assertEquals(1, PipeRenderGeometry.copies(1));
		assertEquals(2, PipeRenderGeometry.copies(2));
		assertEquals(2, PipeRenderGeometry.copies(5));
		assertEquals(3, PipeRenderGeometry.copies(6));
		assertEquals(3, PipeRenderGeometry.copies(20));
		assertEquals(4, PipeRenderGeometry.copies(21));
		assertEquals(4, PipeRenderGeometry.copies(64));
	}

	@Test
	void betweenTicksAnItemMovesByThePartialTickTimesItsSpeed() {
		TravelingItem<String> toCentre = new TravelingItem<>("stone", MjSide.WEST, null, 0.4, 0.01F);
		assertEquals(0.405, PipeRenderGeometry.between(toCentre, 0.5F).progress(), 1e-6);
		TravelingItem<String> out = new TravelingItem<>("stone", MjSide.WEST, MjSide.EAST, 0.6, 0.01F);
		assertEquals(0.61, PipeRenderGeometry.between(out, 1.0F).progress(), 1e-6);
	}

	@Test
	void betweenTicksAnItemStopsAtTheCentreAndAtTheExitFace() {
		TravelingItem<String> nearCentre = new TravelingItem<>("stone", MjSide.WEST, null, 0.495, 0.01F);
		assertEquals(0.5, PipeRenderGeometry.between(nearCentre, 1.0F).progress(), 1e-6);
		TravelingItem<String> atExit = new TravelingItem<>("stone", MjSide.WEST, MjSide.EAST, 1.0, 0.01F);
		assertEquals(1.0, PipeRenderGeometry.between(atExit, 1.0F).progress(), 1e-6);
		TravelingItem<String> upwards = new TravelingItem<>("stone", MjSide.DOWN, null, 0.245, 0.01F);
		assertEquals(TravelingItem.FLOOR, PipeRenderGeometry.between(upwards, 1.0F).progress(), 1e-6);
	}

	@Test
	void anItemOutsideAnyPipeStaysWhereItIs() {
		TravelingItem<String> loose = new TravelingItem<>("stone", 0.01F, 0.3);
		assertSame(loose, PipeRenderGeometry.between(loose, 1.0F));
	}

	@Test
	void aSectionFillsInFortyStepsOf250Units() {
		assertEquals(0, PipeRenderGeometry.liquidStage(0));
		assertEquals(0, PipeRenderGeometry.liquidStage(6));
		assertEquals(19, PipeRenderGeometry.liquidStage(125));
		assertEquals(39, PipeRenderGeometry.liquidStage(250));
		assertEquals(39, PipeRenderGeometry.liquidStage(400));
	}

	@Test
	void aHorizontalArmFillsFromTheBottomUp() {
		// 0.26 + 0.48 × 39/40 = 0.728
		assertBox(new float[] {0.0F, 0.26F, 0.26F, 0.26F, 0.728F, 0.74F}, PipeRenderGeometry.liquidArm(MjSide.WEST, 39));
		assertBox(new float[] {0.74F, 0.26F, 0.26F, 1.0F, 0.728F, 0.74F}, PipeRenderGeometry.liquidArm(MjSide.EAST, 39));
		assertBox(new float[] {0.26F, 0.26F, 0.0F, 0.74F, 0.728F, 0.26F}, PipeRenderGeometry.liquidArm(MjSide.NORTH, 39));
		assertBox(new float[] {0.26F, 0.26F, 0.74F, 0.74F, 0.26F, 1.0F}, PipeRenderGeometry.liquidArm(MjSide.SOUTH, 0));
	}

	@Test
	void aVerticalArmGrowsInWidth() {
		// half width 0.24 × 20/40 = 0.12
		assertBox(new float[] {0.38F, 0.74F, 0.38F, 0.62F, 1.0F, 0.62F}, PipeRenderGeometry.liquidArm(MjSide.UP, 20));
		assertBox(new float[] {0.38F, 0.0F, 0.38F, 0.62F, 0.26F, 0.62F}, PipeRenderGeometry.liquidArm(MjSide.DOWN, 20));
	}

	@Test
	void theCentreFillsUpOrGrowsInWidth() {
		assertBox(new float[] {0.26F, 0.26F, 0.26F, 0.74F, 0.5F, 0.74F}, PipeRenderGeometry.liquidCentreLevel(20));
		// half width 0.23 × 20/40 = 0.115
		assertBox(new float[] {0.385F, 0.26F, 0.385F, 0.615F, 0.74F, 0.615F}, PipeRenderGeometry.liquidCentreColumn(20));
	}

	@Test
	void aPowerBarRunsFromTheFacePastTheCentre() {
		assertBox(new float[] {0.4975F, 0.4975F, 0.4975F, 1.0F, 0.5025F, 0.5025F}, PipeRenderGeometry.powerBar(MjSide.EAST, 0));
		assertBox(new float[] {0.0F, 0.4975F, 0.4975F, 0.5025F, 0.5025F, 0.5025F}, PipeRenderGeometry.powerBar(MjSide.WEST, 0));
		assertBox(new float[] {0.4975F, 0.0F, 0.4975F, 0.5025F, 0.5025F, 0.5025F}, PipeRenderGeometry.powerBar(MjSide.DOWN, 0));
		assertBox(new float[] {0.4975F, 0.4975F, 0.4975F, 0.5025F, 0.5025F, 1.0F}, PipeRenderGeometry.powerBar(MjSide.SOUTH, 0));
	}

	@Test
	void theEightyPowerStagesGrowTowardsTheCore() {
		// 0.0025 + (0.5 - 0.005) / 2 / 80 × 79 = 0.24690625
		float half = 0.24690625F;
		assertBox(new float[] {0.5F - half, 0.5F - half, 0.0F, 0.5F + half, 0.5F + half, 0.5F + half},
				PipeRenderGeometry.powerBar(MjSide.NORTH, 79));
		// One more step would reach the core's side, 0.25 from the centre.
		assertEquals(0.25F, PipeRenderGeometry.POWER_MIN_SIZE / 2.0F + PipeRenderGeometry.POWER_UNIT * 80, EPSILON);
	}

	private static void assertBox(float[] expected, float[] actual) {
		assertArrayEquals(expected, actual, EPSILON);
	}
}
