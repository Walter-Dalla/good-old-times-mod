package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The bottler, stepped with no game; numbers stepped in jshell from the reference statements. */
class BottlerRuleTest {
	private static final String WATER = "minecraft:water";
	private static final String LAVA = "minecraft:lava";
	private static final String CAN = "good-old-times:forestry_can";
	private static final String WATER_CAN = "good-old-times:forestry_can_water";
	private static final String WAX = "good-old-times:wax_capsule";
	private static final String BUCKET = "minecraft:bucket";
	private static final String WATER_BUCKET = "minecraft:water_bucket";

	/** Containers {@link LiquidContainers} does not list. */
	private static final String WATER_CELL = "test:water_cell";
	private static final String BRINE_CELL = "test:brine_cell";

	/** Three slots; a filled bucket does not stack. */
	static final class FakeHost implements BottlerRule.Host {
		final String[] items = new String[3];
		final int[] counts = new int[3];

		void put(int slot, String id, int count) {
			items[slot] = count == 0 ? null : id;
			counts[slot] = count;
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
		public int limitOf(String id) {
			return id.endsWith("_bucket") ? 1 : 64;
		}

		@Override
		public void add(int slot, String id, int count) {
			assertTrue(items[slot] == null || items[slot].equals(id), "slot " + slot + " holds " + items[slot]);
			put(slot, id, counts[slot] + count);
		}

		@Override
		public void remove(int slot, int count) {
			assertTrue(counts[slot] >= count, "slot " + slot + " holds " + counts[slot]);
			put(slot, items[slot], counts[slot] - count);
		}

		@Override
		public String fluidIn(int slot) {
			LiquidContainers.Row row = LiquidContainers.byFilled(items[slot]);
			if (row != null) {
				return row.fluid();
			}
			return WATER_CELL.equals(items[slot]) ? WATER : BRINE_CELL.equals(items[slot]) ? "test:brine" : null;
		}

		@Override
		public void emptyContainer(int slot) {
			LiquidContainers.Row row = LiquidContainers.byFilled(items[slot]);
			if (row != null && row.bucket()) {
				put(slot, row.empty(), 1);
			} else {
				remove(slot, 1);
			}
		}
	}

	private final FakeHost host = new FakeHost();
	private final BottlerRule rule = new BottlerRule(host);

	/** A tick with energy for one step. */
	private boolean step() {
		rule.update();
		return rule.work();
	}

	private void assertState(int tank, int empties, int products, int time, int total, String pending) {
		assertEquals(tank, rule.tank().amount(), "tank");
		assertEquals(empties, host.counts[0], "empties");
		assertEquals(products, host.counts[1], "products");
		assertEquals(time, rule.fillingTime(), "time");
		assertEquals(total, rule.fillingTotalTime(), "total");
		assertEquals(pending, rule.pendingProduct(), "pending");
	}

	@Test
	void theNumbers() {
		assertEquals(5, BottlerRule.MIN_MJ);
		assertEquals(30, BottlerRule.MAX_MJ);
		assertEquals(30, BottlerRule.ACTIVATION_MJ);
		assertEquals(100, BottlerRule.CAPACITY_MJ);
		assertEquals(10000, rule.tank().capacity());
		assertState(0, 0, 0, 0, 0, null);
	}

	// MachineBottler.doWork: 2500 units and 3 cans
	@Test
	void fillsACanInFiveSteps() {
		rule.fill(WATER, 2500, true);
		host.put(0, CAN, 3);
		for (int i = 1; i <= 4; i++) {
			assertTrue(step());
			assertState(2500, 3, 0, 5 - i, 5, null);
		}
		assertTrue(step());
		assertEquals(WATER_CAN, host.items[1]);
		assertState(1500, 2, 1, 5, 5, null);
		for (int i = 1; i <= 5; i++) {
			assertTrue(step());
		}
		assertState(500, 1, 2, 0, 0, null);
		assertFalse(step());
		assertState(500, 1, 2, 0, 0, null);
	}

	// MachineBottler.doWork and tryAddPending: 3000 units, 3 cans, product slot freed after step 7
	@Test
	void fillsOneMoreAndWaitsWhileTheProductSlotIsFull() {
		rule.fill(WATER, 3000, true);
		host.put(0, CAN, 3);
		host.put(1, WATER_CAN, 64);
		for (int i = 1; i <= 5; i++) {
			assertTrue(step());
		}
		assertState(2000, 2, 64, 5, 5, WATER_CAN);
		assertFalse(step());
		assertFalse(step());
		assertState(2000, 2, 64, 5, 5, WATER_CAN);
		host.put(1, null, 0);
		assertFalse(step());
		assertState(2000, 2, 1, 5, 5, null);
		for (int i = 1; i <= 5; i++) {
			assertTrue(step());
		}
		assertState(1000, 1, 2, 5, 5, null);
	}

