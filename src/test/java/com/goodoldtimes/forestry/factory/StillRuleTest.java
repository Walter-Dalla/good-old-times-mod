package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The still, stepped with no game; numbers stepped in jshell from MachineDistillation.doWork. */
class StillRuleTest {
	private static final String BIOMASS = "good-old-times:biomass";
	private static final String BIOFUEL = "good-old-times:biofuel";
	private static final String WATER = "minecraft:water";
	private static final String BUCKET = "minecraft:bucket";
	private static final String BIOMASS_BUCKET = "good-old-times:biomass_bucket";
	private static final String WATER_BUCKET = "minecraft:water_bucket";
	private static final String CAN = "good-old-times:forestry_can";
	private static final String BIOFUEL_CAN = "good-old-times:forestry_can_biofuel";
	/** Containers {@link LiquidContainers} does not list. */
	private static final String BIOMASS_FLASK = "test:biomass_flask";
	private static final String WATER_CELL = "test:water_cell";
	private static final Map<String, String> FILLED = Map.of(
			BIOMASS_FLASK, BIOMASS, WATER_CELL, WATER,
			BIOMASS_BUCKET, BIOMASS, WATER_BUCKET, WATER, BIOFUEL_CAN, BIOFUEL);
	private static final StillRule.Recipe RECIPE = new StillRule.Recipe(BIOMASS, 10, BIOFUEL, 3, 100);

	/** Slots as plain arrays; a bucket pours and leaves a bucket, a can takes the product. */
	static final class FakeHost implements StillRule.Host {
		final String[] items = new String[StillRule.SLOTS];
		final int[] counts = new int[StillRule.SLOTS];

		void put(int slot, String item, int count) {
			items[slot] = item;
			counts[slot] = count;
		}

		@Override
		public String itemAt(int slot) {
			return items[slot];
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
			if (CAN.equals(items[from]) && BIOFUEL.equals(tank.fluid()) && tank.amount() >= 1000) {
				tank.setAmount(tank.amount() - 1000);
				counts[from]--;
				put(to, BIOFUEL_CAN, counts[to] + 1);
			}
		}

		@Override
		public StillRule.Recipe findRecipe(String fluid) {
			return fluid.equals(RECIPE.inFluid()) ? RECIPE : null;
		}
	}

	private final FakeHost host = new FakeHost();
	private final StillRule rule = new StillRule(host);

	private int runUntilIdle(int biomass, int biofuel) {
		rule.resourceTank().fill(BIOMASS, biomass, true);
		rule.productTank().fill(BIOFUEL, biofuel, true);
		int steps = 0;
		rule.update();
		while (rule.work()) {
			steps++;
			rule.update();
		}
		return steps;
	}

	@Test
	void theNumbersOfTheMachine() {
		assertEquals(1, StillRule.MIN_MJ);
		assertEquals(90, StillRule.MAX_MJ);
		assertEquals(18, StillRule.ACTIVATION_MJ);
		assertEquals(100, StillRule.CAPACITY_MJ);
		assertEquals(10000, rule.resourceTank().capacity());
		assertEquals(10000, rule.productTank().capacity());
	}

	@Test
	void aBucketOfBiomassGivesThreeHundredBiofuel() {
		assertEquals(101, runUntilIdle(1000, 0));
		assertEquals(0, rule.resourceTank().amount());
		assertEquals(300, rule.productTank().amount());
		assertEquals(BIOFUEL, rule.productTank().fluid());
		assertEquals(0, rule.distillationTime());
		assertEquals(1000, rule.distillationTotalTime());
	}

	@Test
	void theBatchLeavesTheTankAtOnce() {
		rule.resourceTank().fill(BIOMASS, 1500, true);
		rule.update();
		assertTrue(rule.work());
		assertEquals(500, rule.resourceTank().amount());
		assertEquals(1000, rule.distillationTime());
		assertEquals(0, rule.productTank().amount());
		assertTrue(rule.work());
		assertEquals(990, rule.distillationTime());
		assertEquals(3, rule.productTank().amount());
	}

	@Test
	void lessThanABatchWaits() {
		assertEquals(0, runUntilIdle(999, 0));
		assertEquals(999, rule.resourceTank().amount());
	}

	@Test
	void wholeBatchesOnly() {
		assertEquals(202, runUntilIdle(2500, 0));
		assertEquals(500, rule.resourceTank().amount());
		assertEquals(600, rule.productTank().amount());
	}

	@Test
	void roomForOneStepStartsAWholeBatch() {
		assertEquals(101, runUntilIdle(1000, 9997));
		assertEquals(0, rule.resourceTank().amount());
		assertEquals(10000, rule.productTank().amount());
	}

