package com.goodoldtimes.forestry.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The peat-fired engine, stepped tick by tick with no game; numbers stepped in jshell. */
class PeatEngineRuleTest {
	/** A fuel slot with a count of one item id and a waste grid that is free or full. */
	static final class FakeInventory implements PeatEngineRule.Inventory {
		String item = "good-old-times:peat";
		int count;
		boolean wasteFree = true;
		int ashOffered;
		int dumps;

		FakeInventory(int count) {
			this.count = count;
		}

		@Override
		public String fuelItem() {
			return count > 0 ? item : null;
		}

		@Override
		public void takeFuel() {
			count--;
		}

		@Override
		public boolean hasFreeWasteSlot() {
			return wasteFree;
		}

		@Override
		public void offerAsh() {
			ashOffered++;
		}

		@Override
		public void dumpStash() {
			dumps++;
		}
	}

	private static void run(PeatEngineRule engine, boolean powered, int from, int to) {
		for (int t = from; t <= to; t++) {
			engine.tick(powered, t, null);
		}
	}

	@Test
	void theNumbersOfTheKind() {
		PeatEngineRule engine = new PeatEngineRule(new FakeInventory(0));
		assertEquals(20000, engine.maxEnergy());
		assertEquals(200, engine.maxExtracted());
		assertEquals(3000, engine.maxHeat());
		assertEquals(0, engine.heat());
		assertFalse(engine.burning());
	}

	@Test
	void takesFuelUnderRedstoneAndBurns() {
		FakeInventory inventory = new FakeInventory(10);
		PeatEngineRule engine = new PeatEngineRule(inventory);
		engine.tick(true, 0, null);
		assertEquals(9, inventory.count);
		assertEquals(5000, engine.burnTime());
		assertEquals(5000, engine.totalBurnTime());
		assertEquals("good-old-times:peat", engine.fuelItem());
		assertEquals(0, engine.energy());
		engine.tick(true, 1, null);
		assertEquals(1, engine.energy());
		assertEquals(1, engine.heat());
		assertEquals(4999, engine.burnTime());
		run(engine, true, 2, 5000);
		assertEquals(5000, engine.energy());
		assertEquals(1500, engine.heat());
		assertEquals(0, engine.burnTime());
		engine.tick(true, 5001, null);
		assertEquals(8, inventory.count);
		assertEquals(5000, engine.energy());
		run(engine, true, 5002, 10000);
		assertEquals(9999, engine.energy());
		assertEquals(1500, engine.heat());
	}

	@Test
	void noFuelTakenWithoutRedstone() {
		FakeInventory inventory = new FakeInventory(1);
		PeatEngineRule engine = new PeatEngineRule(inventory);
		run(engine, false, 0, 10);
		assertEquals(1, inventory.count);
		assertFalse(engine.burning());
	}

	@Test
	void burnGoesOnWithoutRedstone() {
		FakeInventory inventory = new FakeInventory(1);
		PeatEngineRule engine = new PeatEngineRule(inventory);
		engine.tick(true, 0, null);
		run(engine, false, 1, 100);
		assertEquals(100, engine.energy());
		assertEquals(4900, engine.burnTime());
	}

	@Test
	void noFuelTakenWithoutFreeWasteSlot() {
		FakeInventory inventory = new FakeInventory(5);
		inventory.wasteFree = false;
		PeatEngineRule engine = new PeatEngineRule(inventory);
		run(engine, true, 0, 10);
		assertEquals(5, inventory.count);
		assertFalse(engine.burning());
		inventory.wasteFree = true;
		engine.tick(true, 11, null);
		assertEquals(4, inventory.count);
		assertTrue(engine.burning());
	}

	@Test
	void notAFuelIsNotTaken() {
		FakeInventory inventory = new FakeInventory(5);
		inventory.item = "minecraft:coal";
		PeatEngineRule engine = new PeatEngineRule(inventory);
		run(engine, true, 0, 10);
		assertEquals(5, inventory.count);
		assertNull(engine.fuelItem());
	}

	@Test
	void bituminousPeatGivesTwo() {
		FakeInventory inventory = new FakeInventory(1);
		inventory.item = "good-old-times:bituminous_peat";
		PeatEngineRule engine = new PeatEngineRule(inventory);
		engine.tick(true, 0, null);
		assertEquals(6000, engine.burnTime());
		run(engine, true, 1, 10);
		assertEquals(20, engine.energy());
	}