	@Test
	void anotherItemInTheProductSlotBlocks() {
		rule.fill(WATER, 1000, true);
		host.put(0, CAN, 1);
		host.put(1, "good-old-times:forestry_can_lava", 1);
		for (int i = 1; i <= 5; i++) {
			assertTrue(step());
		}
		assertState(0, 0, 1, 0, 0, WATER_CAN);
		assertFalse(step());
		assertEquals(WATER_CAN, rule.pendingProduct());
	}

	@Test
	void aFilledBucketDoesNotStack() {
		rule.fill(WATER, 2000, true);
		host.put(0, BUCKET, 2);
		for (int i = 1; i <= 10; i++) {
			assertTrue(step());
		}
		assertEquals(WATER_BUCKET, host.items[1]);
		assertState(0, 0, 1, 0, 0, WATER_BUCKET);
	}

	@Test
	void needsAWholeContainerOfLiquid() {
		rule.fill(WATER, 999, true);
		host.put(0, CAN, 1);
		assertFalse(step());
		assertState(999, 1, 0, 0, 0, null);
		rule.fill(WATER, 1, true);
		assertTrue(step());
		assertState(1000, 1, 0, 4, 5, null);
	}

	@Test
	void waxDoesNotTakeLava() {
		rule.fill(LAVA, 5000, true);
		host.put(0, WAX, 1);
		assertFalse(step());
		assertState(5000, 1, 0, 0, 0, null);
	}

	// MachineBottler.checkRecipe
	@Test
	void anotherContainerStartsTheCountAgain() {
		rule.fill(WATER, 5000, true);
		host.put(0, CAN, 1);
		assertTrue(step());
		assertTrue(step());
		assertEquals(3, rule.fillingTime());
		host.put(0, WAX, 1);
		rule.update();
		assertEquals(5, rule.fillingTime());
		host.put(0, null, 0);
		rule.update();
		assertState(5000, 0, 0, 0, 0, null);
	}

	// MachineBottler.update
	@Test
	void filledCansInTheInputSlotAreUsedUpOnePerTick() {
		host.put(2, WATER_CAN, 2);
		rule.update();
		assertEquals(1000, rule.tank().amount());
		assertEquals(1, host.counts[2]);
		rule.update();
		assertEquals(2000, rule.tank().amount());
		assertNull(host.items[2]);
	}

	@Test
	void bucketAndBottleInTheInputSlotLeaveTheirEmptyOne() {
		host.put(2, WATER_BUCKET, 1);
		rule.update();
		rule.update();
		assertEquals(BUCKET, host.items[2]);
		assertEquals(1, host.counts[2]);
		host.put(2, LiquidContainers.WATER_BOTTLE, 1);
		rule.update();
		assertEquals("minecraft:glass_bottle", host.items[2]);
		assertEquals(2000, rule.tank().amount());
	}

	/** A row whose liquid poured in but could not be bottled would leave the tank stuck. */
	@Test
	void everyLiquidPouredInCanBeBottled() {
		for (LiquidContainers.Row row : LiquidContainers.ROWS) {
			FakeHost slots = new FakeHost();
			BottlerRule bottler = new BottlerRule(slots);
			slots.put(0, row.empty(), 1);
			slots.put(2, row.filled(), 1);
			for (int i = 1; i <= 5; i++) {
				bottler.update();
				assertTrue(bottler.work(), row.filled() + " step " + i);
			}
			assertEquals(row.filled(), slots.items[1]);
			assertEquals(0, bottler.tank().amount(), row.filled());
		}
	}

	// PluginIC2: 2000 biofuel and twenty steps, where every other container takes 1000 and five
	@Test
	void fillsAFuelCanInTwentySteps() {
		rule.fill("good-old-times:biofuel", 3999, true);
		host.put(0, "good-old-times:fuel_can", 2);
		for (int i = 1; i <= 19; i++) {
			assertTrue(step());
			assertState(3999, 2, 0, 20 - i, 20, null);
		}
		assertTrue(step());
		assertEquals("good-old-times:filled_fuel_can", host.items[1]);
		assertState(1999, 1, 1, 0, 0, null);
		assertFalse(step());
	}

	@Test
	void aFuelCanUnderWayGoesOnAfterARestore() {
		rule.fill("good-old-times:biofuel", 2000, true);
		host.put(0, "good-old-times:fuel_can", 1);
		for (int i = 1; i <= 10; i++) {
			assertTrue(step());
		}
		BottlerRule back = new BottlerRule(host);
		back.restore(rule.tank().fluid(), rule.tank().amount(), rule.filling(), rule.fillingTime(), rule.fillingTotalTime(), rule.pendingProduct());
		for (int i = 1; i <= 10; i++) {
			assertNull(host.items[1]);
			back.update();
			assertEquals(11 - i, back.fillingTime());
			assertTrue(back.work());
		}
		assertEquals("good-old-times:filled_fuel_can", host.items[1]);
		assertEquals(0, back.tank().amount());
	}

	@Test
	void aFilledFuelCanIsNotPoured() {
		host.put(2, "good-old-times:filled_fuel_can", 1);
		rule.update();
		assertEquals(0, rule.tank().amount());
		assertEquals("good-old-times:filled_fuel_can", host.items[2]);
	}

