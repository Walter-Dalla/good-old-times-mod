package com.goodoldtimes.ironchests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ChestLayoutTest {
	@Test
	void ironExamples() {
		assertEquals(12, ChestLayout.playerInventoryLeft(ChestVariant.IRON));
		assertEquals(120, ChestLayout.playerInventoryRowY(ChestVariant.IRON, 0));
		assertEquals(178, ChestLayout.hotbarY(ChestVariant.IRON));
	}

	@Test
	void diamondExamples() {
		assertEquals(39, ChestLayout.playerInventoryLeft(ChestVariant.DIAMOND));
		assertEquals(210, ChestLayout.chestSlotX(ChestVariant.DIAMOND, 107));
		assertEquals(152, ChestLayout.chestSlotY(ChestVariant.DIAMOND, 107));
	}

	@ParameterizedTest
	@EnumSource(ChestVariant.class)
	void chestSlotsFollowTheGrid(ChestVariant variant) {
		for (int i = 0; i < variant.slots(); i++) {
			assertEquals(12 + (i % variant.columns()) * 18, ChestLayout.chestSlotX(variant, i));
			assertEquals(8 + (i / variant.columns()) * 18, ChestLayout.chestSlotY(variant, i));
		}
	}

	@ParameterizedTest
	@EnumSource(ChestVariant.class)
	void playerInventoryFollowsTheScreenSize(ChestVariant variant) {
		assertEquals((variant.screenWidth() - 162) / 2 + 1, ChestLayout.playerInventoryLeft(variant));
		for (int row = 0; row < 3; row++) {
			assertEquals(variant.screenHeight() - (4 - row) * 18 - 10, ChestLayout.playerInventoryRowY(variant, row));
		}
		assertEquals(variant.screenHeight() - 24, ChestLayout.hotbarY(variant));
		assertEquals(18, ChestLayout.playerInventoryRowY(variant, 1) - ChestLayout.playerInventoryRowY(variant, 0));
	}
}
