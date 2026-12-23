package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.factory.CarpenterRule.Product;
import com.goodoldtimes.forestry.factory.CarpenterRule.Recipe;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The carpenter, stepped with no game; numbers stepped in jshell from MachineCarpenter.update and doWork. */
class CarpenterRuleTest {
	private static final String LOG = "minecraft:oak_log";
	private static final String STICK = "good-old-times:impregnated_stick";
	private static final String WATER = "minecraft:water";
	private static final String WATER_BUCKET = "minecraft:water_bucket";
	private static final String WATER_CAN = "good-old-times:forestry_can_water";
	/** Containers {@link LiquidContainers} does not list. */
	private static final String WATER_CELL = "test:water_cell";
	private static final String LAVA_CELL = "test:lava_cell";
	private static final String CARTON = "test:carton";
	private static final Recipe STICKS = new Recipe(new Product(STICK, 2), 10, WATER, 250, null);
	private static final Recipe BOXED = new Recipe(new Product("test:kit", 1), 10, null, 0, CARTON);

	/** Eleven slots; the recipe matches a log in slots 0 and 3 and nothing else in the grid. */
	private static final class FakeHost implements CarpenterRule.Host {
		final String[] items = new String[CarpenterRule.SLOTS];
		final int[] counts = new int[CarpenterRule.SLOTS];
		final List<Integer> pulls = new ArrayList<>();
		Recipe recipe = STICKS;
		int neighbourLogs;

		void put(int slot, String item, int count) {
			items[slot] = count == 0 ? null : item;
			counts[slot] = count;
		}

		void logs(int upper, int lower) {
			put(0, LOG, upper);
			put(3, LOG, lower);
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
		public String fluidIn(int slot) {
			return switch (items[slot]) {
				case null -> null;
				case WATER_BUCKET, WATER_CAN, WATER_CELL -> WATER;
				case "minecraft:lava_bucket", LAVA_CELL -> "minecraft:lava";
				default -> null;
			};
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
			boolean grid = LOG.equals(items[0]) && LOG.equals(items[3]);
			boolean box = recipe.box() == null || recipe.box().equals(items[CarpenterRule.BOX_SLOT]);
			return grid && box ? recipe : null;
		}

		@Override
		public boolean isRecipeFluid(String fluid) {
			return WATER.equals(fluid);
		}

		@Override
		public void pullFromNeighbours(int slot) {
			pulls.add(slot);
			if (neighbourLogs > 0) {
				neighbourLogs--;
				add(slot, items[slot], 1);
			}
		}
	}

	private final FakeHost host = new FakeHost();
	private final CarpenterRule rule = new CarpenterRule(host);

	private void water(int units) {
		rule.tank().fill(WATER, units, true);
	}

	/** Runs the work step and counts the times it used energy. */
	private int work(int steps) {
		int paid = 0;
		for (int i = 0; i < steps; i++) {
			if (rule.work()) {
				paid++;
			}
		}
		return paid;
	}

	@Test
	void craftsAndKeepsTheTemplate() {
		water(1000);
		host.logs(3, 3);
		assertEquals(10, work(10));
		assertEquals("-", host.show(CarpenterRule.PRODUCT_SLOT));
		assertEquals(1, rule.craftTime());
		assertEquals(10, rule.totalTime());
		assertEquals(STICKS.product(), rule.currentProduct());
		assertEquals(1000, rule.tank().amount());
		assertEquals(1, work(1));
		assertEquals(STICK + " x2", host.show(CarpenterRule.PRODUCT_SLOT));
		assertEquals(LOG + " x2", host.show(0));
		assertEquals(LOG + " x2", host.show(3));
		assertEquals(750, rule.tank().amount());
		assertEquals(0, rule.totalTime());
		assertNull(rule.currentProduct());
		assertEquals(11, work(100));
		assertEquals(STICK + " x4", host.show(CarpenterRule.PRODUCT_SLOT));
		assertEquals(LOG + " x1", host.show(0));
		assertEquals(LOG + " x1", host.show(3));
		assertEquals(500, rule.tank().amount());
	}

