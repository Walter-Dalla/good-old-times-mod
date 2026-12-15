package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Gauge;
import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Part;
import org.junit.jupiter.api.Test;

/**
 * What the screens of the processing machines draw, against the 1.2.5 ones: the expected numbers
 * stepped in jshell from their draw statements. {@link #EDGE} is the most a menu value carries.
 */
class FactoryScreenGeometryTest {
	private static final int EDGE = 32767;

	@Test
	void partWithoutWidthOrHeightIsEmpty() {
		assertTrue(Part.NOTHING.isEmpty());
		assertTrue(new Part(80, 39, 176, 74, 0, 16).isEmpty());
		assertTrue(new Part(62, 53, 176, 17, 4, 0).isEmpty());
		assertFalse(new Part(62, 52, 176, 16, 4, 1).isEmpty());
	}

	@Test
	void titles() {
		assertEquals(6, FactoryScreenGeometry.TITLE_Y);
		assertEquals(88, FactoryScreenGeometry.centredTitleX(0));
		assertEquals(67, FactoryScreenGeometry.centredTitleX(41));
		assertEquals(67, FactoryScreenGeometry.centredTitleX(42));
		assertEquals(0, FactoryScreenGeometry.centredTitleX(176));
		assertEquals(66, FactoryScreenGeometry.CARPENTER_TITLE_X);
		assertEquals(55, FactoryScreenGeometry.RAIN_TANK_TITLE_X);
	}

	@Test
	void gaugeOrigins() {
		assertEquals(new Gauge(53, 17), FactoryScreenGeometry.BOTTLER_GAUGE);
		assertEquals(new Gauge(53, 17), FactoryScreenGeometry.RAIN_TANK_GAUGE);
		assertEquals(new Gauge(16, 14), FactoryScreenGeometry.CARPENTER_GAUGE);
	}

	@Test
	void gaugeRowsAreTheTankScaledTo58() {
		assertEquals(0, FactoryScreenGeometry.gaugeRows(0, 10000));
		assertEquals(0, FactoryScreenGeometry.gaugeRows(172, 10000));
		assertEquals(1, FactoryScreenGeometry.gaugeRows(173, 10000));
		assertEquals(29, FactoryScreenGeometry.gaugeRows(5000, 10000));
		assertEquals(57, FactoryScreenGeometry.gaugeRows(9999, 10000));
		assertEquals(58, FactoryScreenGeometry.gaugeRows(10000, 10000));
		assertEquals(0, FactoryScreenGeometry.gaugeRows(517, 30000));
		assertEquals(1, FactoryScreenGeometry.gaugeRows(518, 30000));
		assertEquals(29, FactoryScreenGeometry.gaugeRows(15000, 30000));
		assertEquals(58, FactoryScreenGeometry.gaugeRows(30000, 30000));
		assertEquals(57, FactoryScreenGeometry.gaugeRows(EDGE - 1, EDGE));
		assertEquals(58, FactoryScreenGeometry.gaugeRows(EDGE, EDGE));
	}

	@Test
	void gaugeIsFilledFromTheBottomInTiles() {
		Gauge gauge = new Gauge(53, 17);
		assertEquals(List.of(), FactoryScreenGeometry.gaugeTiles(gauge, 0, 10000));
		assertEquals(List.of(new Part(53, 74, 0, 0, 16, 1)), FactoryScreenGeometry.gaugeTiles(gauge, 173, 10000));
		assertEquals(List.of(new Part(53, 59, 0, 0, 16, 16)), FactoryScreenGeometry.gaugeTiles(gauge, 2759, 10000));
		assertEquals(List.of(new Part(53, 59, 0, 0, 16, 16), new Part(53, 58, 0, 0, 16, 1)),
				FactoryScreenGeometry.gaugeTiles(gauge, 2932, 10000));
		assertEquals(List.of(new Part(53, 59, 0, 0, 16, 16), new Part(53, 46, 0, 0, 16, 13)),
				FactoryScreenGeometry.gaugeTiles(gauge, 5000, 10000));
		assertEquals(List.of(new Part(53, 59, 0, 0, 16, 16), new Part(53, 43, 0, 0, 16, 16),
						new Part(53, 27, 0, 0, 16, 16), new Part(53, 17, 0, 0, 16, 10)),
				FactoryScreenGeometry.gaugeTiles(gauge, EDGE, EDGE));
	}

