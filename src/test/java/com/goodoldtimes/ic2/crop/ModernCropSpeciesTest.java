package com.goodoldtimes.ic2.crop;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The table "Espécies modernas" of docs/modpack/industrialcraft-2-plantacoes.md, row by row. */
class ModernCropSpeciesTest {
	/**
	 * One row: id, name, tier, stats, attributes, largest size, light needed to grow (0 = none),
	 * growth time per size, first harvest size, the item given and how many at the largest size, size
	 * after harvest.
	 */
	private record Row(int id, String name, int tier, int[] stats, String[] attributes, int maxSize, int light,
			int growthTime, int harvestFrom, String gives, int countAtLargest, int sizeAfter) {
	}

	private static final List<Row> TABLE = List.of(
			new Row(20, "Carrot", 2, new int[] {0, 4, 0, 0, 2}, new String[] {"Orange", "Food", "Carrot"}, 3, 9,
					400, 3, "minecraft:carrot", 1, 1),
			new Row(21, "Potato", 2, new int[] {0, 4, 0, 0, 2}, new String[] {"Yellow", "Food", "Potato"}, 4, 9,
					400, 4, "minecraft:potato", 1, 1),
			new Row(22, "Beetroot", 1, new int[] {0, 4, 0, 1, 2}, new String[] {"Red", "Food", "Beetroot"}, 4, 9,
					200, 4, "minecraft:beetroot", 1, 1),
			new Row(23, "Sweet Berry", 3, new int[] {0, 3, 3, 2, 0}, new String[] {"Red", "Food", "Berry", "Thorn"}, 4,
					9, 600, 3, "minecraft:sweet_berries", 2, 2),
			new Row(24, "Glow Berry", 4, new int[] {1, 3, 0, 3, 0}, new String[] {"Yellow", "Food", "Berry", "Light"},
					3, 0, 800, 3, "minecraft:glow_berries", 1, 2),
			new Row(25, "Bamboo", 2, new int[] {0, 0, 2, 0, 3}, new String[] {"Green", "Reed", "Stem"}, 3, 0,
					200, 2, "minecraft:bamboo", 2, 1),
			new Row(26, "Torchflower", 5, new int[] {0, 0, 0, 5, 1},
					new String[] {"Orange", "Flower", "Light", "Ancient"}, 3, 9, 1000, 3, "minecraft:torchflower", 1, 1),
			new Row(27, "Pitcher Plant", 6, new int[] {1, 0, 1, 4, 0},
					new String[] {"Cyan", "Flower", "Stem", "Ancient"}, 5, 9, 1200, 5, "minecraft:pitcher_plant", 1, 2));