	@Test
	void armedCraftUsesTheLastItemsOnce() {
		water(1000);
		host.logs(1, 2);
		assertEquals(0, work(20));
		rule.armOneCraft();
		assertTrue(rule.armed());
		assertEquals(1, work(1));
		assertFalse(rule.armed());
		assertEquals(10, work(30));
		assertEquals("-", host.show(0));
		assertEquals(LOG + " x1", host.show(3));
		assertEquals(STICK + " x2", host.show(CarpenterRule.PRODUCT_SLOT));
		assertEquals(750, rule.tank().amount());
	}

	@Test
	void armingNeedsARecipe() {
		host.put(0, LOG, 1);
		rule.armOneCraft();
		assertFalse(rule.armed());
	}

	@Test
	void lastStepIsPaidOnlyWhenTheProductGoesIn() {
		water(1000);
		host.logs(5, 5);
		host.put(CarpenterRule.PRODUCT_SLOT, STICK, 63);
		assertEquals(10, work(30));
		assertEquals(STICKS.product(), rule.pendingProduct());
		assertEquals(LOG + " x4", host.show(0));
		assertEquals(750, rule.tank().amount());
		host.put(CarpenterRule.PRODUCT_SLOT, STICK, 62);
		assertTrue(rule.work());
		assertNull(rule.pendingProduct());
		assertEquals(STICK + " x64", host.show(CarpenterRule.PRODUCT_SLOT));
	}

	@Test
	void changedGridCancelsWithoutUsingAnything() {
		water(1000);
		host.logs(5, 5);
		work(4);
		host.put(3, LOG, 0);
		assertFalse(rule.work());
		assertEquals(0, rule.craftTime());
		assertEquals(0, rule.totalTime());
		assertNull(rule.currentProduct());
		assertNull(rule.pendingProduct());
		assertEquals(LOG + " x5", host.show(0));
		assertEquals(1000, rule.tank().amount());
	}

	@Test
	void anotherProductCancels() {
		water(1000);
		host.logs(5, 5);
		work(4);
		host.recipe = new Recipe(new Product(STICK, 3), 10, WATER, 250, null);
		assertFalse(rule.work());
		assertEquals(0, rule.craftTime());
	}

	@Test
	void needsTheUnitsOfTheRecipeInAnyLiquid() {
		host.logs(5, 5);
		water(249);
		assertEquals(0, work(5));
		water(1);
		assertEquals(1, work(1));
		rule.restore(0, 0, null, null);
		rule.tank().setAmount(0);
		rule.tank().fill("minecraft:lava", 250, true);
		assertEquals(11, work(11));
		assertEquals(0, rule.tank().amount());
	}

	@Test
	void boxIsUsedWithTheCraft() {
		host.recipe = BOXED;
		host.logs(3, 3);
		assertEquals(0, work(5));
		host.put(CarpenterRule.BOX_SLOT, CARTON, 2);
		assertEquals(11, work(11));
		assertEquals(CARTON + " x1", host.show(CarpenterRule.BOX_SLOT));
		assertEquals(11, work(11));
		assertEquals("-", host.show(CarpenterRule.BOX_SLOT));
		assertEquals("test:kit x2", host.show(CarpenterRule.PRODUCT_SLOT));
	}

	// MachineCarpenter.update: its throttle pulls at updates 10, 71, 132 and 193.
	@Test
	void singleGridItemsPullFromTheNeighboursEvery61Ticks() {
		host.neighbourLogs = 64;
		host.logs(1, 2);
		List<Integer> ticks = new ArrayList<>();
		for (int tick = 1; tick <= 200; tick++) {
			rule.update();
			if (!host.pulls.isEmpty()) {
				assertEquals(List.of(0), host.pulls);
				host.pulls.clear();
				host.put(0, LOG, 1);
				ticks.add(tick);
			}
		}
		assertEquals(List.of(10, 71, 132, 193), ticks);
		assertEquals(60, host.neighbourLogs);
	}

