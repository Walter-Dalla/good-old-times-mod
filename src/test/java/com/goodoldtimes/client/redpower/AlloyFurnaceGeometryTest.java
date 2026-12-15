package com.goodoldtimes.client.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The alloy furnace screen's flame and arrow, against the 1.2.5 screen. */
class AlloyFurnaceGeometryTest {
	@Test
	void theFlameGoesOutFromTheTop() {
		assertEquals(new AlloyFurnaceGeometry.Piece(17, 25, 176, 0, 14, 14), AlloyFurnaceGeometry.flame(12));
		assertEquals(new AlloyFurnaceGeometry.Piece(17, 36, 176, 11, 14, 3), AlloyFurnaceGeometry.flame(1));
		assertEquals(new AlloyFurnaceGeometry.Piece(17, 37, 176, 12, 14, 2), AlloyFurnaceGeometry.flame(0));
	}

	@Test
	void theArrowGrowsFromOneColumn() {
		assertEquals(new AlloyFurnaceGeometry.Piece(107, 34, 176, 14, 1, 16), AlloyFurnaceGeometry.arrow(0));
		assertEquals(new AlloyFurnaceGeometry.Piece(107, 34, 176, 14, 25, 16), AlloyFurnaceGeometry.arrow(24));
	}

	@Test
	void aGaugeRoundsDownAndIsEmptyWithoutATotal() {
		assertEquals(0, AlloyFurnaceGeometry.scaled(0, 0, 12));
		assertEquals(12, AlloyFurnaceGeometry.scaled(1600, 1600, 12));
		assertEquals(11, AlloyFurnaceGeometry.scaled(1599, 1600, 12));
		assertEquals(0, AlloyFurnaceGeometry.scaled(133, 1600, 12));
		assertEquals(1, AlloyFurnaceGeometry.scaled(134, 1600, 12));
		assertEquals(23, AlloyFurnaceGeometry.scaled(199, 200, 24));
	}
}
