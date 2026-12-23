package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.factory.MoistenerRule.Product;
import com.goodoldtimes.forestry.factory.MoistenerRule.Recipe;
import com.goodoldtimes.forestry.factory.MoistenerRule.Stage;
import com.goodoldtimes.forestry.factory.MoistenerRule.Status;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The moistener, stepped tick by tick with no game; numbers stepped in jshell from MachineMoistener.update. */
class MoistenerRuleTest {
	private static final String WHEAT = "minecraft:wheat";
	private static final String MOULDY = "good-old-times:mouldy_wheat";
	private static final String DECAYING = "good-old-times:decaying_wheat";
	private static final String MULCH = "good-old-times:mulch";
	private static final String SEEDS = "minecraft:wheat_seeds";
	private static final String MYCELIUM = "minecraft:mycelium";
	private static final String STONE = "minecraft:stone";
	private static final String WATER_BUCKET = "minecraft:water_bucket";
	private static final String WATER_CAN = "good-old-times:forestry_can_water";
	private static final Recipe SEEDS_RECIPE = new Recipe(SEEDS, new Product(MYCELIUM, 1), 5000);

	/** Containers {@link LiquidContainers} does not list. */
	private static final String WATER_CELL = "test:water_cell";
	private static final String LAVA_CELL = "test:lava_cell";

	private static String fluidOf(String item) {
		return switch (item) {
			case null -> null;
			case WATER_BUCKET, WATER_CAN, WATER_CELL -> MoistenerRule.WATER;
			case "minecraft:lava_bucket", LAVA_CELL -> "minecraft:lava";
			default -> null;
		};
	}

	/** Twelve slots of plain items, 64 to the stack (buckets 1). */
	private static final class FakeHost implements MoistenerRule.Host {
		final String[] items = new String[MoistenerRule.SLOTS];
		final int[] counts = new int[MoistenerRule.SLOTS];
		Recipe seedsRecipe = SEEDS_RECIPE;
		int light = 4;

		void put(int slot, String item, int count) {
			items[slot] = count == 0 ? null : item;
			counts[slot] = count;
		}

		String show(int slot) {
			return items[slot] == null ? "-" : items[slot] + " x" + counts[slot];
		}

		@Override
		public String itemAt(int slot) {
			return items[slot];
		}

		@Override
		public int countAt(int slot) {
			return counts[slot];
		}

		@Override
		public int maxAt(int slot) {
			return WATER_BUCKET.equals(items[slot]) ? 1 : 64;
		}

		@Override
		public boolean stacks(int slot, int other) {
			return items[slot] != null && items[slot].equals(items[other]);
		}

		@Override
		public void add(int slot, String item, int count) {
			assertTrue(items[slot] == null || items[slot].equals(item) && counts[slot] + count <= maxAt(slot));
			put(slot, item, counts[slot] + count);
		}

		@Override
		public void remove(int slot, int count) {
			assertTrue(counts[slot] >= count);
			put(slot, items[slot], counts[slot] - count);
		}

		@Override
		public void move(int from, int to, int count) {
			String item = items[from];
			remove(from, count);
			add(to, item, count);
		}

		@Override
		public String fluidIn(int slot) {
			return fluidOf(items[slot]);
		}

		@Override
		public void emptyContainer(int slot) {
			if (items[slot].equals(WATER_BUCKET)) {
				put(slot, "minecraft:bucket", 1);
			} else {
				remove(slot, 1);
			}
		}

		@Override
		public Recipe recipe() {
			return SEEDS.equals(items[MoistenerRule.RESOURCE_SLOT]) ? seedsRecipe : null;
		}

		@Override
		public int light() {
			return light;
		}
	}

	private final FakeHost host = new FakeHost();
	private final MoistenerRule rule = new MoistenerRule(host);

	private void water(int units) {
		rule.tank().fill(MoistenerRule.WATER, units, true);
	}

	private void run(int ticks) {
		for (int i = 0; i < ticks; i++) {
			rule.update();
		}
	}

	@Test
	void stagesOfTheWheat() {
		assertEquals(Map.of(WHEAT, new Stage(300, 0, MOULDY), MOULDY, new Stage(600, 1, DECAYING),
				DECAYING, new Stage(900, 2, MULCH)), MoistenerRule.STAGES);
	}

