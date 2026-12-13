package com.goodoldtimes.ic2.crop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Harvest, picking, seeds, trampling and care; numbers stepped in jshell from the original. */
class CropHarvestTest {
	private static final CropCard.Drop WHEAT_1 = CropCard.Drop.of("minecraft:wheat");
	private static final CropCard.Drop WHEAT_2 = CropCard.Drop.of("minecraft:wheat", 2);

	@Test
	void harvestingRipeWheat() {
		CropState crop = CropFakes.plant(CropSpecies.WHEAT, 7, 0, 10, 0);
		List<CropCard.Drop> out = new ArrayList<>();
		assertTrue(CropRule.harvest(crop, new CropFakes.Site(), new Random(5), out));
		assertEquals(List.of(WHEAT_2, WHEAT_2, WHEAT_1), out);
		assertEquals(2, crop.size);
		assertTrue(crop.hasPlant());
	}

	@Test
	void anUnripePlantIsNotHarvested() {
		CropState crop = CropFakes.plant(CropSpecies.WHEAT, 6, 0, 10, 0);
		List<CropCard.Drop> out = new ArrayList<>();
		assertFalse(CropRule.harvest(crop, new CropFakes.Site(), new CropFakes.Rolls(), out));
		assertEquals(6, crop.size);
		assertTrue(out.isEmpty());
	}

	@Test
	void eachDropMayGetOneMore() {
		CropState crop = CropFakes.plant(CropSpecies.HOPS, 7, 0, 3, 0);
		List<CropCard.Drop> out = new ArrayList<>();
		// the first float (0.5) leaves the chance above 0, the second (0.9) ends it: one drop
		CropRule.harvest(crop, new CropFakes.Site(), new CropFakes.Rolls(0.5F, 0.9F, 3), out);
		assertEquals(List.of(CropCard.Drop.of("good-old-times:hops", 2)), out);
		out.clear();
		crop.size = 7;
		CropRule.harvest(crop, new CropFakes.Site(), new CropFakes.Rolls(0.5F, 0.9F, 4), out);
		assertEquals(List.of(CropCard.Drop.of("good-old-times:hops")), out);
	}

	@Test
	void coffeeAtSizeFourHarvestsNothing() {
		CropState crop = CropFakes.plant(CropSpecies.COFFEE, 4, 0, 0, 0);
		List<CropCard.Drop> out = new ArrayList<>();
		assertTrue(CropRule.harvest(crop, new CropFakes.Site(), new CropFakes.Rolls(0.1F, 0.9F), out));
		assertTrue(out.isEmpty());
		assertEquals(3, crop.size);
	}

	@Test
	void pickingRipeWheatByHandAndByMachine() {
		CropState hand = CropFakes.plant(CropSpecies.WHEAT, 7, 10, 25, 3);
		List<CropCard.Drop> out = new ArrayList<>();
		assertTrue(CropRule.pick(hand, new CropFakes.Site(), true, new Random(3), out));
		CropCard.Drop bag = new CropCard.Drop(CropCard.SEED_BAG, 1, new CropCard.Seed(1, 10, 25, 3, 0));
		assertEquals(List.of(WHEAT_1, WHEAT_2, WHEAT_1, bag, bag), out);
		assertFalse(hand.hasPlant());

		CropState machine = CropFakes.plant(CropSpecies.WHEAT, 7, 10, 25, 3);
		out.clear();
		CropRule.pick(machine, new CropFakes.Site(), false, new Random(3), out);
		assertEquals(List.of(WHEAT_1, WHEAT_2, WHEAT_1, bag), out);
	}

	@Test
	void pickingAYoungPlant() {
		List<CropCard.Drop> out = new ArrayList<>();
		CropRule.pick(CropFakes.plant(CropSpecies.WHEAT, 3, 0, 0, 0), new CropFakes.Site(), true, new Random(12345L), out);
		assertEquals(List.of(CropCard.Drop.of("minecraft:wheat_seeds")), out);
		out.clear();
		CropRule.pick(CropFakes.plant(CropSpecies.WHEAT, 3, 0, 0, 0), new CropFakes.Site(), true, new Random(55555L), out);
		assertTrue(out.isEmpty());
		out.clear();
		CropState sapling = CropFakes.plant(CropSpecies.WHEAT, 1, 0, 0, 0);
		CropRule.pick(sapling, new CropFakes.Site(), true, new CropFakes.Rolls(0.5F), out);
		assertTrue(out.isEmpty());
		assertFalse(sapling.hasPlant());
	}

	@Test
	void aSeedBagCarriesTheScanLevel() {
		CropState crop = CropFakes.plant(CropSpecies.HOPS, 3, 4, 5, 6);
		crop.scanLevel = 2;
		List<CropCard.Drop> out = new ArrayList<>();
		CropRule.pick(crop, new CropFakes.Site(), true, new CropFakes.Rolls(0.0F), out);
		assertEquals(List.of(new CropCard.Drop(CropCard.SEED_BAG, 1, new CropCard.Seed(19, 4, 5, 6, 2))), out);
	}

	@Test
	void theWeedIsOnlyPulled() {
		CropState weed = CropFakes.plant(CropSpecies.WEED, 3, 0, 0, 0);
		List<CropCard.Drop> out = new ArrayList<>();
		assertTrue(weed.card().leftClick(weed, new CropFakes.Site(), new CropFakes.Walker(), new CropFakes.Rolls(), out));
		assertTrue(out.isEmpty());
		assertFalse(weed.hasPlant());
	}

