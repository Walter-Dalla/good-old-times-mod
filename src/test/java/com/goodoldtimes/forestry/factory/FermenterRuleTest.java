package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The fermenter, stepped with no game; numbers stepped in jshell from MachineFermenter.doWork. */
class FermenterRuleTest {
	private static final String WATER = "minecraft:water";
	private static final String JUICE = "good-old-times:apple_juice";
	private static final String BIOMASS = "good-old-times:biomass";
	private static final String SAPLING = "minecraft:oak_sapling";
	private static final String WHEAT = "minecraft:wheat";
	private static final String FERTILIZER = "good-old-times:forestry_fertilizer";
	private static final String COMPOST = "good-old-times:compost";
	private static final String MULCH = "good-old-times:mulch";
	private static final String BUCKET = "minecraft:bucket";
	private static final String CAN = "good-old-times:forestry_can";
	private static final String BIOMASS_CAN = "good-old-times:forestry_can_biomass";
	/** Containers {@link LiquidContainers} does not list. */
	private static final String WATER_CELL = "test:water_cell";
	private static final String LAVA_CELL = "test:lava_cell";
	private static final Map<String, String> FILLED = Map.of(
			WATER_CELL, WATER, LAVA_CELL, "minecraft:lava",
			"minecraft:water_bucket", WATER, "minecraft:lava_bucket", "minecraft:lava",
			BIOMASS_CAN, BIOMASS);
	private static final Map<String, Integer> VALUES = Map.of(SAPLING, 800, WHEAT, 100);
	private static final Map<String, Float> MODIFIERS = Map.of(WATER, 1.0F, JUICE, 1.5F);

	/** Slots as plain arrays; buckets pour and leave a bucket, cans take the product. */
	static final class FakeHost implements FermenterRule.Host {
		final String[] items = new String[FermenterRule.SLOTS];
		final int[] counts = new int[FermenterRule.SLOTS];

		void put(int slot, String item, int count) {
			items[slot] = item;
			counts[slot] = count;
		}

		@Override
		public String itemAt(int slot) {
			return items[slot];
		}

		@Override
		public void remove(int slot, int count) {
			counts[slot] -= count;
			if (counts[slot] <= 0) {
				put(slot, null, 0);
			}
		}

		@Override
		public String fluidIn(int slot) {
			return items[slot] == null ? null : FILLED.get(items[slot]);
		}

		@Override
		public boolean isEmptyContainer(String item) {
			return item.equals(BUCKET) || item.equals(CAN);
		}

		@Override
		public void pour(int slot, Tank tank) {
			String fluid = FILLED.get(items[slot]);
			if (tank.fill(fluid, 1000, false) >= 1000) {
				tank.fill(fluid, 1000, true);
				put(slot, BUCKET, 1);
			}
		}

		@Override
		public void bottle(int from, int to, Tank tank) {
			if (CAN.equals(items[from]) && BIOMASS.equals(tank.fluid()) && tank.amount() >= 1000) {
				tank.setAmount(tank.amount() - 1000);
				remove(from, 1);
				put(to, BIOMASS_CAN, counts[to] + 1);
			}
		}

		@Override
		public FermenterRule.Recipe findRecipe(String fluid) {
			Integer value = VALUES.get(items[FermenterRule.SLOT_RESOURCE]);
			Float modifier = MODIFIERS.get(fluid);
			return value == null || modifier == null
					? null : new FermenterRule.Recipe(value, modifier, BIOMASS);
		}

		@Override
		public boolean isResource(String item) {
			return VALUES.containsKey(item);
		}

		@Override
		public boolean isRecipeFluid(String fluid) {
			return MODIFIERS.containsKey(fluid);
		}
	}

	private final FakeHost host = new FakeHost();
	private final FermenterRule rule = new FermenterRule(host);

	private int runUntilIdle() {
		int steps = 0;
		while (rule.work()) {
			steps++;
		}
		return steps;
	}

	private void load(String resource, int resources, String fuel, int fuels, String fluid, int units) {
		host.put(FermenterRule.SLOT_RESOURCE, resource, resources);
		host.put(FermenterRule.SLOT_FUEL, fuel, fuels);
		rule.resourceTank().fill(fluid, units, true);
	}

