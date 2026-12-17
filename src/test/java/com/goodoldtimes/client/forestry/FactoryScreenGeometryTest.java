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
		assertEquals(65, FactoryScreenGeometry.MOISTENER_TITLE_X);
		assertEquals(65, FactoryScreenGeometry.SQUEEZER_TITLE_X);
	}

	@Test
	void farmTitlesAtSixtySeventyFiveAndSixtyFive() {
		assertEquals(60, FactoryScreenGeometry.FARM_WIDE_TITLE_X);
		assertEquals(75, FactoryScreenGeometry.FARM_NARROW_TITLE_X);
		assertEquals(65, FactoryScreenGeometry.FORESTER_TITLE_X);
		assertEquals(8, FactoryScreenGeometry.FARM_INVENTORY_LABEL_X);
		assertEquals(72, FactoryScreenGeometry.FARM_INVENTORY_LABEL_Y);
	}

	@Test
	void gaugeOrigins() {
		assertEquals(new Gauge(53, 17), FactoryScreenGeometry.BOTTLER_GAUGE);
		assertEquals(new Gauge(53, 17), FactoryScreenGeometry.RAIN_TANK_GAUGE);
		assertEquals(new Gauge(16, 14), FactoryScreenGeometry.CARPENTER_GAUGE);
		assertEquals(new Gauge(35, 19), FactoryScreenGeometry.FERMENTER_RESOURCE_GAUGE);
		assertEquals(new Gauge(125, 19), FactoryScreenGeometry.FERMENTER_PRODUCT_GAUGE);
		assertEquals(new Gauge(35, 15), FactoryScreenGeometry.STILL_RESOURCE_GAUGE);
		assertEquals(new Gauge(125, 15), FactoryScreenGeometry.STILL_PRODUCT_GAUGE);
		assertEquals(new Gauge(16, 16), FactoryScreenGeometry.MOISTENER_GAUGE);
		assertEquals(new Gauge(85, 15), FactoryScreenGeometry.SQUEEZER_GAUGE);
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
	void fermenterFuelBarSinks() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.fermenterFuel(0, 0));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.fermenterFuel(0, 10));
		assertEquals(new Part(98, 62, 176, 94, 4, 1), FactoryScreenGeometry.fermenterFuel(1, 10));
		assertEquals(new Part(98, 55, 176, 87, 4, 8), FactoryScreenGeometry.fermenterFuel(5, 10));
		assertEquals(new Part(98, 47, 176, 79, 4, 16), FactoryScreenGeometry.fermenterFuel(10, 10));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.fermenterFuel(1, EDGE));
		assertEquals(new Part(98, 48, 176, 80, 4, 15), FactoryScreenGeometry.fermenterFuel(EDGE - 1, EDGE));
		assertEquals(new Part(98, 47, 176, 79, 4, 16), FactoryScreenGeometry.fermenterFuel(EDGE, EDGE));
	}

	@Test
	void fermenterProgressBarSinks() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.fermenterProgress(0, 0));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.fermenterProgress(0, 10));
		assertEquals(new Part(74, 41, 176, 69, 4, 8), FactoryScreenGeometry.fermenterProgress(5, 10));
		assertEquals(new Part(74, 33, 176, 61, 4, 16), FactoryScreenGeometry.fermenterProgress(10, 10));
		assertEquals(new Part(74, 34, 176, 62, 4, 15), FactoryScreenGeometry.fermenterProgress(EDGE - 1, EDGE));
		assertEquals(new Part(74, 33, 176, 61, 4, 16), FactoryScreenGeometry.fermenterProgress(EDGE, EDGE));
	}

	@Test
	void stillFlameOnlyWhileDistilling() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.stillFlame(0));
		assertEquals(new Part(81, 57, 176, 60, 14, 14), FactoryScreenGeometry.stillFlame(1));
		assertEquals(new Part(81, 57, 176, 60, 14, 14), FactoryScreenGeometry.stillFlame(EDGE));
	}

	@Test
	void stillBarIsFullBeforeTheFirstBatchAndSinks() {
		assertEquals(new Part(84, 18, 176, 75, 4, 16), FactoryScreenGeometry.stillProgress(0, 0));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.stillProgress(0, 10));
		assertEquals(new Part(84, 26, 176, 83, 4, 8), FactoryScreenGeometry.stillProgress(5, 10));
		assertEquals(new Part(84, 18, 176, 75, 4, 16), FactoryScreenGeometry.stillProgress(10, 10));
		assertEquals(new Part(84, 19, 176, 76, 4, 15), FactoryScreenGeometry.stillProgress(EDGE - 1, EDGE));
		assertEquals(new Part(84, 18, 176, 75, 4, 16), FactoryScreenGeometry.stillProgress(EDGE, EDGE));
	}

	@Test
	void moistenerProductionGrowsWhileProducing() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.moistenerProduction(0, 0));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.moistenerProduction(0, 10));
		assertEquals(new Part(124, 36, 176, 74, 0, 16), FactoryScreenGeometry.moistenerProduction(10, 10));
		assertEquals(new Part(124, 36, 176, 74, 8, 16), FactoryScreenGeometry.moistenerProduction(5, 10));
		assertEquals(new Part(124, 36, 176, 74, 15, 16), FactoryScreenGeometry.moistenerProduction(1, 10));
		assertEquals(new Part(124, 36, 176, 74, 1, 16), FactoryScreenGeometry.moistenerProduction(EDGE - 1, EDGE));
		assertEquals(new Part(124, 36, 176, 74, 16, 16), FactoryScreenGeometry.moistenerProduction(1, EDGE));
	}

	@Test
	void moistenerStripGrowsUpwardsWithLiquid() {
		assertEquals(Part.NOTHING, FactoryScreenGeometry.moistenerConsumption(0, 10, 1));
		assertEquals(Part.NOTHING, FactoryScreenGeometry.moistenerConsumption(5, 10, 0));
		assertEquals(new Part(93, 72, 176, 146, 29, 0), FactoryScreenGeometry.moistenerConsumption(10, 10, 1));
		assertEquals(new Part(93, 45, 176, 119, 29, 27), FactoryScreenGeometry.moistenerConsumption(5, 10, 1));
		assertEquals(new Part(93, 23, 176, 97, 29, 49), FactoryScreenGeometry.moistenerConsumption(1, 10, 10000));
		assertEquals(new Part(93, 71, 176, 145, 29, 1), FactoryScreenGeometry.moistenerConsumption(EDGE - 1, EDGE, 1));
		assertEquals(new Part(93, 18, 176, 92, 29, 54), FactoryScreenGeometry.moistenerConsumption(1, EDGE, 1));
	}

	@Test
	void squeezerProgressGrows() {
		assertEquals(new Part(75, 20, 176, 60, 0, 18), FactoryScreenGeometry.squeezerProgress(0, 0));
		assertEquals(new Part(75, 20, 176, 60, 0, 18), FactoryScreenGeometry.squeezerProgress(10, 10));
		assertEquals(new Part(75, 20, 176, 60, 22, 18), FactoryScreenGeometry.squeezerProgress(5, 10));
		assertEquals(new Part(75, 20, 176, 60, 43, 18), FactoryScreenGeometry.squeezerProgress(0, 10));
		assertEquals(new Part(75, 20, 176, 60, 1, 18), FactoryScreenGeometry.squeezerProgress(EDGE - 1, EDGE));
		assertEquals(new Part(75, 20, 176, 60, 43, 18), FactoryScreenGeometry.squeezerProgress(1, EDGE));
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
