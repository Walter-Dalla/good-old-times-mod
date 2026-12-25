package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.client.ee2.CondenserGeometry;
import com.goodoldtimes.client.ee2.MatterFurnaceGeometry;
import com.goodoldtimes.ee2.machine.FurnaceLevel;

import org.junit.jupiter.api.Test;

/** Expected values: GuiDMFurnace.java:11-35, GuiRMFurnace.java:11-35 and GuiCondenser.java:10-29. */
class MachineScreenGeometryTest {
	private static final MatterFurnaceGeometry DARK = MatterFurnaceGeometry.of(FurnaceLevel.DARK_MATTER);
	private static final MatterFurnaceGeometry RED = MatterFurnaceGeometry.of(FurnaceLevel.RED_MATTER);

	@Test
	void theFurnacesDifferInTheirColumns() {
		assertEquals(new MatterFurnaceGeometry(178, 57, 49, 73, 179, 1), DARK);
		assertEquals(new MatterFurnaceGeometry(209, 76, 65, 88, 210, 0), RED);
		assertEquals(71, MatterFurnaceGeometry.INVENTORY_LABEL_Y);
	}

	@Test
	void theFlameSinksToTwoRowsAndItsFootStays() {
		assertEquals(36, MatterFurnaceGeometry.flameY(12));
		assertEquals(0, MatterFurnaceGeometry.flamePictureY(12));
		assertEquals(14, MatterFurnaceGeometry.flameHeight(12));
		for (int flame = 0; flame <= 12; flame++) {
			assertEquals(50, MatterFurnaceGeometry.flameY(flame) + MatterFurnaceGeometry.flameHeight(flame));
			assertEquals(MatterFurnaceGeometry.ARROW_PICTURE_Y, MatterFurnaceGeometry.flamePictureY(flame) + MatterFurnaceGeometry.flameHeight(flame));
		}
	}

	@Test
	void theArrowOfTheDarkMatterFurnaceIsOnePixelLonger() {
		assertEquals(1, DARK.arrowWidth(0));
		assertEquals(20, DARK.arrowWidth(19));
		assertEquals(0, RED.arrowWidth(0));
		assertEquals(24, RED.arrowWidth(24));
	}

	@Test
	void everythingLiesInThePicture() {
		for (MatterFurnaceGeometry furnace : new MatterFurnaceGeometry[] {DARK, RED}) {
			assertTrue(furnace.pictureX() > furnace.screenWidth());
			assertTrue(furnace.pictureX() + furnace.arrowWidth(24) <= MatterFurnaceGeometry.PICTURE_SIZE);
			assertTrue(furnace.arrowX() + furnace.arrowWidth(24) <= furnace.screenWidth());
		}
		assertTrue(CondenserGeometry.BAR_PICTURE_Y > CondenserGeometry.SCREEN_HEIGHT);
		assertTrue(CondenserGeometry.BAR_PICTURE_Y + CondenserGeometry.BAR_HEIGHT <= CondenserGeometry.PICTURE_SIZE);
	}

	@Test
	void theCondenserWritesAndDrawsWhereTheOriginalDoes() {
		assertEquals(255, CondenserGeometry.SCREEN_WIDTH);
		assertEquals(233, CondenserGeometry.SCREEN_HEIGHT);
		assertEquals(140, CondenserGeometry.EMC_X);
		assertEquals(10, CondenserGeometry.EMC_Y);
		assertEquals(33, CondenserGeometry.BAR_X);
		assertEquals(9, CondenserGeometry.BAR_Y);
		assertEquals(234, CondenserGeometry.BAR_PICTURE_Y);
	}
}
