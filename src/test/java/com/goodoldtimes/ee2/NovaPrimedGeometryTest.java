package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.ee2.NovaPrimedGeometry;

/** Numbers of RenderNovaPrimed.java:35-43, stepped in the original. */
class NovaPrimedGeometryTest {
	private static final float EPSILON = 1.0E-6F;

	@Test
	void theFlashGrowsAsTheFuseBurns() {
		assertEquals(0.792F, NovaPrimedGeometry.flash(0, 0), EPSILON);
		assertEquals(0.796F, NovaPrimedGeometry.flash(0, 0.5F), EPSILON);
		assertEquals(0.76F, NovaPrimedGeometry.flash(4, 0), EPSILON);
		assertEquals(0.072F, NovaPrimedGeometry.flash(90, 0), EPSILON);
	}

	/** Five ticks with it, five without. */
	@Test
	void itPausesEveryOtherFiveTicks() {
		assertEquals(0, NovaPrimedGeometry.flash(5, 0));
		assertEquals(0, NovaPrimedGeometry.flash(9, 0));
		assertEquals(0, NovaPrimedGeometry.flash(119, 0));
	}

	/** The original's transparency is below zero there. */
	@Test
	void aLongFuseShowsNoFlash() {
		assertEquals(0, NovaPrimedGeometry.flash(100, 0));
		assertEquals(0, NovaPrimedGeometry.flash(110, 0));
	}

	@Test
	void theOverlayOfTheGameStopsAtThreeQuarters() {
		assertEquals(0, NovaPrimedGeometry.overlay(0));
		assertEquals(0.5F, NovaPrimedGeometry.overlay(0.375F), EPSILON);
		assertEquals(1, NovaPrimedGeometry.overlay(NovaPrimedGeometry.flash(4, 0)));
	}
}
