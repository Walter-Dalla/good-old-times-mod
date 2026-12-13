package com.goodoldtimes.ic2.crop;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

/** The species table of docs/modpack/industrialcraft-2-plantacoes.md, row by row. */
class CropSpeciesTest {
	/**
	 * One row: id, name, tier, stats, attributes, largest size, growth time from each size 1 to the
	 * largest - 1, harvest size, the item given there, size after harvest.
	 */
	private record Row(int id, String name, int tier, int[] stats, String[] attributes, int maxSize,
			int[] growthTimes, int harvestSize, String gives, int sizeAfter) {
	}

	private static Row row(int id, String name, int tier, int[] stats, String[] attributes, int maxSize,
			int[] growthTimes, int harvestSize, String gives, int sizeAfter) {
		return new Row(id, name, tier, stats, attributes, maxSize, growthTimes, harvestSize, gives, sizeAfter);
	}

	private static final List<Row> TABLE = List.of(
			row(0, "Weed", 0, new int[] {0, 0, 1, 0, 5}, new String[] {"Weed", "Bad"}, 3,
					new int[] {300, 300}, 0, null, 0),
			row(1, "Wheat", 1, new int[] {0, 4, 0, 0, 2}, new String[] {"Yellow", "Food", "Wheat"}, 7,
					new int[] {200, 200, 200, 200, 200, 200}, 7, "minecraft:wheat", 2),
			row(2, "Pumpkin", 1, new int[] {0, 1, 0, 3, 1}, new String[] {"Orange", "Decoration", "Stem"}, 4,
					new int[] {200, 200, 600}, 4, "minecraft:pumpkin", 3),
			row(3, "Melon", 2, new int[] {0, 4, 0, 2, 0}, new String[] {"Green", "Food", "Stem"}, 4,
					new int[] {250, 250, 700}, 4, null, 3),
			row(4, "Dandelion", 2, new int[] {1, 1, 0, 5, 1}, new String[] {"Yellow", "Flower"}, 4,
					new int[] {400, 400, 600}, 4, "minecraft:yellow_dye", 3),
			row(5, "Rose", 2, new int[] {1, 1, 0, 5, 1}, new String[] {"Red", "Flower", "Rose"}, 4,
					new int[] {400, 400, 600}, 4, "minecraft:red_dye", 3),
			row(6, "Blackthorn", 2, new int[] {1, 1, 0, 5, 1}, new String[] {"Black", "Flower", "Rose"}, 4,
					new int[] {400, 400, 600}, 4, "minecraft:ink_sac", 3),
			row(7, "Tulip", 2, new int[] {1, 1, 0, 5, 1}, new String[] {"Purple", "Flower", "Tulip"}, 4,
					new int[] {400, 400, 600}, 4, "minecraft:purple_dye", 3),
			row(8, "Cyazint", 2, new int[] {1, 1, 0, 5, 1}, new String[] {"Blue", "Flower"}, 4,
					new int[] {400, 400, 600}, 4, "minecraft:cyan_dye", 3),
			row(9, "Venomilia", 3, new int[] {3, 1, 3, 3, 3}, new String[] {"Purple", "Flower", "Tulip", "Poison"}, 5,
					new int[] {400, 400, 600, 600}, 4, "minecraft:purple_dye", 3),
			row(10, "Reed", 2, new int[] {0, 0, 1, 0, 2}, new String[] {"Reed"}, 3,
					new int[] {200, 200}, 3, "minecraft:sugar_cane", 1),
			row(11, "Stickreed", 4, new int[] {2, 0, 1, 0, 1}, new String[] {"Reed", "Resin"}, 4,
					new int[] {100, 100, 100}, 3, "minecraft:sugar_cane", 1),
			row(12, "Cocoa", 3, new int[] {1, 3, 0, 4, 0}, new String[] {"Brown", "Food", "Stem"}, 4,
					new int[] {400, 400, 900}, 4, "minecraft:cocoa_beans", 3),
			row(13, "Ferru", 6, new int[] {2, 0, 0, 1, 0}, new String[] {"Gray", "Leaves", "Metal"}, 4,
					new int[] {800, 800, 2000}, 4, "good-old-times:small_iron_dust", 2),
			row(14, "Aurelia", 8, new int[] {2, 0, 0, 2, 0}, new String[] {"Gold", "Leaves", "Metal"}, 4,
					new int[] {1000, 1000, 2200}, 4, "minecraft:gold_nugget", 2),
			row(15, "Redwheat", 6, new int[] {3, 0, 0, 2, 0}, new String[] {"Red", "Redstone", "Wheat"}, 7,
					new int[] {600, 600, 600, 600, 600, 600}, 7, null, 2),
			row(16, "Nether Wart", 5, new int[] {4, 2, 0, 2, 1},
					new String[] {"Red", "Nether", "Ingredient", "Soulsand"}, 3,
					new int[] {1000, 1000}, 3, "minecraft:nether_wart", 1),
			row(17, "Terra Wart", 5, new int[] {2, 4, 0, 3, 0}, new String[] {"Blue", "Aether", "Consumable", "Snow"}, 3,
					new int[] {1000, 1000}, 3, "good-old-times:terra_wart", 1),
			row(18, "Coffee", 7, new int[] {1, 4, 1, 2, 0}, new String[] {"Leaves", "Ingrident", "Beans"}, 5,
					new int[] {1400, 1400, 700, 2100}, 5, "good-old-times:coffee_beans", 3),
			row(19, "Hops", 5, new int[] {2, 2, 0, 1, 1}, new String[] {"Green", "Ingredient", "Wheat"}, 7,
					new int[] {600, 600, 600, 600, 600, 600}, 7, "good-old-times:hops", 3));