	@Test
	void withoutRoomForOneStepNothingStarts() {
		assertEquals(0, runUntilIdle(1000, 9998));
		assertEquals(1000, rule.resourceTank().amount());
		assertEquals(9998, rule.productTank().amount());
	}

	@Test
	void withoutARecipeNothingRuns() {
		rule.update();
		assertFalse(rule.work());
		rule.resourceTank().fill(WATER, 5000, true);
		rule.update();
		assertFalse(rule.work());
		assertEquals(5000, rule.resourceTank().amount());
	}

	@Test
	void containersPourTheInputAndTakeTheProduct() {
		host.put(StillRule.SLOT_FILLED_INPUT, WATER_BUCKET, 1);
		rule.update();
		assertEquals(0, rule.resourceTank().amount());
		assertEquals(WATER_BUCKET, host.items[StillRule.SLOT_FILLED_INPUT]);
		host.put(StillRule.SLOT_FILLED_INPUT, BIOMASS_BUCKET, 1);
		host.put(StillRule.SLOT_CAN_INPUT, CAN, 2);
		rule.productTank().fill(BIOFUEL, 1200, true);
		rule.update();
		assertEquals(1000, rule.resourceTank().amount());
		assertEquals(BUCKET, host.items[StillRule.SLOT_FILLED_INPUT]);
		assertEquals(200, rule.productTank().amount());
		assertEquals(1, host.counts[StillRule.SLOT_CAN_INPUT]);
		assertEquals(BIOFUEL_CAN, host.items[StillRule.SLOT_CAN_OUTPUT]);
		// The recipe of the liquid just poured is already found.
		assertTrue(rule.work());
	}

	@Test
	void aContainerOutsideTheTablePoursOnlyAnInput() {
		assertNull(LiquidContainers.byFilled(BIOMASS_FLASK));
		host.put(StillRule.SLOT_FILLED_INPUT, WATER_CELL, 1);
		rule.update();
		assertEquals(0, rule.resourceTank().amount());
		assertEquals(WATER_CELL, host.items[StillRule.SLOT_FILLED_INPUT]);
		host.put(StillRule.SLOT_FILLED_INPUT, BIOMASS_FLASK, 1);
		rule.update();
		assertEquals(1000, rule.resourceTank().amount());
		assertEquals(BIOMASS, rule.resourceTank().fluid());
		assertEquals(StillRule.SLOT_FILLED_INPUT, slotFor(BIOMASS_FLASK));
		assertEquals(StillRule.NO_SLOT, slotFor(WATER_CELL));
	}

	private int slotFor(String item) {
		return rule.slotFor(item, FILLED.get(item));
	}

	@Test
	void automationSortsItemsToTheirSlots() {
		assertEquals(StillRule.SLOT_FILLED_INPUT, slotFor(BIOMASS_BUCKET));
		assertEquals(StillRule.SLOT_CAN_INPUT, slotFor(CAN));
		assertEquals(StillRule.NO_SLOT, slotFor(WATER_BUCKET));
		assertEquals(StillRule.NO_SLOT, slotFor("minecraft:stone"));
		for (int slot = 0; slot < StillRule.SLOTS; slot++) {
			assertEquals(slot == 0, StillRule.canExtract(slot));
		}
	}

	@Test
	void aLoadGoesOnWithTheBatch() {
		rule.resourceTank().fill(BIOMASS, 1000, true);
		rule.update();
		for (int step = 0; step < 41; step++) {
			assertTrue(rule.work());
		}
		StillRule loaded = new StillRule(host);
		loaded.restore(rule.distillationTime(), rule.distillationTotalTime());
		// The batch left the tank empty: its fluid id alone finds the recipe again.
		loaded.resourceTank().setFluid(rule.resourceTank().fluid());
		loaded.resourceTank().setAmount(rule.resourceTank().amount());
		loaded.productTank().setFluid(rule.productTank().fluid());
		loaded.productTank().setAmount(rule.productTank().amount());
		assertEquals(0, loaded.resourceTank().amount());
		assertEquals(600, loaded.distillationTime());
		assertEquals(1000, loaded.distillationTotalTime());
		// 101 steps in all, 41 before the load: the batch ends in the other 60.
		loaded.update();
		for (int step = 0; step < 60; step++) {
			assertTrue(loaded.work());
			loaded.update();
		}
		assertFalse(loaded.work());
		assertEquals(0, loaded.distillationTime());
		assertEquals(300, loaded.productTank().amount());
	}
}