	private void assertBatch(int steps, int resourceLeft, int product, int burnLeft) {
		assertEquals(steps, runUntilIdle());
		assertEquals(resourceLeft, rule.resourceTank().amount());
		assertEquals(product, rule.productTank().amount());
		assertEquals(BIOMASS, rule.productTank().fluid());
		assertEquals(burnLeft, rule.fuelBurnTime());
		assertEquals(0, rule.fermentationTime());
		assertNull(host.items[FermenterRule.SLOT_RESOURCE]);
		assertNull(host.items[FermenterRule.SLOT_FUEL]);
	}

	@Test
	void theNumbersOfTheMachine() {
		assertEquals(5, FermenterRule.MIN_MJ);
		assertEquals(80, FermenterRule.MAX_MJ);
		assertEquals(80, FermenterRule.ACTIVATION_MJ);
		assertEquals(500, FermenterRule.CAPACITY_MJ);
		assertEquals(10000, rule.resourceTank().capacity());
		assertEquals(10000, rule.productTank().capacity());
		assertEquals(Map.of(
				FERTILIZER, new FermenterRule.Fuel(56, 200),
				COMPOST, new FermenterRule.Fuel(48, 250),
				MULCH, new FermenterRule.Fuel(48, 250)), FermenterRule.FUELS);
	}

	@Test
	void saplingInWaterWithFertilizer() {
		load(SAPLING, 1, FERTILIZER, 1, WATER, 10000);
		assertBatch(17, 9160, 840, 185);
	}

	@Test
	void saplingInJuiceWithFertilizer() {
		load(SAPLING, 1, FERTILIZER, 1, JUICE, 10000);
		assertBatch(17, 9160, 1260, 185);
	}

	@Test
	void saplingInWaterWithCompost() {
		load(SAPLING, 1, COMPOST, 1, WATER, 10000);
		assertBatch(19, 9184, 816, 233);
	}

	@Test
	void saplingInJuiceWithMulch() {
		load(SAPLING, 1, MULCH, 1, JUICE, 10000);
		assertBatch(19, 9184, 1224, 233);
	}

	@Test
	void wheatInWaterWithFertilizer() {
		load(WHEAT, 1, FERTILIZER, 1, WATER, 10000);
		assertBatch(4, 9888, 112, 198);
	}

	@Test
	void theFirstStepsTakeTheResourceThenTheFuel() {
		load(SAPLING, 2, FERTILIZER, 2, WATER, 1000);
		assertTrue(rule.work());
		assertEquals(800, rule.fermentationTime());
		assertEquals(800, rule.fermentationTotalTime());
		assertEquals(1, host.counts[FermenterRule.SLOT_RESOURCE]);
		assertEquals(2, host.counts[FermenterRule.SLOT_FUEL]);
		assertTrue(rule.work());
		assertEquals(200, rule.fuelBurnTime());
		assertEquals(200, rule.fuelTotalTime());
		assertEquals(56, rule.fuelCurrentFerment());
		assertEquals(1, host.counts[FermenterRule.SLOT_FUEL]);
		assertEquals(0, rule.productTank().amount());
		assertTrue(rule.work());
		assertEquals(199, rule.fuelBurnTime());
		assertEquals(744, rule.fermentationTime());
		assertEquals(944, rule.resourceTank().amount());
		assertEquals(56, rule.productTank().amount());
	}

	@Test
	void withoutFuelTheBatchWaits() {
		load(SAPLING, 1, WHEAT, 1, WATER, 10000);
		assertEquals(1, runUntilIdle());
		assertEquals(800, rule.fermentationTime());
		assertEquals(0, rule.fuelBurnTime());
		assertEquals(0, rule.fuelCurrentFerment());
		assertEquals(1, host.counts[FermenterRule.SLOT_FUEL]);
	}