	@Test
	void theTwentySpeciesOf195bMatchTheSpecTable() {
		List<CropCard> all = CropSpecies.all();
		assertTrue(all.size() >= 20);
		CropFakes.Site site = new CropFakes.Site();
		RandomGenerator noRolls = new CropFakes.Rolls();
		for (Row row : TABLE) {
			CropCard card = CropSpecies.byId(row.id());
			assertSame(all.get(row.id()), card);
			assertEquals(row.id(), card.id(), row.name());
			assertEquals(row.name(), card.name());
			assertEquals(row.tier(), card.tier(), row.name());
			for (int i = 0; i < 5; i++) {
				assertEquals(row.stats()[i], card.stat(i), row.name() + " stat " + i);
			}
			assertArrayEquals(row.attributes(), card.attributes(), row.name());
			assertEquals(row.maxSize(), card.maxSize(), row.name());
			for (int size = 1; size < row.maxSize(); size++) {
				CropState state = CropFakes.plant(card, size, 0, 0, 0);
				assertEquals(row.growthTimes()[size - 1], card.growthDuration(state), row.name() + " size " + size);
			}
			if (row.harvestSize() == 0) {
				for (int size = 1; size <= row.maxSize(); size++) {
					assertFalse(card.canBeHarvested(CropFakes.plant(card, size, 0, 0, 0)), row.name());
				}
				continue;
			}
			CropState ripe = CropFakes.plant(card, row.harvestSize(), 0, 0, 0);
			assertTrue(card.canBeHarvested(ripe), row.name());
			assertFalse(card.canBeHarvested(CropFakes.plant(card, 1, 0, 0, 0)), row.name());
			if (row.gives() != null) {
				assertEquals(row.gives(), card.gain(ripe, site, noRolls).item(), row.name());
				assertEquals(row.sizeAfter(), card.sizeAfterHarvest(ripe, noRolls), row.name());
			}
		}
	}

	@Test
	void growthStopsAtTheLargestSizeInGoodConditions() {
		CropFakes.Site site = new CropFakes.Site();
		site.light = 15;
		site.below.put(1, "minecraft:farmland");
		site.below.put(2, "minecraft:iron_ore");
		for (CropCard card : List.of(CropSpecies.WEED, CropSpecies.WHEAT, CropSpecies.PUMPKIN, CropSpecies.MELON,
				CropSpecies.ROSE, CropSpecies.REED, CropSpecies.STICKREED, CropSpecies.FERRU, CropSpecies.NETHER_WART,
				CropSpecies.TERRA_WART, CropSpecies.COFFEE, CropSpecies.HOPS)) {
			assertTrue(card.canGrow(CropFakes.plant(card, card.maxSize() - 1, 0, 0, 0), site), card.name());
			assertFalse(card.canGrow(CropFakes.plant(card, card.maxSize(), 0, 0, 0), site), card.name());
		}
	}

