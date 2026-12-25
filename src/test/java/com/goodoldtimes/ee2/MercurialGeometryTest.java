package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.ee2.MercurialGeometry;

/** Numbers of GuiMercurial.java:15-31. */
class MercurialGeometryTest {
	@Test
	void theScreenHasTheOriginalSize() {
		assertEquals(171, MercurialGeometry.SCREEN_WIDTH);
		assertEquals(134, MercurialGeometry.SCREEN_HEIGHT);
	}

	@Test
	void theLabelsAreWhereTheOriginalWritesThem() {
		assertArrayEquals(new int[] {52, 6}, new int[] {MercurialGeometry.TITLE_X, MercurialGeometry.TITLE_Y});
		assertArrayEquals(new int[] {5, 24, 34}, new int[] {MercurialGeometry.STAR_X, MercurialGeometry.NAME_Y, MercurialGeometry.VALUE_Y});
		assertEquals(124, MercurialGeometry.TARGET_X);
		assertArrayEquals(new int[] {5, 44}, new int[] {MercurialGeometry.INVENTORY_LABEL_X, MercurialGeometry.INVENTORY_LABEL_Y});
		assertEquals(0xFF000000 | 4210752, MercurialGeometry.LABEL_COLOUR);
	}
}