	@Test
	void ashEvery7500BurnTicks() {
		// The 7500th burn tick is tick 7501: two fuel takes cost ticks 0 and 5001 (jshell).
		FakeInventory inventory = new FakeInventory(10);
		PeatEngineRule engine = new PeatEngineRule(inventory);
		run(engine, true, 0, 7500);
		assertEquals(0, inventory.ashOffered);
		assertEquals(7499, engine.ashProgress());
		engine.tick(true, 7501, null);
		assertEquals(1, inventory.ashOffered);
		assertEquals(1, inventory.dumps);
		assertEquals(0, engine.ashProgress());
		assertEquals(7500, engine.energy());
		run(engine, true, 7502, 20000);
		assertEquals(2, inventory.ashOffered);
		assertEquals(4997, engine.ashProgress());
		assertEquals(19997, engine.energy());
		assertEquals(6, inventory.count);
	}

	@Test
	void ashCounterResetsEvenWhenNoSlotTakesIt() {
		FakeInventory inventory = new FakeInventory(0);
		PeatEngineRule engine = new PeatEngineRule(inventory);
		engine.setFuelItem("good-old-times:peat");
		engine.setBurnTime(10);
		engine.setAshProgress(7499);
		inventory.wasteFree = false;
		engine.tick(false, 0, null);
		assertEquals(1, inventory.ashOffered);
		assertEquals(0, engine.ashProgress());
	}

	@Test
	void energyCapsAtTheMaximum() {
		PeatEngineRule engine = new PeatEngineRule(new FakeInventory(0));
		engine.setEnergy(19999);
		engine.setFuelItem("good-old-times:bituminous_peat");
		engine.setBurnTime(5);
		engine.tick(false, 0, null);
		assertEquals(20000, engine.energy());
	}

	@Test
	void heatStopsRisingAtOperating() {
		PeatEngineRule engine = new PeatEngineRule(new FakeInventory(0));
		engine.setHeat(1499);
		engine.setFuelItem("good-old-times:peat");
		engine.setBurnTime(100);
		engine.tick(true, 0, null);
		assertEquals(1500, engine.heat());
		run(engine, true, 1, 50);
		assertEquals(1500, engine.heat());
	}

	@Test
	void overheatingLosesAndGainsOne() {
		PeatEngineRule engine = new PeatEngineRule(new FakeInventory(0));
		engine.setHeat(2500);
		engine.setFuelItem("good-old-times:peat");
		engine.setBurnTime(100);
		run(engine, true, 0, 9);
		assertEquals(2500, engine.heat());
		engine.setBurnTime(0);
		engine.tick(true, 10, null);
		assertEquals(2499, engine.heat());
	}

	@Test
	void heatCappedAtTheMaximum() {
		PeatEngineRule engine = new PeatEngineRule(new FakeInventory(0));
		engine.setHeat(3000);
		engine.setFuelItem("good-old-times:peat");
		engine.setBurnTime(10);
		// Overheating: loses 1 then gains 1 back.
		engine.tick(true, 0, null);
		assertEquals(3000, engine.heat());
		// Above the maximum (a loaded value): no loss, the gain is cut back to 3000.
		engine.setHeat(3005);
		engine.tick(true, 1, null);
		assertEquals(3000, engine.heat());
	}

	@Test
	void poweredIdleKeepsItsHeat() {
		PeatEngineRule engine = new PeatEngineRule(new FakeInventory(0));
		engine.setHeat(1000);
		run(engine, true, 0, 99);
		assertEquals(1000, engine.heat());
	}

	@Test
	void idleHeatGoesBelowZeroWithoutFloor() {
		PeatEngineRule engine = new PeatEngineRule(new FakeInventory(0));
		engine.setHeat(10);
		run(engine, false, 0, 29);
		assertEquals(-20, engine.heat());
		assertEquals(HeatStage.COOL, engine.stage());
		PeatEngineRule loaded = new PeatEngineRule(new FakeInventory(0));
		loaded.setHeat(engine.heat());
		assertEquals(-20, loaded.heat());
		// A negative engine needs that many burn ticks more to warm: 20 to get back to 0.
		loaded.setFuelItem("good-old-times:peat");
		loaded.setBurnTime(100);
		run(loaded, true, 0, 19);
		assertEquals(0, loaded.heat());
	}
}