	@Test
	void venomiliaStopsAtSizeFourAndNeverReachesFive() {
		CropFakes.Site site = new CropFakes.Site();
		site.light = 15;
		assertTrue(CropSpecies.VENOMILIA.canGrow(CropFakes.plant(CropSpecies.VENOMILIA, 3, 0, 0, 0), site));
		assertFalse(CropSpecies.VENOMILIA.canGrow(CropFakes.plant(CropSpecies.VENOMILIA, 4, 0, 0, 0), site));
		site.light = 11;
		assertFalse(CropSpecies.VENOMILIA.canGrow(CropFakes.plant(CropSpecies.VENOMILIA, 1, 0, 0, 0), site));
		CropState five = CropFakes.plant(CropSpecies.VENOMILIA, 5, 0, 0, 0);
		assertEquals("good-old-times:grin_powder", CropSpecies.VENOMILIA.gain(five, site, new CropFakes.Rolls()).item());
	}

	@Test
	void lightAndBlockConditions() {
		CropFakes.Site site = new CropFakes.Site();
		site.light = 8;
		assertFalse(CropSpecies.WHEAT.canGrow(CropFakes.plant(CropSpecies.WHEAT, 1, 0, 0, 0), site));
		site.light = 9;
		assertTrue(CropSpecies.WHEAT.canGrow(CropFakes.plant(CropSpecies.WHEAT, 1, 0, 0, 0), site));
		assertFalse(CropSpecies.ROSE.canGrow(CropFakes.plant(CropSpecies.ROSE, 1, 0, 0, 0), site));
		site.light = 4;
		assertFalse(CropSpecies.REDWHEAT.canGrow(CropFakes.plant(CropSpecies.REDWHEAT, 1, 0, 0, 0), site));
		site.light = 5;
		assertTrue(CropSpecies.REDWHEAT.canGrow(CropFakes.plant(CropSpecies.REDWHEAT, 1, 0, 0, 0), site));
		site.light = 11;
		assertFalse(CropSpecies.REDWHEAT.canGrow(CropFakes.plant(CropSpecies.REDWHEAT, 1, 0, 0, 0), site));

		CropState ferru = CropFakes.plant(CropSpecies.FERRU, 3, 0, 0, 0);
		site.below.put(1, "minecraft:farmland");
		site.below.put(2, "minecraft:dirt");
		site.below.put(3, "minecraft:iron_ore");
		assertTrue(CropSpecies.FERRU.canGrow(ferru, site));
		assertFalse(CropSpecies.AURELIA.canGrow(CropFakes.plant(CropSpecies.AURELIA, 3, 0, 0, 0), site));
		site.below.put(2, CropSite.AIR);
		assertFalse(CropSpecies.FERRU.canGrow(ferru, site));
		assertTrue(CropSpecies.FERRU.canGrow(CropFakes.plant(CropSpecies.FERRU, 2, 0, 0, 0), site));

		CropState cocoa = CropFakes.plant(CropSpecies.COCOA, 1, 0, 0, 0);
		cocoa.nutrients = 2;
		assertFalse(CropSpecies.COCOA.canGrow(cocoa, site));
		cocoa.nutrients = 3;
		assertTrue(CropSpecies.COCOA.canGrow(cocoa, site));
	}