	@Test
	void containersOfRecipeLiquidsFillTheTank() {
		host.put(CarpenterRule.BOX_SLOT, WATER_CAN, 3);
		water(8500);
		rule.update();
		rule.update();
		assertEquals(9500, rule.tank().amount());
		assertEquals(WATER_CAN + " x2", host.show(CarpenterRule.BOX_SLOT));
		rule.tank().setAmount(0);
		host.put(CarpenterRule.BOX_SLOT, "minecraft:lava_bucket", 1);
		rule.update();
		assertEquals(0, rule.tank().amount());
		host.put(CarpenterRule.BOX_SLOT, WATER_BUCKET, 1);
		rule.update();
		assertEquals(1000, rule.tank().amount());
		assertEquals("minecraft:bucket x1", host.show(CarpenterRule.BOX_SLOT));
	}

	@Test
	void aContainerOutsideTheTablePoursOnlyARecipeLiquid() {
		assertNull(LiquidContainers.byFilled(WATER_CELL));
		host.put(CarpenterRule.BOX_SLOT, LAVA_CELL, 1);
		rule.update();
		assertEquals(0, rule.tank().amount());
		assertEquals(LAVA_CELL + " x1", host.show(CarpenterRule.BOX_SLOT));
		host.put(CarpenterRule.BOX_SLOT, WATER_CELL, 2);
		rule.update();
		assertEquals(1000, rule.tank().amount());
		assertEquals(WATER, rule.tank().fluid());
		assertEquals(WATER_CELL + " x1", host.show(CarpenterRule.BOX_SLOT));
	}

	// MachineCarpenter.addItemToCraftMatrix: the first stack with room, or the last one smaller than it.
	@Test
	void sidePipesOnlyTopUpTheGrid() {
		assertInsertsOnlyAt(-1, LOG, false);
		for (int slot = 0; slot < 4; slot++) {
			host.put(slot, LOG, new int[] {5, 3, 4, 5}[slot]);
		}
		assertInsertsOnlyAt(2, LOG, false);
		assertInsertsOnlyAt(-1, STICK, false);
		for (int slot = 0; slot < 4; slot++) {
			host.put(slot, LOG, new int[] {64, 6, 0, 6}[slot]);
		}
		assertInsertsOnlyAt(1, LOG, false);
	}

	@Test
	void topAndBottomPipesFillTheBoxSlot() {
		assertInsertsOnlyAt(CarpenterRule.BOX_SLOT, LOG, true);
		host.put(CarpenterRule.BOX_SLOT, CARTON, 63);
		assertInsertsOnlyAt(CarpenterRule.BOX_SLOT, CARTON, true);
		assertInsertsOnlyAt(-1, LOG, true);
		host.put(CarpenterRule.BOX_SLOT, CARTON, 64);
		assertInsertsOnlyAt(-1, CARTON, true);
	}

	private void assertInsertsOnlyAt(int expected, String item, boolean vertical) {
		for (int slot = 0; slot < CarpenterRule.SLOTS; slot++) {
			assertEquals(slot == expected, rule.canInsert(slot, item, vertical), item + " at " + slot);
		}
	}

	@Test
	void pipesTakeOnlyTheProduct() {
		for (int slot = 0; slot < CarpenterRule.SLOTS; slot++) {
			assertEquals(slot == 10, rule.canExtract(slot));
		}
	}

	@Test
	void loadingGoesOnWithTheCraft() {
		water(1000);
		host.logs(3, 3);
		rule.restore(4, 10, STICKS.product(), null);
		assertEquals(4, rule.craftTime());
		assertEquals(10, rule.totalTime());
		assertEquals(4, work(4));
		assertEquals(STICK + " x2", host.show(CarpenterRule.PRODUCT_SLOT));
		rule.restore(0, 0, null, new Product(STICK, 2));
		assertTrue(rule.work());
		assertEquals(STICK + " x4", host.show(CarpenterRule.PRODUCT_SLOT));
	}
}