	@Test
	void withoutARecipeNothingIsUsed() {
		assertFalse(rule.work());
		load(SAPLING, 1, FERTILIZER, 1, "minecraft:lava", 1000);
		assertFalse(rule.work());
		assertEquals(1, host.counts[FermenterRule.SLOT_RESOURCE]);
		rule.resourceTank().setFluid(WATER);
		rule.resourceTank().setAmount(0);
		assertFalse(rule.work());
		rule.resourceTank().setAmount(1);
		host.put(FermenterRule.SLOT_RESOURCE, "minecraft:stone", 1);
		assertFalse(rule.work());
		host.put(FermenterRule.SLOT_RESOURCE, SAPLING, 1);
		assertTrue(rule.work());
	}

	@Test
	void aShortTankStillGivesWholeSteps() {
		load(SAPLING, 1, FERTILIZER, 1, WATER, 100);
		assertEquals(4, runUntilIdle());
		assertEquals(0, rule.resourceTank().amount());
		assertEquals(112, rule.productTank().amount());
		assertEquals(198, rule.fuelBurnTime());
		assertEquals(688, rule.fermentationTime());
		// More liquid: the batch goes on.
		rule.resourceTank().fill(WATER, 1000, true);
		assertTrue(rule.work());
		assertEquals(632, rule.fermentationTime());
	}

	@Test
	void theProductIsCutAtTheTankAndTheMachineStops() {
		load(SAPLING, 1, FERTILIZER, 1, WATER, 10000);
		rule.productTank().fill(BIOMASS, 9900, true);
		assertEquals(4, runUntilIdle());
		assertEquals(9888, rule.resourceTank().amount());
		assertEquals(10000, rule.productTank().amount());
		assertEquals(198, rule.fuelBurnTime());
		assertEquals(688, rule.fermentationTime());
	}

	@Test
	void fuelIsTakenEvenWithAnEmptyTank() {
		load(SAPLING, 1, FERTILIZER, 1, WATER, 1);
		assertTrue(rule.work());
		rule.resourceTank().setAmount(0);
		assertTrue(rule.work());
		assertEquals(200, rule.fuelBurnTime());
		assertFalse(rule.work());
		assertEquals(200, rule.fuelBurnTime());
	}

	@Test
	void containersPourRecipeLiquidsAndTakeTheProduct() {
		host.put(FermenterRule.SLOT_FILLED_INPUT, "minecraft:lava_bucket", 1);
		rule.update();
		assertEquals(0, rule.resourceTank().amount());
		assertEquals("minecraft:lava_bucket", host.items[FermenterRule.SLOT_FILLED_INPUT]);
		host.put(FermenterRule.SLOT_FILLED_INPUT, "minecraft:water_bucket", 1);
		host.put(FermenterRule.SLOT_CAN_INPUT, CAN, 2);
		rule.productTank().fill(BIOMASS, 1500, true);
		rule.update();
		assertEquals(1000, rule.resourceTank().amount());
		assertEquals(WATER, rule.resourceTank().fluid());
		assertEquals(BUCKET, host.items[FermenterRule.SLOT_FILLED_INPUT]);
		assertEquals(500, rule.productTank().amount());
		assertEquals(1, host.counts[FermenterRule.SLOT_CAN_INPUT]);
		assertEquals(BIOMASS_CAN, host.items[FermenterRule.SLOT_CAN_OUTPUT]);
		rule.update();
		assertEquals(1, host.counts[FermenterRule.SLOT_CAN_OUTPUT]);
	}

	@Test
	void aContainerOutsideTheTablePoursOnlyARecipeLiquid() {
		assertNull(LiquidContainers.byFilled(WATER_CELL));
		host.put(FermenterRule.SLOT_FILLED_INPUT, LAVA_CELL, 1);
		rule.update();
		assertEquals(0, rule.resourceTank().amount());
		assertEquals(LAVA_CELL, host.items[FermenterRule.SLOT_FILLED_INPUT]);
		host.put(FermenterRule.SLOT_FILLED_INPUT, WATER_CELL, 1);
		rule.update();
		assertEquals(1000, rule.resourceTank().amount());
		assertEquals(WATER, rule.resourceTank().fluid());
		assertEquals(FermenterRule.SLOT_FILLED_INPUT, slotFor(WATER_CELL));
		assertEquals(FermenterRule.NO_SLOT, slotFor(LAVA_CELL));
	}

