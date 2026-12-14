package com.goodoldtimes.forestry.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The biogas engine, stepped tick by tick with no game; numbers stepped in jshell. */
class BiogasEngineRuleTest {
	private static final String WATER = "minecraft:water";
	private static final String BIOMASS = "good-old-times:biomass";
	private static final String LAVA = "minecraft:lava";

	/** A container slot holding {@code count} full containers of one fluid. */
	static final class FakeSlot implements BiogasEngineRule.ContainerSlot {
		String fluid;
		int count;

		FakeSlot(String fluid, int count) {
			this.fluid = fluid;
			this.count = count;
		}

		@Override
		public String fluid() {
			return count > 0 ? fluid : null;
		}

		@Override
		public void empty() {
			count--;
		}
	}

	private static BiogasEngineRule engine() {
		return new BiogasEngineRule(new FakeSlot(null, 0));
	}

	private static void run(BiogasEngineRule engine, boolean powered, int ticks) {
		for (int t = 0; t < ticks; t++) {
			engine.tick(powered, t, null);
		}
	}

	@Test
	void theNumbersOfTheKind() {
		BiogasEngineRule engine = engine();
		assertEquals(100000, engine.maxEnergy());
		assertEquals(500, engine.maxExtracted());
		assertEquals(3000, engine.maxHeat());
		assertEquals(10000, engine.fuelTank().capacity());
		assertEquals(10000, engine.heatingTank().capacity());
		assertFalse(engine.shutdown());
	}

	@Test
	void fillSortsFluidsIntoTheirTanks() {
		BiogasEngineRule engine = engine();
		assertEquals(4000, engine.fill(WATER, 4000, true));
		assertEquals(3000, engine.fill(LAVA, 3000, true));
		assertEquals(0, engine.fill("minecraft:milk", 1000, true));
		assertEquals(WATER, engine.fuelTank().fluid());
		assertEquals(4000, engine.fuelTank().amount());
		assertEquals(3000, engine.heatingTank().amount());
		// Another fuel is refused while the tank holds water.
		assertEquals(0, engine.fill(BIOMASS, 1000, true));
		// Only the room left is taken; asking changes nothing.
		assertEquals(6000, engine.fill(WATER, 9000, false));
		assertEquals(4000, engine.fuelTank().amount());
		assertEquals(6000, engine.fill(WATER, 9000, true));
		assertEquals(10000, engine.fuelTank().amount());
		assertEquals(0, engine.fill(WATER, 1, true));
	}

	@Test
	void emptyTankKeepsItsFluidUntilAnotherFills() {
		BiogasEngineRule engine = engine();
		engine.fill(WATER, 1000, true);
		engine.fuelTank().setAmount(0);
		assertEquals(WATER, engine.fuelTank().fluid());
		assertEquals(1000, engine.fill(BIOMASS, 1000, true));
		assertEquals(BIOMASS, engine.fuelTank().fluid());
	}

	@Test
	void containerPoursOnlyWhenTheTankHasRoomForAll() {
		FakeSlot slot = new FakeSlot(WATER, 3);
		BiogasEngineRule engine = new BiogasEngineRule(slot);
		engine.fill(WATER, 8500, true);
		engine.tick(false, 0, null);
		assertEquals(9500, engine.fuelTank().amount());
		assertEquals(2, slot.count);
		engine.tick(false, 1, null);
		assertEquals(9500, engine.fuelTank().amount());
		assertEquals(2, slot.count);
	}

	@Test
	void containerOfLavaFillsTheHeatingTank() {
		FakeSlot slot = new FakeSlot(LAVA, 1);
		BiogasEngineRule engine = new BiogasEngineRule(slot);
		engine.tick(false, 0, null);
		assertEquals(1000, engine.heatingTank().amount());
		assertEquals(0, engine.fuelTank().amount());
		assertEquals(0, slot.count);
	}

	@Test
	void containerOfAnotherFluidIsLeft() {
		FakeSlot slot = new FakeSlot("minecraft:milk", 1);
		BiogasEngineRule engine = new BiogasEngineRule(slot);
		engine.tick(false, 0, null);
		assertEquals(1, slot.count);
	}

	@Test
	void freshEngineShutsDownAtOnce() {
		BiogasEngineRule engine = engine();
		engine.fill(WATER, 5000, true);
		engine.fill(LAVA, 2000, true);
		engine.tick(true, 0, null);
		assertTrue(engine.shutdown());
		assertEquals(0, engine.heat());
		engine.tick(true, 1, null);
		assertEquals(8, engine.heat());
		assertEquals(1999, engine.heatingTank().amount());
	}

	@Test
	void nothingBurnsWithoutRedstone() {
		BiogasEngineRule engine = engine();
		engine.fill(WATER, 5000, true);
		engine.setHeat(2000);
		run(engine, false, 10);
		assertEquals(5000, engine.fuelTank().amount());
		assertFalse(engine.burning());
		// Not burning: water loses (1 + 1) x 2, gains 1 above a fifth.
		assertEquals(1970, engine.heat());
	}

