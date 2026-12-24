package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The refinery's magnets against the 3.1.5 refinery renderer. */
class RefineryRendererTest {
	@Test
	void theMagnetFollowsTheAnimationSpeed() {
		assertEquals(0, RefineryRenderer.magnetRow(0.9F));
		assertEquals(0, RefineryRenderer.magnetRow(1.0F));
		assertEquals(1, RefineryRenderer.magnetRow(1.1F));
		assertEquals(1, RefineryRenderer.magnetRow(2.5F));
		assertEquals(2, RefineryRenderer.magnetRow(2.6F));
		assertEquals(2, RefineryRenderer.magnetRow(4.5F));
		assertEquals(3, RefineryRenderer.magnetRow(4.6F));
	}

	@Test
	void theMagnetsRiseAndCross() {
		assertArrayEquals(new float[] {0.0F, 0.0F}, RefineryRenderer.magnetLifts(0));
		assertArrayEquals(new float[] {0.75F, 0.0F}, RefineryRenderer.magnetLifts(100));
		assertArrayEquals(new float[] {0.375F, 0.375F}, RefineryRenderer.magnetLifts(150));
		assertArrayEquals(new float[] {0.0F, 0.75F}, RefineryRenderer.magnetLifts(200));
		assertArrayEquals(new float[] {0.75F, 0.0F}, RefineryRenderer.magnetLifts(300));
	}
}