	@Test
	void gaugeScaleIsDrawnOnlyOverLiquid() {
		Gauge gauge = new Gauge(16, 14);
		assertEquals(Part.NOTHING, FactoryScreenGeometry.gaugeScale(gauge, 0, 10000));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.gaugeScale(gauge, 172, 10000));
		assertEquals(new Part(16, 14, 176, 0, 16, 60), FactoryScreenGeometry.gaugeScale(gauge, 173, 10000));
		assertEquals(new Part(16, 14, 176, 0, 16, 60), FactoryScreenGeometry.gaugeScale(gauge, EDGE, EDGE));
	}

	@Test
	void bottlerProgressGrowsWhileFilling() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.bottlerProgress(0, 0));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.bottlerProgress(0, 10));
		assertEquals(new Part(80, 39, 176, 74, 0, 16), FactoryScreenGeometry.bottlerProgress(10, 10));
		assertEquals(new Part(80, 39, 176, 74, 12, 16), FactoryScreenGeometry.bottlerProgress(5, 10));
		assertEquals(new Part(80, 39, 176, 74, 22, 16), FactoryScreenGeometry.bottlerProgress(1, 10));
		assertEquals(new Part(80, 39, 176, 74, 1, 16), FactoryScreenGeometry.bottlerProgress(EDGE - 1, EDGE));
		assertEquals(new Part(80, 39, 176, 74, 24, 16), FactoryScreenGeometry.bottlerProgress(1, EDGE));
	}

	@Test
	void rainTankProgressIsTheBottlers() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.rainTankProgress(0, 10));
		assertEquals(new Part(80, 39, 176, 74, 0, 16), FactoryScreenGeometry.rainTankProgress(10, 10));
		assertEquals(new Part(80, 39, 176, 74, 12, 16), FactoryScreenGeometry.rainTankProgress(5, 10));
		assertEquals(new Part(80, 39, 176, 74, 24, 16), FactoryScreenGeometry.rainTankProgress(1, EDGE));
	}

	@Test
	void carpenterProgressGrowsWhileCrafting() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.carpenterProgress(0, 0));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.carpenterProgress(0, 10));
		assertEquals(new Part(95, 34, 176, 74, 0, 18), FactoryScreenGeometry.carpenterProgress(10, 10));
		assertEquals(new Part(95, 34, 176, 74, 23, 18), FactoryScreenGeometry.carpenterProgress(5, 10));
		assertEquals(new Part(95, 34, 176, 74, 41, 18), FactoryScreenGeometry.carpenterProgress(1, 10));
		assertEquals(new Part(95, 34, 176, 74, 1, 18), FactoryScreenGeometry.carpenterProgress(EDGE - 1, EDGE));
		assertEquals(new Part(95, 34, 176, 74, 45, 18), FactoryScreenGeometry.carpenterProgress(1, EDGE));
	}

	@Test
	void centrifugeBarGrowsUpwards() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.centrifugeProgress(0, 0));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.centrifugeProgress(10, 10));
		assertEquals(new Part(62, 45, 176, 9, 4, 8), FactoryScreenGeometry.centrifugeProgress(5, 10));
		assertEquals(new Part(62, 38, 176, 2, 4, 15), FactoryScreenGeometry.centrifugeProgress(1, 10));
		assertEquals(new Part(62, 37, 176, 1, 4, 16), FactoryScreenGeometry.centrifugeProgress(0, 10));
		assertEquals(new Part(62, 52, 176, 16, 4, 1), FactoryScreenGeometry.centrifugeProgress(EDGE - 1, EDGE));
		assertEquals(new Part(62, 37, 176, 1, 4, 16), FactoryScreenGeometry.centrifugeProgress(1, EDGE));
	}

	@Test
	void valuesOutOfStepStayWithinThePart() {
		assertEquals(58, FactoryScreenGeometry.gaugeRows(EDGE, 10000));
		assertEquals(new Part(80, 39, 176, 74, 0, 16), FactoryScreenGeometry.bottlerProgress(20, 10));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.centrifugeProgress(20, 10));
	}

	@Test
	void errorIconFromItsIndex() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.errorIcon(-1));
		assertEquals(new Part(4, 4, 0, 0, 16, 16), FactoryScreenGeometry.errorIcon(0));
		assertEquals(new Part(4, 4, 144, 0, 16, 16), FactoryScreenGeometry.errorIcon(9));
		assertEquals(new Part(4, 4, 240, 0, 16, 16), FactoryScreenGeometry.errorIcon(15));
		assertEquals(new Part(4, 4, 0, 16, 16, 16), FactoryScreenGeometry.errorIcon(16));
	}
}
