package com.goodoldtimes.ironchests;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

class ChestVariantTest {
	@ParameterizedTest
	@CsvSource({
			"IRON, iron_chest, 54, 9, 6, 184, 202, false",
			"GOLD, gold_chest, 81, 9, 9, 184, 256, false",
			"DIAMOND, diamond_chest, 108, 12, 9, 238, 256, false",
			"SILVER, silver_chest, 72, 9, 8, 184, 238, false",
			"CRYSTAL, crystal_chest, 108, 12, 9, 238, 256, true"
	})
	void tableRow(ChestVariant variant, String id, int slots, int columns, int rows, int width, int height, boolean transparent) {
		assertEquals(id, variant.id());
		assertEquals(slots, variant.slots());
		assertEquals(columns, variant.columns());
		assertEquals(rows, variant.rows());
		assertEquals(width, variant.screenWidth());
		assertEquals(height, variant.screenHeight());
		assertEquals(transparent, variant.transparent());
	}

	@ParameterizedTest
	@EnumSource(ChestVariant.class)
	void slotsAreColumnsTimesRows(ChestVariant variant) {
		assertEquals(variant.columns() * variant.rows(), variant.slots());
	}

	@Test
	void exactlyTheFiveTiersWithoutCopper() {
		assertArrayEquals(
				new ChestVariant[] {ChestVariant.IRON, ChestVariant.GOLD, ChestVariant.DIAMOND, ChestVariant.SILVER, ChestVariant.CRYSTAL},
				ChestVariant.values());
	}
}