	@Test
	void theEightModernSpeciesMatchTheSpecTable() {
		List<CropCard> all = CropSpecies.all();
		assertTrue(all.size() >= 28, "species registered: " + all.size());
		CropFakes.Site site = new CropFakes.Site();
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
				CropState growing = CropFakes.plant(card, size, 0, 0, 0);
				assertEquals(row.growthTime(), card.growthDuration(growing), row.name() + " size " + size);
				site.light = 15;
				assertTrue(card.canGrow(growing, site), row.name() + " grows from " + size);
				site.light = row.light() - 1;
				assertEquals(row.light() == 0, card.canGrow(growing, site), row.name() + " in light " + site.light);
			}
			site.light = 15;
			assertFalse(card.canGrow(CropFakes.plant(card, row.maxSize(), 0, 0, 0), site), row.name() + " stops");
			for (int size = 1; size <= row.maxSize(); size++) {
				CropState plant = CropFakes.plant(card, size, 0, 0, 0);
				assertEquals(size >= row.harvestFrom(), card.canBeHarvested(plant), row.name() + " ripe at " + size);
			}
			CropState ripe = CropFakes.plant(card, row.maxSize(), 0, 0, 0);
			CropCard.Drop drop = card.gain(ripe, site, new CropFakes.Rolls(1));
			assertEquals(CropCard.Drop.of(row.gives(), row.countAtLargest()), drop, row.name());
			assertEquals(row.sizeAfter(), card.sizeAfterHarvest(ripe, new CropFakes.Rolls()), row.name());
		}
	}

	@Test
	void theModernSpeciesComeRightAfterTheOriginals() {
		assertSame(CropSpecies.HOPS, CropSpecies.byId(19));
		assertSame(ModernCropSpecies.CARROT, CropSpecies.byId(20));
		assertSame(ModernCropSpecies.PITCHER_PLANT, CropSpecies.byId(27));
	}

	@Test
	void onePotatoInFiftyIsPoisonous() {
		CropState ripe = CropFakes.plant(ModernCropSpecies.POTATO, 4, 0, 0, 0);
		assertEquals(CropCard.Drop.of("minecraft:poisonous_potato"),
				ModernCropSpecies.POTATO.gain(ripe, new CropFakes.Site(), new CropFakes.Rolls(0)));
		assertEquals(CropCard.Drop.of("minecraft:potato"),
				ModernCropSpecies.POTATO.gain(ripe, new CropFakes.Site(), new CropFakes.Rolls(49)));
	}

	@Test
	void sweetBerryGivesOneAtSizeThreeAndTwoAtSizeFour() {
		CropCard berry = ModernCropSpecies.SWEET_BERRY;
		assertEquals(CropCard.Drop.of("minecraft:sweet_berries", 1),
				berry.gain(CropFakes.plant(berry, 3, 0, 0, 0), new CropFakes.Site(), new CropFakes.Rolls()));
		assertEquals(CropCard.Drop.of("minecraft:sweet_berries", 2),
				berry.gain(CropFakes.plant(berry, 4, 0, 0, 0), new CropFakes.Site(), new CropFakes.Rolls()));
	}

	@Test
	void sweetBerryPricksFromSizeTwoAndIsNeverTrampled() {
		CropCard berry = ModernCropSpecies.SWEET_BERRY;
		CropFakes.Walker runner = new CropFakes.Walker();
		runner.sprinting = true;
		runner.falling = true;
		assertFalse(berry.collide(CropFakes.plant(berry, 1, 0, 0, 0), runner, new CropFakes.Rolls()));
		assertEquals(0.0F, runner.hurt);
		assertFalse(ModernCropSpecies.pricks(CropFakes.plant(berry, 1, 0, 0, 0)));
		for (int size = 2; size <= 4; size++) {
			CropFakes.Walker walker = new CropFakes.Walker();
			walker.sprinting = true;
			CropState plant = CropFakes.plant(berry, size, 0, 0, 0);
			assertFalse(berry.collide(plant, walker, new CropFakes.Rolls()), "size " + size);
			assertEquals(1.0F, walker.hurt, "size " + size);
			assertTrue(ModernCropSpecies.pricks(plant));
		}
		CropFakes.Walker item = new CropFakes.Walker();
		item.living = false;
		berry.collide(CropFakes.plant(berry, 4, 0, 0, 0), item, new CropFakes.Rolls());
		assertEquals(0.0F, item.hurt);
		assertFalse(ModernCropSpecies.pricks(CropFakes.plant(CropSpecies.WHEAT, 4, 0, 0, 0)));
	}

	@Test
	void glowBerryLightsOnlyAtFullSize() {
		CropCard glow = ModernCropSpecies.GLOW_BERRY;
		assertEquals(0, glow.lightEmitted(CropFakes.plant(glow, 1, 0, 0, 0)));
		assertEquals(0, glow.lightEmitted(CropFakes.plant(glow, 2, 0, 0, 0)));
		assertEquals(14, glow.lightEmitted(CropFakes.plant(glow, 3, 0, 0, 0)));
		CropFakes.Site dark = new CropFakes.Site();
		dark.light = 0;
		assertTrue(glow.canGrow(CropFakes.plant(glow, 1, 0, 0, 0), dark));
	}

	@Test
	void bambooGivesOnePerSizeAboveOne() {
		CropCard bamboo = ModernCropSpecies.BAMBOO;
		assertEquals(CropCard.Drop.of("minecraft:bamboo", 1),
				bamboo.gain(CropFakes.plant(bamboo, 2, 0, 0, 0), new CropFakes.Site(), new CropFakes.Rolls()));
	}

	@Test
	void sharedAttributesLetThemCrossWithTheirRelatives() {
		assertTrue(CrossingRule.ratio(ModernCropSpecies.CARROT, CropSpecies.WHEAT) > 0);
		assertTrue(CrossingRule.ratio(ModernCropSpecies.BAMBOO, CropSpecies.REED) > 0);
		assertTrue(CrossingRule.ratio(ModernCropSpecies.TORCHFLOWER, CropSpecies.ROSE) > 0);
	}
}