	@Test
	void specialGainsAndChances() {
		CropFakes.Site site = new CropFakes.Site();
		CropState melon = CropFakes.plant(CropSpecies.MELON, 4, 0, 0, 0);
		assertEquals(CropCard.Drop.of("minecraft:melon"), CropSpecies.MELON.gain(melon, site, new CropFakes.Rolls(0)));
		assertEquals(CropCard.Drop.of("minecraft:melon_slice", 5),
				CropSpecies.MELON.gain(melon, site, new CropFakes.Rolls(1, 3)));

		CropState redwheat = CropFakes.plant(CropSpecies.REDWHEAT, 7, 0, 0, 0);
		assertEquals("minecraft:wheat", CropSpecies.REDWHEAT.gain(redwheat, site, new CropFakes.Rolls(0)).item());
		assertEquals("minecraft:redstone", CropSpecies.REDWHEAT.gain(redwheat, site, new CropFakes.Rolls(1)).item());
		site.powered = true;
		assertEquals("minecraft:redstone", CropSpecies.REDWHEAT.gain(redwheat, site, new CropFakes.Rolls()).item());
		assertTrue(CropSpecies.REDWHEAT.emitsRedstone(redwheat));
		assertEquals(7, CropSpecies.REDWHEAT.lightEmitted(redwheat));
		assertEquals(0, CropSpecies.REDWHEAT.lightEmitted(CropFakes.plant(CropSpecies.REDWHEAT, 6, 0, 0, 0)));

		CropState stickreed = CropFakes.plant(CropSpecies.STICKREED, 4, 0, 0, 0);
		assertEquals("good-old-times:sticky_resin", CropSpecies.STICKREED.gain(stickreed, site, null).item());
		assertEquals(1, CropSpecies.STICKREED.sizeAfterHarvest(stickreed, new CropFakes.Rolls(2)));
		assertEquals(3, CropSpecies.STICKREED.sizeAfterHarvest(stickreed, new CropFakes.Rolls(0)));
		assertEquals(CropCard.Drop.of("minecraft:sugar_cane", 2),
				CropSpecies.REED.gain(CropFakes.plant(CropSpecies.REED, 3, 0, 0, 0), site, null));

		assertNull(CropSpecies.COFFEE.gain(CropFakes.plant(CropSpecies.COFFEE, 4, 0, 0, 0), site, null));
		assertTrue(CropSpecies.COFFEE.canBeHarvested(CropFakes.plant(CropSpecies.COFFEE, 4, 0, 0, 0)));

		assertEquals(0.5F, CropSpecies.REDWHEAT.dropGainChance());
		assertEquals(2.0F, CropSpecies.NETHER_WART.dropGainChance());
		assertEquals(0.8F, CropSpecies.TERRA_WART.dropGainChance());
		assertEquals(CropSpecies.FERRU.tier(), CropSpecies.REDWHEAT.tier());
		assertEquals(0.36754596F, CropSpecies.FERRU.dropGainChance());
		assertEquals(1.0F, CropSpecies.WEED.dropGainChance());
	}

	@Test
	void plainBaseStatsGiveTheGameSeeds() {
		CropState wheat = CropFakes.plant(CropSpecies.WHEAT, 7, 1, 1, 1);
		assertEquals(CropCard.Drop.of("minecraft:wheat_seeds"), CropSpecies.WHEAT.seeds(wheat, null));
		CropState pumpkin = CropFakes.plant(CropSpecies.PUMPKIN, 4, 0, 1, 0);
		assertEquals(CropCard.Drop.of("minecraft:pumpkin_seeds", 3),
				CropSpecies.PUMPKIN.seeds(pumpkin, new CropFakes.Rolls(2)));
		CropState melon = CropFakes.plant(CropSpecies.MELON, 4, 1, 0, 0);
		assertEquals(CropCard.Drop.of("minecraft:melon_seeds", 1), CropSpecies.MELON.seeds(melon, new CropFakes.Rolls(0)));
		CropState bred = CropFakes.plant(CropSpecies.WHEAT, 7, 2, 1, 1);
		bred.scanLevel = 4;
		assertEquals(new CropCard.Drop(CropCard.SEED_BAG, 1, new CropCard.Seed(1, 2, 1, 1, 4)),
				CropSpecies.WHEAT.seeds(bred, null));
	}

	@Test
	void anUnknownIdAnswersTheWeed() {
		assertSame(CropSpecies.WEED, CropSpecies.byId(-1));
		assertSame(CropSpecies.WEED, CropSpecies.byId(CropSpecies.all().size()));
		assertSame(CropSpecies.WEED, new CropState().card());
		assertFalse(CropSpecies.exists(-1));
	}

	@Test
	void aLaterSpeciesTakesTheNextId() {
		int before = CropSpecies.all().size();
		CropCard extra = CropSpecies.register(new CropCard("Test", "test", 1, new int[] {0, 0, 0, 0, 0},
				new String[] {"Test"}, 2) {
			@Override
			public boolean canGrow(CropState crop, CropSite site) {
				return false;
			}

			@Override
			public boolean canBeHarvested(CropState crop) {
				return false;
			}

			@Override
			public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
				return null;
			}
		});
		assertEquals(before, extra.id());
		assertSame(extra, CropSpecies.byId(before));
		assertSame(CropSpecies.HOPS, CropSpecies.byId(19));
	}
}
