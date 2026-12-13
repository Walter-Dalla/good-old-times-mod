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
	void weedAppearsOnAnEmptyStickOneTickInAHundred() {
		CropState crop = new CropState();
		CropFakes.Rolls rolls = new CropFakes.Rolls(1);
		CropRule.tick(crop, poorSite(), 256, rolls);
		assertFalse(crop.hasPlant());
		assertTrue(rolls.used());

		crop.upgraded = true;
		crop.growthPoints = 7;
		CropRule.tick(crop, poorSite(), 256, new CropFakes.Rolls(1, 0, 3));
		assertEquals(CropSpecies.WEED.id(), crop.species);
		assertEquals(1, crop.size);
		assertFalse(crop.upgraded);
		assertTrue(crop.growthPoints > 7);
	}

	@Test
	void weedExKeepsWeedsAwayAndWearsOff() {
		CropState crop = new CropState();
		crop.weedExStorage = 10;
		CropRule.tick(crop, poorSite(), 256, new CropFakes.Rolls(0, 5));
		assertFalse(crop.hasPlant());
		assertEquals(5, crop.weedExStorage);
		CropRule.tick(crop, poorSite(), 256, new CropFakes.Rolls(1, 0));
		assertEquals(4, crop.weedExStorage);
		crop.weedExStorage = 3;
		CropRule.tick(crop, poorSite(), 256, new CropFakes.Rolls(0));
		assertEquals(-2, crop.weedExStorage);
		assertFalse(crop.hasPlant());
	}

	@Test
	void weedSpreadsToAnEmptyNeighbourStick() {
		CropState weed = CropFakes.plant(CropSpecies.WEED, 2, 10, 0, 0);
		CropFakes.Site site = poorSite();
		CropState west = new CropState();
		site.neighbours.put(CropSite.Side.WEST, west);
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(1, 1));
		assertEquals(CropSpecies.WEED.id(), west.species);
		assertEquals(1, west.size);
		assertEquals(11, west.growth);
	}

	@Test
	void weedTickSpreadsNorth() {
		CropState weed = CropFakes.plant(CropSpecies.WEED, 2, 10, 0, 0);
		CropFakes.Site site = new CropFakes.Site();
		CropState north = CropFakes.plant(CropSpecies.WHEAT, 4, 3, 3, 0);
		north.upgraded = true;
		site.neighbours.put(CropSite.Side.NORTH, north);
		CropFakes.Rolls rolls = new CropFakes.Rolls(0, 12, 3, 0, 0);
		CropRule.tick(weed, site, 256, rolls);
		assertTrue(rolls.used());
		assertEquals(CropSpecies.WEED.id(), north.species);
		assertEquals(10, north.growth);
		assertEquals(0, north.gain);
		assertFalse(north.upgraded);
	}

	@Test
	void weedTickDoesNotSpreadOnAHighRoll() {
		CropState weed = CropFakes.plant(CropSpecies.WEED, 2, 10, 0, 0);
		CropFakes.Rolls rolls = new CropFakes.Rolls(0, 13);
		CropRule.tick(weed, new CropFakes.Site(), 256, rolls);
		assertTrue(rolls.used());
	}

	@Test
	void weedOnlyReachesWestAndNorth() {
		CropState weed = CropFakes.plant(CropSpecies.WEED, 2, 10, 0, 0);
		CropFakes.Site site = poorSite();
		for (CropSite.Side side : CropSite.Side.values()) {
			site.neighbours.put(side, new CropState());
		}
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(0));
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(2));
		for (CropSite.Side side : CropSite.Side.values()) {
			assertFalse(site.neighbours.get(side).hasPlant(), side.name());
		}
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(1, 0));
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(3, 0));
		assertTrue(site.neighbours.get(CropSite.Side.WEST).hasPlant());
		assertTrue(site.neighbours.get(CropSite.Side.NORTH).hasPlant());
		assertFalse(site.neighbours.get(CropSite.Side.EAST).hasPlant());
		assertFalse(site.neighbours.get(CropSite.Side.SOUTH).hasPlant());
	}

	@Test
	void weedAgainstAPlantsResistanceAndWeedEx() {
		CropState weed = CropFakes.plant(CropSpecies.WEED, 2, 31, 0, 0);
		CropFakes.Site site = poorSite();
		CropState wheat = CropFakes.plant(CropSpecies.WHEAT, 4, 0, 0, 20);
		site.neighbours.put(CropSite.Side.WEST, wheat);
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(1, 19));
		assertEquals(CropSpecies.WHEAT.id(), wheat.species);
		wheat.weedExStorage = 50;
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(1, 31));
		assertEquals(CropSpecies.WHEAT.id(), wheat.species);
		assertEquals(45, wheat.weedExStorage);
		wheat.weedExStorage = 0;
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(1, 20));
		assertEquals(CropSpecies.WEED.id(), wheat.species);
		assertEquals(31, wheat.growth);

		CropState otherWeed = CropFakes.plant(CropSpecies.WEED, 2, 0, 0, 0);
		site.neighbours.put(CropSite.Side.NORTH, otherWeed);
		CropFakes.Rolls rolls = new CropFakes.Rolls(3);
		CropRule.spreadWeed(weed, site, rolls);
		assertTrue(rolls.used());
		assertEquals(2, otherWeed.size);
	}

	@Test
	void weedOvergrowsBareGround() {
		CropState weed = CropFakes.plant(CropSpecies.WEED, 2, 0, 0, 0);
		CropFakes.Site site = poorSite();
		site.under.put(CropSite.Side.WEST, "minecraft:dirt");
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(1));
		assertTrue(site.overgrown.contains(CropSite.Side.WEST));
		site.under.put(CropSite.Side.NORTH, "minecraft:stone");
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(3));
		assertFalse(site.overgrown.contains(CropSite.Side.NORTH));
		site.under.put(CropSite.Side.NORTH, "minecraft:farmland");
		site.at.put(CropSite.Side.NORTH, "minecraft:stone");
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(3));
		assertFalse(site.overgrown.contains(CropSite.Side.NORTH));
		site.at.put(CropSite.Side.NORTH, CropSite.AIR);
		CropRule.spreadWeed(weed, site, new CropFakes.Rolls(3));
		assertTrue(site.overgrown.contains(CropSite.Side.NORTH));
	}

	@Test
	void venomiliaIsAWeedOnlyAtSizeFive() {
		assertFalse(CropSpecies.VENOMILIA.isWeed(CropFakes.plant(CropSpecies.VENOMILIA, 4, 31, 0, 0)));
		assertTrue(CropSpecies.VENOMILIA.isWeed(CropFakes.plant(CropSpecies.VENOMILIA, 5, 8, 0, 0)));
		assertFalse(CropSpecies.VENOMILIA.isWeed(CropFakes.plant(CropSpecies.VENOMILIA, 5, 7, 0, 0)));
		assertTrue(CropSpecies.WHEAT.isWeed(CropFakes.plant(CropSpecies.WHEAT, 2, 24, 0, 0)));
		assertFalse(CropSpecies.WHEAT.isWeed(CropFakes.plant(CropSpecies.WHEAT, 1, 24, 0, 0)));
		assertFalse(CropSpecies.WEED.isWeed(CropFakes.plant(CropSpecies.WEED, 1, 0, 0, 0)));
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