	// MachineMoistener.update: one wheat in the stash until the mulch is back there.
	@Test
	void wheatRotsToMulchFasterInTheDark() {
		assertRots(11, 1805, 1800);
		assertRots(9, 1805, 1800);
		assertRots(8, 905, 900);
		assertRots(7, 905, 900);
		assertRots(6, 605, 600);
		assertRots(5, 605, 600);
		assertRots(4, 455, 450);
		assertRots(0, 455, 450);
	}

	private static void assertRots(int light, int ticks, int waterUsed) {
		FakeHost host = new FakeHost();
		MoistenerRule rule = new MoistenerRule(host);
		host.light = light;
		host.put(0, WHEAT, 1);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 64);
		rule.tank().fill(MoistenerRule.WATER, 10000, true);
		int passed = 0;
		while (!MULCH.equals(host.items[0])) {
			rule.update();
			passed++;
			assertTrue(passed <= ticks, "light " + light);
		}
		assertEquals(ticks, passed, "light " + light);
		assertEquals(10000 - waterUsed, rule.tank().amount(), "light " + light);
		assertEquals(3200, rule.productionTime(), "light " + light);
	}

	// MachineMoistener.update at speed 4 with 64 wheat and 2 seeds.
	@Test
	void resourceBecomesTheProduct() {
		water(10000);
		host.put(0, WHEAT, 64);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 2);
		run(1267);
		assertEquals("-", host.show(MoistenerRule.PRODUCT_SLOT));
		run(1);
		assertEquals(MYCELIUM + " x1", host.show(MoistenerRule.PRODUCT_SLOT));
		assertEquals(SEEDS + " x1", host.show(MoistenerRule.RESOURCE_SLOT));
		assertEquals(WHEAT + " x47", host.show(6));
		assertEquals(MOULDY + " x16", host.show(7));
		assertEquals(8750, rule.tank().amount());
		assertEquals(100, rule.burnTime());
		assertEquals(300, rule.totalTime());
		assertEquals(5000, rule.productionTime());
		run(1267);
		assertEquals(MYCELIUM + " x2", host.show(MoistenerRule.PRODUCT_SLOT));
		assertEquals("-", host.show(MoistenerRule.RESOURCE_SLOT));
		assertEquals(7500, rule.tank().amount());
		run(5);
		assertEquals(Status.NO_RECIPE, rule.status());
		assertEquals(7500, rule.tank().amount());
		assertEquals(200, rule.burnTime());
		assertEquals(0, rule.productionTime());
		assertEquals(0, rule.timePerItem());
	}

	// MachineMoistener.rotateReservoir and rotateWorkingSlot.
	@Test
	void reservoirTakesTheFreshestWheatAndGivesTheRestBack() {
		water(10000);
		host.put(0, DECAYING, 10);
		host.put(1, WHEAT, 40);
		host.put(2, WHEAT, 40);
		host.put(7, STONE, 3);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 2);
		run(1);
		assertEquals(Status.NO_RECIPE, rule.status());
		assertEquals(DECAYING + " x10", host.show(0));
		assertEquals("-", host.show(1));
		assertEquals(WHEAT + " x16", host.show(2));
		assertEquals(STONE + " x3", host.show(3));
		assertEquals(WHEAT + " x64", host.show(6));
		assertEquals("-", host.show(7));
		run(1);
		assertEquals(Status.OK, rule.status());
		assertEquals(WHEAT + " x1", host.show(MoistenerRule.WORKING_SLOT));
		assertEquals(300, rule.burnTime());
		assertEquals(10000, rule.tank().amount());
		run(78);
		assertEquals(WHEAT + " x62", host.show(6));
		assertEquals(MOULDY + " x1", host.show(7));
		assertEquals(292, rule.burnTime());
		assertEquals(4692, rule.productionTime());
		assertEquals(9923, rule.tank().amount());
	}

	@Test
	void workingSlotWaitsForRoomInTheReservoir() {
		for (int slot = 0; slot < 9; slot++) {
			host.put(slot, "test:" + slot, 64);
		}
		host.put(MoistenerRule.WORKING_SLOT, STONE, 1);
		run(10);
		assertEquals(STONE + " x1", host.show(MoistenerRule.WORKING_SLOT));
		host.put(8, STONE, 5);
		run(1);
		assertEquals("-", host.show(MoistenerRule.WORKING_SLOT));
		assertEquals(STONE + " x6", host.show(8));
	}

	@Test
	void brightLightStopsEverythingButTheContainer() {
		host.light = 12;
		host.put(0, WHEAT, 1);
		host.put(MoistenerRule.PRODUCT_SLOT, WATER_BUCKET, 1);
		run(5);
		assertEquals(Status.NOT_GLOOMY, rule.status());
		assertEquals(WHEAT + " x1", host.show(0));
		assertEquals(1000, rule.tank().amount());
		assertEquals("minecraft:bucket x1", host.show(MoistenerRule.PRODUCT_SLOT));
		host.light = 11;
		run(1);
		assertEquals(Status.NO_RECIPE, rule.status());
	}

	@Test
	void withoutWaterTheWorkWaitsAndTheWarningStays() {
		water(1);
		host.put(6, WHEAT, 1);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 1);
		run(10);
		assertEquals(296, rule.burnTime());
		assertEquals(Status.OK, rule.status());
		host.light = 15;
		run(1);
		host.light = 0;
		run(10);
		assertEquals(296, rule.burnTime());
		assertEquals(Status.NOT_GLOOMY, rule.status());
		water(1);
		run(1);
		assertEquals(292, rule.burnTime());
		assertEquals(Status.OK, rule.status());
	}

	@Test
	void containersAreUsedOnlyWhenTheyFitWhole() {
		host.put(MoistenerRule.PRODUCT_SLOT, WATER_CAN, 3);
		water(8001);
		run(3);
		assertEquals(WATER_CAN + " x2", host.show(MoistenerRule.PRODUCT_SLOT));
		assertEquals(9001, rule.tank().amount());
		host.put(MoistenerRule.PRODUCT_SLOT, "minecraft:lava_bucket", 1);
		rule.tank().setAmount(0);
		run(1);
		assertEquals(0, rule.tank().amount());
	}

	@Test
	void productWaitsForRoom() {
		water(100);
		host.put(MoistenerRule.PRODUCT_SLOT, MYCELIUM, 64);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 5);
		rule.restore(300, 300, 4, 5000, SEEDS_RECIPE.product(), null, Status.OK);
		run(20);
		assertEquals(SEEDS_RECIPE.product(), rule.pendingProduct());
		assertEquals(SEEDS + " x4", host.show(MoistenerRule.RESOURCE_SLOT));
		assertEquals(99, rule.tank().amount());
		assertEquals(296, rule.burnTime());
		host.put(MoistenerRule.PRODUCT_SLOT, MYCELIUM, 63);
		run(1);
		assertNull(rule.pendingProduct());
		assertEquals(MYCELIUM + " x64", host.show(MoistenerRule.PRODUCT_SLOT));
		assertEquals(99, rule.tank().amount());
	}

	@Test
	void changedRecipeStartsOver() {
		water(100);
		host.put(6, WHEAT, 1);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 1);
		run(11);
		assertEquals(4960, rule.productionTime());
		host.seedsRecipe = new Recipe(SEEDS, new Product(MYCELIUM, 2), 700);
		rule.lookUpRecipe();
		assertEquals(700, rule.productionTime());
		assertEquals(700, rule.timePerItem());
		assertEquals(new Product(MYCELIUM, 2), rule.currentProduct());
		host.put(MoistenerRule.RESOURCE_SLOT, STONE, 1);
		rule.lookUpRecipe();
		assertEquals(0, rule.timePerItem());
		assertNull(rule.currentProduct());
		assertEquals(Status.NO_RECIPE, rule.status());
	}

	@Test
	void loadingKeepsTheProgressOfTheSameRecipe() {
		water(100);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 1);
		rule.restore(200, 300, 1234, 5000, SEEDS_RECIPE.product(), null, Status.NOT_GLOOMY);
		assertEquals(200, rule.burnTime());
		assertEquals(300, rule.totalTime());
		assertEquals(1234, rule.productionTime());
		assertEquals(5000, rule.timePerItem());
		assertEquals(SEEDS_RECIPE.product(), rule.currentProduct());
		assertEquals(Status.NOT_GLOOMY, rule.status());
		run(1);
		assertEquals(1230, rule.productionTime());
		assertEquals(196, rule.burnTime());
		assertEquals(Status.OK, rule.status());
	}

	@Test
	void loadingAnotherRecipeStartsOver() {
		water(100);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 1);
		rule.restore(200, 300, 1234, 20000, new Product(STONE, 1), null, Status.OK);
		run(1);
		assertEquals(4996, rule.productionTime());
		rule.restore(200, 300, 1234, 5000, SEEDS_RECIPE.product(), null, Status.OK);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 0);
		run(1);
		assertEquals(0, rule.productionTime());
		assertNull(rule.currentProduct());
	}

	@Test
	void workNeverUsesEnergy() {
		water(100);
		host.put(6, WHEAT, 1);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 1);
		run(5);
		assertTrue(rule.burnTime() > 0);
		assertFalse(rule.work());
	}

	@Test
	void anyLiquidInTheTankMoistens() {
		assertEquals(10000, rule.tank().fill("minecraft:lava", 12000, true));
		host.put(6, WHEAT, 1);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 1);
		host.put(MoistenerRule.PRODUCT_SLOT, WATER_CAN, 1);
		run(11);
		assertEquals(9990, rule.tank().amount());
		assertEquals(260, rule.burnTime());
		assertEquals("minecraft:lava", rule.tank().fluid());
		assertEquals(WATER_CAN + " x1", host.show(MoistenerRule.PRODUCT_SLOT));
	}

	@Test
	void aContainerOutsideTheTablePoursOnlyWater() {
		assertNull(LiquidContainers.byFilled(WATER_CELL));
		host.put(MoistenerRule.PRODUCT_SLOT, LAVA_CELL, 1);
		run(1);
		assertEquals(0, rule.tank().amount());
		assertEquals(LAVA_CELL + " x1", host.show(MoistenerRule.PRODUCT_SLOT));
		host.put(MoistenerRule.PRODUCT_SLOT, WATER_CELL, 2);
		run(1);
		assertEquals(1000, rule.tank().amount());
		assertEquals(MoistenerRule.WATER, rule.tank().fluid());
		assertEquals(WATER_CELL + " x1", host.show(MoistenerRule.PRODUCT_SLOT));
	}

	// MachineMoistener.addItem.
	@Test
	void pipesPutEachItemInItsSlot() {
		assertInsertsOnlyAt(MoistenerRule.PRODUCT_SLOT, WATER_CAN, true);
		assertInsertsOnlyAt(MoistenerRule.PRODUCT_SLOT, WATER_CAN, false);
		assertInsertsOnlyAt(MoistenerRule.PRODUCT_SLOT, WATER_CELL, true);
		assertInsertsOnlyAt(MoistenerRule.PRODUCT_SLOT, WATER_CELL, false);
		assertInsertsOnlyAt(MoistenerRule.RESOURCE_SLOT, LAVA_CELL, true);
		assertInsertsOnlyAt(MoistenerRule.RESOURCE_SLOT, WHEAT, true);
		assertInsertsOnlyAt(5, WHEAT, false);
		host.put(MoistenerRule.PRODUCT_SLOT, MYCELIUM, 1);
		assertInsertsOnlyAt(-1, WATER_CAN, false);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 64);
		assertInsertsOnlyAt(-1, SEEDS, true);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 63);
		assertInsertsOnlyAt(MoistenerRule.RESOURCE_SLOT, SEEDS, true);
	}

	// MachineMoistener.addItem: a new stack needs more than two empty stash slots.
	@Test
	void sidePipesLeaveTwoStashSlotsEmpty() {
		host.put(0, WHEAT, 64);
		host.put(1, WHEAT, 63);
		host.put(2, STONE, 64);
		assertInsertsOnlyAt(1, WHEAT, false);
		assertInsertsOnlyAt(5, STONE, false);
		host.put(5, STONE, 64);
		assertInsertsOnlyAt(-1, STONE, false);
		assertInsertsOnlyAt(1, WHEAT, false);
	}

	private void assertInsertsOnlyAt(int expected, String item, boolean vertical) {
		for (int slot = 0; slot < MoistenerRule.SLOTS; slot++) {
			assertEquals(slot == expected, rule.canInsert(slot, item, fluidOf(item), vertical), item + " at " + slot);
		}
	}

	// MachineMoistener.extractItem.
	@Test
	void pipesTakeTheProductThenFinishedStashItems() {
		host.put(0, WHEAT, 1);
		host.put(1, MULCH, 1);
		host.put(6, MULCH, 1);
		host.put(MoistenerRule.WORKING_SLOT, WHEAT, 1);
		host.put(MoistenerRule.PRODUCT_SLOT, MYCELIUM, 1);
		host.put(MoistenerRule.RESOURCE_SLOT, SEEDS, 1);
		assertExtractsOnlyFrom(MoistenerRule.PRODUCT_SLOT);
		host.put(MoistenerRule.PRODUCT_SLOT, MYCELIUM, 0);
		assertExtractsOnlyFrom(1);
	}

	private void assertExtractsOnlyFrom(int expected) {
		for (int slot = 0; slot < MoistenerRule.SLOTS; slot++) {
			assertEquals(slot == expected, rule.canExtract(slot), "slot " + slot);
		}
	}
}
