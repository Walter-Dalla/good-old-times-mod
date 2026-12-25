package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.ee2.PedestalGeometry;

/** Numbers of GuiPedestal.java:16-23 and TilePedestalRenderer.java:23-40, 65, 78-93. */
class PedestalGeometryTest {
	@Test
	void theLabelsAreWhereTheOriginalWritesThem() {
		assertEquals(60, PedestalGeometry.TITLE_X);
		assertEquals(6, PedestalGeometry.TITLE_Y);
		assertEquals(8, PedestalGeometry.INVENTORY_LABEL_X);
		assertEquals(41, PedestalGeometry.INVENTORY_LABEL_Y);
		assertEquals(0xFF000000 | 4210752, PedestalGeometry.LABEL_COLOUR);
	}

	/** The picture goes from a quarter of its side below 0.8 to three quarters above. */
	@Test
	void thePictureStandsOnThePlate() {
		float half = PedestalGeometry.ITEM_SCALE / 2.0F;
		assertEquals(0.8F - 0.25F / 3.0F, PedestalGeometry.itemHeight() - half, 1.0E-6F);
		assertEquals(0.8F + 0.75F / 3.0F, PedestalGeometry.itemHeight() + half, 1.0E-6F);
	}

	/** The player's look, south, west, north and east, gives the metadata 2, 1, 3 and 0, and these the turns 180, 90, 0 and 270. */
	@Test
	void thePictureTurnsToWhoPlacedIt() {
		float[] turnByLook = {180.0F, 90.0F, 0.0F, 270.0F};
		for (int look = 0; look < 4; look++) {
			float frontYaw = (look * 90.0F + 180.0F) % 360.0F;
			assertEquals(turnByLook[look], PedestalGeometry.itemTurn(frontYaw), "look " + look);
		}
	}
}