	private int slotFor(String item) {
		return rule.slotFor(item, FILLED.get(item));
	}

	@Test
	void automationSortsItemsToTheirSlots() {
		assertEquals(FermenterRule.SLOT_FUEL, slotFor(MULCH));
		assertEquals(FermenterRule.SLOT_RESOURCE, slotFor(SAPLING));
		assertEquals(FermenterRule.SLOT_CAN_INPUT, slotFor(CAN));
		assertEquals(FermenterRule.SLOT_FILLED_INPUT, slotFor("minecraft:water_bucket"));
		assertEquals(FermenterRule.NO_SLOT, slotFor("minecraft:lava_bucket"));
		assertEquals(FermenterRule.NO_SLOT, slotFor("minecraft:stone"));
		for (int slot = 0; slot < FermenterRule.SLOTS; slot++) {
			assertEquals(slot == 2, FermenterRule.canExtract(slot));
		}
	}

	/** A new machine with the same slots, loaded with everything {@code saved} would save. */
	private FermenterRule reload(FermenterRule saved) {
		FermenterRule loaded = new FermenterRule(host);
		FermenterRule.Recipe batch = saved.batch();
		loaded.restore(batch == null ? null : new FermenterRule.Recipe(
				saved.fermentationTotalTime(), batch.modifier(), batch.product()),
				saved.fermentationTime(), saved.fermentationTotalTime(), saved.fuelBurnTime(),
				saved.fuelTotalTime(), saved.fuelCurrentFerment());
		loaded.resourceTank().setFluid(saved.resourceTank().fluid());
		loaded.resourceTank().setAmount(saved.resourceTank().amount());
		loaded.productTank().setFluid(saved.productTank().fluid());
		loaded.productTank().setAmount(saved.productTank().amount());
		return loaded;
	}

	@Test
	void aLoadGoesOnWithTheBatch() {
		load(SAPLING, 2, FERTILIZER, 1, JUICE, 10000);
		for (int step = 0; step < 7; step++) {
			assertTrue(rule.work());
		}
		assertEquals(520, rule.fermentationTime());
		FermenterRule loaded = reload(rule);
		assertEquals(rule.batch(), loaded.batch());
		assertEquals(520, loaded.fermentationTime());
		assertEquals(800, loaded.fermentationTotalTime());
		assertEquals(195, loaded.fuelBurnTime());
		assertEquals(200, loaded.fuelTotalTime());
		assertEquals(56, loaded.fuelCurrentFerment());
		// 17 steps in all, 7 before the load: the batch ends in the other 10, in juice as it began.
		for (int step = 0; step < 10; step++) {
			assertTrue(loaded.fermentationTime() > 0);
			assertTrue(loaded.work());
		}
		assertNull(loaded.batch());
		assertEquals(9160, loaded.resourceTank().amount());
		assertEquals(1260, loaded.productTank().amount());
		assertEquals(185, loaded.fuelBurnTime());
		assertEquals(1, host.counts[FermenterRule.SLOT_RESOURCE]);
	}

	@Test
	void aLoadNeedsNoResourceInTheSlot() {
		load(SAPLING, 1, FERTILIZER, 1, WATER, 10000);
		assertTrue(rule.work());
		assertNull(host.items[FermenterRule.SLOT_RESOURCE]);
		FermenterRule loaded = reload(rule);
		for (int step = 0; step < 16; step++) {
			assertTrue(loaded.work());
		}
		assertFalse(loaded.work());
		assertEquals(840, loaded.productTank().amount());
	}

	@Test
	void aLoadWithoutABatchStartsOne() {
		FermenterRule loaded = reload(rule);
		assertNull(loaded.batch());
		assertFalse(loaded.work());
		host.put(FermenterRule.SLOT_RESOURCE, SAPLING, 2);
		loaded.resourceTank().fill(WATER, 1000, true);
		assertTrue(loaded.work());
		assertEquals(1, host.counts[FermenterRule.SLOT_RESOURCE]);
	}
}
