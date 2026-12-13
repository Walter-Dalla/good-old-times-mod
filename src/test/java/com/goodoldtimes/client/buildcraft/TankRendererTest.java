package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The tank's liquid height against the 1.2.5 tank renderer's display lists (stage = amount over
 * capacity times 99, height = stage / 100), stepped in jshell; its stage 0 is a flat box, drawn
 * here as a thin film.
 */
class TankRendererTest {
	private static final float EPSILON = 1e-6F;

	@Test
	void noLiquidHasNoHeight() {
		assertEquals(0.0F, TankRenderer.height(0), EPSILON);
	}

	@Test
	void theLowestStageIsAFilm() {
		assertEquals(TankRenderer.FILM, TankRenderer.height(1), EPSILON);
		assertEquals(TankRenderer.FILM, TankRenderer.height(161), EPSILON);
	}

	@Test
	void theHeightRisesInHundredthsOfTheBlock() {
		assertEquals(0.01F, TankRenderer.height(162), EPSILON);
		assertEquals(0.49F, TankRenderer.height(8000), EPSILON);
		assertEquals(0.99F, TankRenderer.height(16000), EPSILON);
	}

	@Test
	void moreThanTheCapacityIsDrawnFull() {
		assertEquals(0.99F, TankRenderer.height(20000), EPSILON);
	}
}