	@Test
	void theInputSlotKeepsWhatDoesNotFit() {
		rule.fill(WATER, 9001, true);
		host.put(2, WATER_CAN, 1);
		rule.update();
		assertEquals(1, host.counts[2]);
		assertEquals(9001, rule.tank().amount());
		host.put(2, "good-old-times:forestry_can_lava", 1);
		rule.update();
		assertEquals(1, host.counts[2]);
		host.put(2, "minecraft:dirt", 1);
		rule.update();
		assertEquals(1, host.counts[2]);
	}

	@Test
	void aContainerOutsideTheTablePoursOnlyALiquidOfTheTable() {
		assertNull(LiquidContainers.byFilled(WATER_CELL));
		host.put(2, BRINE_CELL, 1);
		rule.update();
		assertEquals(0, rule.tank().amount());
		assertEquals(BRINE_CELL, host.items[2]);
		host.put(2, WATER_CELL, 2);
		rule.update();
		assertEquals(1000, rule.tank().amount());
		assertEquals(WATER, rule.tank().fluid());
		assertEquals(1, host.counts[2]);
	}

	@Test
	void pouringInTheSameTickStartsTheContainer() {
		host.put(0, CAN, 1);
		host.put(2, WATER_CAN, 1);
		assertTrue(step());
		assertState(1000, 1, 0, 4, 5, null);
	}

	// MachineBottler.fill
	@Test
	void pipesFillWithAnyLiquidOfTheTable() {
		assertEquals(0, rule.fill("test:brine", 100, true));
		assertEquals(100, rule.fill("good-old-times:milk", 100, false));
		assertEquals(0, rule.tank().amount());
		assertEquals(9995, rule.fill(WATER, 9995, true));
		assertEquals(0, rule.fill(LAVA, 10, true));
		assertEquals(5, rule.fill(WATER, 10, true));
		assertEquals(10000, rule.tank().amount());
	}

	// MachineBottler.addItem
	@Test
	void automationPutsOnlyEmptyContainers() {
		assertTrue(BottlerRule.acceptsEmpty(CAN));
		assertTrue(BottlerRule.acceptsEmpty("minecraft:glass_bottle"));
		assertFalse(BottlerRule.acceptsEmpty(WATER_CAN));
		assertFalse(BottlerRule.acceptsEmpty("minecraft:dirt"));
	}

	/** A new machine over the same slots, loaded with what this one saves. */
	private BottlerRule reloaded() {
		BottlerRule loaded = new BottlerRule(host);
		loaded.restore(rule.tank().fluid(), rule.tank().amount(), rule.filling(), rule.fillingTime(),
				rule.fillingTotalTime(), rule.pendingProduct());
		return loaded;
	}

	// Not as MachineBottler.readFromNBT, which starts the count again: the owner's rule.
	@Test
	void loadingGoesOnWithTheContainerUnderWay() {
		rule.fill(WATER, 2000, true);
		host.put(0, CAN, 2);
		for (int i = 1; i <= 3; i++) {
			assertTrue(step());
		}
		BottlerRule loaded = reloaded();
		assertEquals(WATER_CAN, loaded.filling());
		assertEquals(2, loaded.fillingTime());
		assertEquals(5, loaded.fillingTotalTime());
		loaded.update();
		assertTrue(loaded.work());
		assertEquals(0, host.counts[1]);
		loaded.update();
		assertTrue(loaded.work());
		assertEquals(WATER_CAN, host.items[1]);
		assertEquals(1, host.counts[1]);
		assertEquals(1000, loaded.tank().amount());
		assertEquals(5, loaded.fillingTime());
	}

	@Test
	void loadingStartsAgainWhenTheContainerChanged() {
		rule.fill(WATER, 2000, true);
		host.put(0, CAN, 1);
		for (int i = 1; i <= 3; i++) {
			assertTrue(step());
		}
		BottlerRule loaded = reloaded();
		host.put(0, WAX, 1);
		loaded.update();
		assertEquals("good-old-times:wax_capsule_water", loaded.filling());
		assertEquals(5, loaded.fillingTime());

		loaded = reloaded();
		host.put(0, null, 0);
		loaded.update();
		assertNull(loaded.filling());
		assertEquals(0, loaded.fillingTime());
		assertEquals(0, loaded.fillingTotalTime());
	}

	@Test
	void loadingKeepsTheWaitingProduct() {
		rule.fill(WATER, 1000, true);
		host.put(0, CAN, 1);
		host.put(1, WATER_CAN, 64);
		for (int i = 1; i <= 5; i++) {
			assertTrue(step());
		}
		BottlerRule loaded = reloaded();
		assertEquals(WATER_CAN, loaded.pendingProduct());
		host.put(1, null, 0);
		loaded.update();
		assertFalse(loaded.work());
		assertEquals(1, host.counts[1]);
		assertNull(loaded.pendingProduct());
	}
}