	@Test
	void cycleTakesAThousandUnits() {
		BiogasEngineRule engine = engine();
		engine.fill(WATER, 3000, true);
		engine.setHeat(2000);
		engine.tick(true, 0, null);
		assertEquals(2000, engine.fuelTank().amount());
		assertEquals(1000, engine.burnTime());
		assertEquals(1000, engine.totalBurnTime());
		assertEquals(0, engine.energy());
		engine.tick(true, 1, null);
		assertEquals(1, engine.energy());
		assertEquals(999, engine.burnTime());

		// A cycle starts with less than a thousand units and empties the tank.
		BiogasEngineRule low = engine();
		low.fill(BIOMASS, 500, true);
		low.setHeat(2000);
		low.tick(true, 0, null);
		assertEquals(0, low.fuelTank().amount());
		assertEquals(10000, low.burnTime());
		run(low, true, 10);
		assertEquals(50, low.energy());
	}

	@Test
	void waterCoolsIntoShutdown() {
		// From heat 2000 on 10000 water: shuts down after 998 ticks at heat 1000, energy 996 (jshell).
		BiogasEngineRule engine = engine();
		engine.fill(WATER, 10000, true);
		engine.setHeat(2000);
		engine.tick(true, 0, null);
		assertEquals(1997, engine.heat());
		int ticks = 1;
		while (!engine.shutdown()) {
			engine.tick(true, ticks, null);
			ticks++;
		}
		assertEquals(998, ticks);
		assertEquals(1000, engine.heat());
		assertEquals(996, engine.energy());
		assertEquals(4, engine.burnTime());
		assertEquals(9000, engine.fuelTank().amount());

		// Reheated by lava: the shutdown ends after 73 ticks at heat 1501 (jshell).
		engine.fill(LAVA, 1000, true);
		engine.tick(true, 998, null);
		assertEquals(1007, engine.heat());
		assertEquals(999, engine.heatingTank().amount());
		ticks = 1;
		while (engine.shutdown()) {
			engine.tick(true, 998 + ticks, null);
			ticks++;
		}
		assertEquals(73, ticks);
		assertEquals(1501, engine.heat());
		assertEquals(928, engine.heatingTank().amount());
		assertEquals(1068, engine.energy());
		assertEquals(932, engine.burnTime());
		assertEquals(8000, engine.fuelTank().amount());
	}

	@Test
	void lavaHeatsWhileShutDown() {
		BiogasEngineRule engine = engine();
		engine.fill(WATER, 1000, true);
		engine.fill(LAVA, 10, true);
		engine.setShutdown(true);
		engine.setHeat(0);
		engine.tick(true, 0, null);
		// At heat 0 nothing is lost: the first unit gives 8.
		assertEquals(8, engine.heat());
		assertEquals(9, engine.heatingTank().amount());
		run(engine, true, 9);
		// Then each tick: water not burning loses 4, the unit gives 8 (8 + 9 x 4).
		assertEquals(44, engine.heat());
		assertEquals(0, engine.heatingTank().amount());
		assertTrue(engine.shutdown());
		assertEquals(1000, engine.fuelTank().amount());
		// No lava left: water now loses 4 per tick.
		engine.tick(true, 10, null);
		assertEquals(40, engine.heat());
	}

	@Test
	void lavaAddsEightAndTheGainIsUncapped() {
		BiogasEngineRule engine = engine();
		engine.fill(BIOMASS, 1000, true);
		engine.fill(LAVA, 10, true);
		engine.setShutdown(true);
		engine.setHeat(1400);
		engine.tick(true, 0, null);
		// Biomass: not burning loses 2, gains 1, lava adds 8.
		assertEquals(1407, engine.heat());

		// Burning biomass at 2990: +3 -1 per tick, past the maximum (jshell: 3010 after 10 ticks).
		BiogasEngineRule hot = engine();
		hot.fuelTank().setFluid(BIOMASS);
		hot.setHeat(2990);
		hot.setBurnTime(100);
		run(hot, true, 10);
		assertEquals(3010, hot.heat());
		assertEquals(50, hot.energy());
		assertEquals(HeatStage.EXPLODING, hot.stage());
		assertEquals(0.0F, hot.pistonSpeed());
	}

	@Test
	void noHeatChangeAtOrBelowZero() {
		BiogasEngineRule engine = engine();
		engine.fill(WATER, 1000, true);
		engine.setHeat(-3);
		run(engine, false, 10);
		assertEquals(-3, engine.heat());
		engine.setHeat(1);
		engine.tick(false, 10, null);
		// Loses 4 from 1: below 0, no floor.
		assertEquals(-3, engine.heat());
	}
}
