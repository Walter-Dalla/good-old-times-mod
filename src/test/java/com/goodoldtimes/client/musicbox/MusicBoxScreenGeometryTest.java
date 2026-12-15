package com.goodoldtimes.client.musicbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The music box screen's layout, against the 1.2.5 screen. */
class MusicBoxScreenGeometryTest {
	private static final int WIDTH = 427;
	private static final int HEIGHT = 240;

	@Test
	void anOddWidthIsHalvedBeforeTheOffsetIsAdded() {
		assertEquals(163, MusicBoxScreenGeometry.previousX(WIDTH));
		assertEquals(238, MusicBoxScreenGeometry.nextX(WIDTH));
		assertEquals(110, MusicBoxScreenGeometry.buttonY(HEIGHT));
		assertEquals(213, MusicBoxScreenGeometry.nameX(WIDTH));
		assertEquals(100, MusicBoxScreenGeometry.nameY(HEIGHT));
	}

	@Test
	void theButtonsAre25By20AndTheNameIsLightGrey() {
		assertEquals(25, MusicBoxScreenGeometry.BUTTON_WIDTH);
		assertEquals(20, MusicBoxScreenGeometry.BUTTON_HEIGHT);
		assertEquals(0xFFE0E0E0, MusicBoxScreenGeometry.NAME_COLOUR);
	}

	@Test
	void theTwoButtonsAre50ApartAndDoNotOverlap() {
		int previous = MusicBoxScreenGeometry.previousX(WIDTH);
		int next = MusicBoxScreenGeometry.nextX(WIDTH);
		assertEquals(75, next - previous);
		assertEquals(50, next - (previous + MusicBoxScreenGeometry.BUTTON_WIDTH));
		assertTrue(previous + MusicBoxScreenGeometry.BUTTON_WIDTH <= next);
	}

	@Test
	void theNameSitsAboveTheButtons() {
		assertTrue(MusicBoxScreenGeometry.nameY(HEIGHT) < MusicBoxScreenGeometry.buttonY(HEIGHT));
	}
}
