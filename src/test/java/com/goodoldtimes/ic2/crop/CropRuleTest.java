package com.goodoldtimes.ic2.crop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.ic2.crop.CropSite.Biome;
import java.util.EnumSet;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Surroundings, growth and weeds of a crop stick; numbers stepped in jshell from the original. */
class CropRuleTest {
	/** Forest, wet farmland, dirt 2 and 3 under, height 100, one closed neighbour, sky. */
	private static CropFakes.Site goodSite() {
		CropFakes.Site site = new CropFakes.Site();
		site.biome = EnumSet.of(Biome.FOREST);
		site.moisture = 7;
		site.below.put(1, "minecraft:farmland");
		site.below.put(2, "minecraft:dirt");
		site.below.put(3, "minecraft:dirt");
		site.below.put(4, "minecraft:stone");
		site.y = 100;
		site.closed.add("-1,0");
		site.sky = true;
		return site;
	}

	/** No biome bonus, dry, nothing under, height 64, no sky. */
	private static CropFakes.Site poorSite() {
		CropFakes.Site site = new CropFakes.Site();
		site.sky = false;
		return site;
	}

	@Test
	void readingsOfAGoodSite() {
		CropState crop = CropFakes.plant(CropSpecies.WHEAT, 1, 5, 3, 2);
		crop.waterStorage = 10;
		crop.nutrientStorage = 30;
		CropFakes.Site site = goodSite();
		assertEquals(6, CropRule.humidity(crop, site));
		assertEquals(5, CropRule.nutrients(crop, site));
		assertEquals(7, CropRule.airQuality(crop, site));
	}

	@Test
	void biomeBonuses() {
		CropState crop = new CropState();
		CropFakes.Site site = poorSite();
		site.biome = EnumSet.of(Biome.SWAMP);
		assertEquals(2, CropRule.readHumidity(crop, site));
		assertEquals(2, CropRule.readNutrients(crop, site));
		site.biome = EnumSet.of(Biome.RIVER);
		assertEquals(2, CropRule.readHumidity(crop, site));
		assertEquals(0, CropRule.readNutrients(crop, site));
		site.biome = EnumSet.of(Biome.JUNGLE);
		assertEquals(1, CropRule.readHumidity(crop, site));
		assertEquals(2, CropRule.readNutrients(crop, site));
		site.biome = EnumSet.of(Biome.MUSHROOM);
		assertEquals(0, CropRule.readHumidity(crop, site));
		assertEquals(2, CropRule.readNutrients(crop, site));
		site.biome = EnumSet.of(Biome.DESERT);
		assertEquals(-1, CropRule.readHumidity(crop, site));
		crop.waterStorage = 4;
		assertEquals(0, CropRule.readHumidity(crop, site));
		crop.waterStorage = 5;
		assertEquals(2, CropRule.readHumidity(crop, site));
	}

	@Test
	void airQualityLooksAtFourSpotsOnly() {
		CropFakes.Site site = poorSite();
		assertEquals(4, CropRule.readAirQuality(site));
		site.closed.add("-1,-1");
		site.closed.add("-1,0");
		site.closed.add("0,-1");
		assertEquals(2, CropRule.readAirQuality(site));
		site.closed.add("1,1");
		site.closed.add("1,0");
		assertEquals(2, CropRule.readAirQuality(site));
		site.y = 200;
		site.sky = true;
		assertEquals(8, CropRule.readAirQuality(site));
		site.y = 10;
		assertEquals(4, CropRule.readAirQuality(site));
	}

	@Test
	void cachedReadingsStayUntilTheirTurn() {
		CropState crop = CropFakes.plant(CropSpecies.WHEAT, 1, 0, 0, 0);
		CropFakes.Site site = poorSite();
		assertEquals(0, CropRule.humidity(crop, site));
		crop.waterStorage = 100;
		assertEquals(0, CropRule.humidity(crop, site));
		CropRule.tick(crop, site, 256, new Random(1));
		assertEquals(0, crop.humidity);
		CropRule.tick(crop, site, 1024, new Random(1));
		assertEquals(2 + (99 + 24) / 25, crop.humidity);
	}

	@Test
	void fortyCropTicksOfWheat() {
		CropState crop = CropFakes.plant(CropSpecies.WHEAT, 1, 5, 3, 2);
		crop.waterStorage = 10;
		crop.nutrientStorage = 30;
		CropFakes.Site site = goodSite();
		Random random = new Random(42);
		int ticker = 512;
		for (int t = 0; t < 40; t++) {
			ticker += CropRule.TICK_RATE;
			CropRule.tick(crop, site, ticker, random);
		}
		assertEquals(4, crop.size);
		assertEquals(91, crop.growthPoints);
		assertEquals(0, crop.nutrientStorage);
		assertEquals(0, crop.waterStorage);
		assertEquals(3, crop.humidity);
		assertEquals(3, crop.nutrients);
		assertEquals(7, crop.airQuality);
	}

	@Test
	void aPlantFarBelowItsNeedsDies() {
		CropState crop = CropFakes.plant(CropSpecies.AURELIA, 2, 20, 20, 0);
		crop.growthPoints = 50;
		assertEquals(0, CropRule.growthRate(crop, poorSite(), new Random(7)));
		assertFalse(crop.hasPlant());
		assertEquals(0, crop.size);
		assertEquals(50, crop.growthPoints);
	}

	@Test
	void aPlantSomewhatBelowItsNeedsGrowsSlower() {
		CropState crop = CropFakes.plant(CropSpecies.VENOMILIA, 2, 5, 5, 5);
		assertEquals(7, CropRule.growthRate(crop, poorSite(), new Random(11)));
		assertTrue(crop.hasPlant());
	}

	@Test
	void aGrownPlantTakesNoPoints() {
		CropState crop = CropFakes.plant(CropSpecies.WHEAT, 7, 0, 0, 0);
		crop.nutrientStorage = 3;
		CropRule.tick(crop, goodSite(), 256, new CropFakes.Rolls());
		assertEquals(0, crop.growthPoints);
		assertEquals(7, crop.size);
		assertEquals(2, crop.nutrientStorage);
	}

	@Test
	void netherWartOnSoulSandGrowsHalfAgainAsFast() {
		CropState crop = CropFakes.plant(CropSpecies.NETHER_WART, 1, 1, 1, 1);
		CropFakes.Site site = poorSite();
		site.below.put(1, "minecraft:soul_sand");
		CropRule.tick(crop, site, 256, new Random(3));
		assertEquals(13, crop.growthPoints);
	}

	@Test
	void wartsTurnIntoEachOtherOnTheOthersBlock() {
		CropFakes.Site snow = poorSite();
		snow.below.put(1, "minecraft:dirt");
		snow.below.put(2, "minecraft:snow_block");
		CropState wart = CropFakes.plant(CropSpecies.NETHER_WART, 2, 0, 0, 0);
		CropSpecies.NETHER_WART.tick(wart, snow, new CropFakes.Rolls(1));
		assertEquals(16, wart.species);
		CropSpecies.NETHER_WART.tick(wart, snow, new CropFakes.Rolls(0));
		assertEquals(CropSpecies.TERRA_WART.id(), wart.species);

		CropFakes.Site soul = poorSite();
		soul.below.put(1, "minecraft:soul_sand");
		CropState terra = CropFakes.plant(CropSpecies.TERRA_WART, 2, 0, 0, 0);
		CropSpecies.TERRA_WART.tick(terra, soul, new CropFakes.Rolls(0));
		assertEquals(CropSpecies.NETHER_WART.id(), terra.species);
	}
}