	@Test
	void trampling() {
		CropFakes.Walker runner = new CropFakes.Walker();
		runner.sprinting = true;
		CropState wheat = CropFakes.plant(CropSpecies.WHEAT, 3, 0, 0, 10);
		assertFalse(CropRule.walkThrough(wheat, runner, new CropFakes.Rolls(1)));
		assertFalse(CropRule.walkThrough(wheat, runner, new CropFakes.Rolls(0, 10)));
		assertTrue(wheat.hasPlant());
		assertTrue(CropRule.walkThrough(wheat, runner, new CropFakes.Rolls(0, 11)));
		assertFalse(wheat.hasPlant());

		CropFakes.Walker walker = new CropFakes.Walker();
		assertFalse(CropRule.walkThrough(CropFakes.plant(CropSpecies.WHEAT, 3, 0, 0, 0), walker, new CropFakes.Rolls()));
		walker.falling = true;
		walker.living = false;
		assertFalse(CropRule.walkThrough(CropFakes.plant(CropSpecies.WHEAT, 3, 0, 0, 0), walker, new CropFakes.Rolls()));
		assertFalse(CropRule.walkThrough(CropFakes.plant(CropSpecies.REED, 3, 0, 0, 0), runner, new CropFakes.Rolls()));
		assertFalse(CropRule.walkThrough(new CropState(), runner, new CropFakes.Rolls()));
	}

	@Test
	void venomiliaPoisonsAndShrinks() {
		CropState crop = CropFakes.plant(CropSpecies.VENOMILIA, 5, 0, 0, 0);
		CropFakes.Walker walker = new CropFakes.Walker();
		assertFalse(CropRule.walkThrough(crop, walker, new CropFakes.Rolls(3)));
		assertEquals(160, walker.poisonTicks);
		assertEquals(4, crop.size);

		CropState other = CropFakes.plant(CropSpecies.VENOMILIA, 5, 0, 0, 0);
		CropFakes.Walker sneaking = new CropFakes.Walker();
		sneaking.player = true;
		sneaking.sneaking = true;
		CropRule.walkThrough(other, sneaking, new CropFakes.Rolls(1));
		assertEquals(0, sneaking.poisonTicks);
		assertEquals(5, other.size);
		CropRule.walkThrough(other, sneaking, new CropFakes.Rolls(0, 9));
		assertEquals(280, sneaking.poisonTicks);
		assertEquals(4, other.size);
	}

	@Test
	void fertilizer() {
		CropState crop = new CropState();
		crop.nutrientStorage = 99;
		assertTrue(CropRule.applyFertilizer(crop, true));
		assertEquals(199, crop.nutrientStorage);
		assertFalse(CropRule.applyFertilizer(crop, true));
		crop.nutrientStorage = 0;
		assertTrue(CropRule.applyFertilizer(crop, false));
		assertEquals(90, crop.nutrientStorage);
	}

	@Test
	void hydration() {
		CropState crop = new CropState();
		crop.waterStorage = 50;
		assertEquals(150, CropRule.applyHydration(crop, true, 10000));
		assertEquals(200, crop.waterStorage);
		assertEquals(CropRule.REFUSED, CropRule.applyHydration(crop, true, 10000));
		crop.waterStorage = 179;
		assertEquals(1, CropRule.applyHydration(crop, false, 10000));
		assertEquals(CropRule.REFUSED, CropRule.applyHydration(crop, false, 10000));
		assertEquals(20, CropRule.applyHydration(crop, true, 20));
		assertEquals(200, crop.waterStorage);
	}

	@Test
	void weedExStorageAndItsHarm() {
		CropState crop = CropFakes.plant(CropSpecies.WHEAT, 3, 5, 5, 5);
		assertTrue(CropRule.applyWeedEx(crop, true, new CropFakes.Rolls(0, 1)));
		assertEquals(50, crop.weedExStorage);
		assertTrue(CropRule.applyWeedEx(crop, true, new CropFakes.Rolls(1, 0, 0)));
		assertEquals(100, crop.weedExStorage);
		assertEquals(4, crop.growth);
		assertEquals(4, crop.gain);
		assertEquals(4, crop.resistance);
		assertFalse(CropRule.applyWeedEx(crop, true, new CropFakes.Rolls()));
		assertTrue(CropRule.applyWeedEx(crop, false, new CropFakes.Rolls(0, 1)));
		assertEquals(3, crop.gain);
		assertEquals(3, crop.resistance);
		assertEquals(4, crop.growth);
		assertFalse(CropRule.applyWeedEx(crop, false, new CropFakes.Rolls()));
		crop.weedExStorage = 100;
		assertTrue(CropRule.applyWeedEx(crop, false, new CropFakes.Rolls(0, 4)));
		assertEquals(2, crop.resistance);
		assertEquals(3, crop.gain);

		CropState weed = CropFakes.plant(CropSpecies.WEED, 2, 5, 5, 5);
		weed.weedExStorage = 50;
		CropRule.applyWeedEx(weed, false, new CropFakes.Rolls(0));
		assertEquals(5, weed.resistance);
	}

	@Test
	void waterAndSeedsAsFood() {
		CropState crop = new CropState();
		assertTrue(CropRule.applyWater(crop));
		assertEquals(10, crop.waterStorage);
		assertFalse(CropRule.applyWater(crop));
		crop.nutrientStorage = 50;
		assertTrue(CropRule.feedSeeds(crop));
		assertEquals(75, crop.nutrientStorage);
		assertFalse(CropRule.feedSeeds(crop));
	}
}
