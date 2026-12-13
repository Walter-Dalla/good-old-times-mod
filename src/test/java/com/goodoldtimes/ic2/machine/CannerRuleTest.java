package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The canning machine in food mode and in fuel mode. Fuel numbers stepped from the original's
 * statements in jshell.
 */
class CannerRuleTest {
	private static final int BREAD_HUNGER = 5;

	private int explosions;
	private final CannerRule canner = new CannerRule(() -> explosions++);
	private boolean active;
	private int foods;
	private int foodValue;
	private int cans;
	private int filled;
	private int outputMax = 64;
	private int redstone;
	private int feeds;

	private final ProcessCycle.Work work = new ProcessCycle.Work() {
		@Override
		public boolean canWork() {
			return CannerRule.canWork(foods > 0 ? foodValue : 0, cans, outputMax - filled);
		}

		@Override
		public boolean feed() {
			if (redstone == 0) {
				return false;
			}
			redstone--;
			feeds++;
			return true;
		}

		@Override
		public void finish() {
			foods--;
			cans -= foodValue;
			filled += foodValue;
		}
	};

	private void tick() {
		active = canner.tick(active, foods > 0 ? foodValue : 0, work);
	}

	@ParameterizedTest
	@CsvSource({"1, 1", "2, 1", "3, 2", "5, 3", "8, 4", "20, 10"})
	void foodValueIsHalfTheHungerRoundedUp(int hunger, int value) {
		assertEquals(value, CannerRule.foodValue(hunger));
	}

	@Test
	void numbers() {
		assertEquals(6, CannerRule.CAKE_FOOD_VALUE);
		assertEquals(631, canner.buffer().ceiling());
		canner.buffer().setEnergy(599);
		assertTrue(canner.buffer().demands());
		canner.buffer().setEnergy(600);
		assertFalse(canner.buffer().demands());
		canner.buffer().inject(33);
		assertEquals(1, explosions);
	}

	@Test
	void itNeedsTheCansAndRoomInTheOutput() {
		assertTrue(CannerRule.canWork(3, 3, 3));
		assertFalse(CannerRule.canWork(3, 2, 3));
		assertFalse(CannerRule.canWork(3, 3, 2));
		assertFalse(CannerRule.canWork(0, 64, 64));
	}

	@Test
	void aBreadTakesFiftyTicksPerFoodValue() {
		foods = 1;
		foodValue = CannerRule.foodValue(BREAD_HUNGER);
		cans = 10;
		canner.buffer().setEnergy(CannerRule.STORAGE);
		int start = canner.buffer().energy();

		int ticks = 0;
		while (filled == 0 && ticks < 10_000) {
			tick();
			ticks++;
		}

		// The doc: 3 × 50 ticks of work, the finish on the next tick.
		assertEquals(CannerRule.ticks(foodValue) + 1, ticks);
		assertEquals(foodValue, filled);
		assertEquals(10 - foodValue, cans);
		assertEquals(0, foods);
		// The finishing tick still lights the machine for one more EU, then it goes dark.
		assertTrue(active);
		assertEquals(1, canner.progress());
		assertEquals(CannerRule.ticks(foodValue) + 1, start - canner.buffer().energy());
		tick();
		assertFalse(active);
		assertEquals(0, canner.progress());
	}

	@Test
	void missingEnergyPausesMissingFoodResets() {
		foods = 1;
		foodValue = 2;
		cans = 2;
		canner.buffer().setEnergy(30);
		for (int i = 0; i < 30; i++) {
			tick();
		}
		assertEquals(30, canner.progress());

		tick();
		assertFalse(active);
		assertEquals(30, canner.progress());

		foods = 0;
		tick();
		assertEquals(0, canner.progress());
	}

	@Test
	void redstoneAddsTheCeilingOnlyWithWork() {
		redstone = 2;
		tick();
		assertEquals(0, feeds);

		foods = 1;
		foodValue = 1;
		cans = 1;
		tick();
		assertEquals(1, feeds);
		assertEquals(canner.buffer().ceiling() - CannerRule.ENERGY_PER_TICK, canner.buffer().energy());
	}

	// Fuel mode.

	private final Deque<CannerRule.Fuel> fuels = new ArrayDeque<>();
	private boolean outputFull;
	/** Value of the filled can or fuel given to the jetpack, -1 before the filling ends. */
	private int filledWith = -1;

	private final CannerRule.FuelWork fuelWork = new CannerRule.FuelWork() {
		@Override
		public boolean canWork() {
			return !fuels.isEmpty() && fuels.peek().value(canner.fuelGathered()) > 0 && !outputFull;
		}

		@Override
		public boolean feed() {
			return work.feed();
		}

		@Override
		public int take(int gathered) {
			return fuels.pop().value(gathered);
		}

		@Override
		public void fill(int gathered) {
			filledWith = gathered;
			outputFull = true;
		}
	};

	private void fuelTick() {
		active = canner.fuelTick(active, fuelWork);
	}

	/** Ticks until the filling ends, at most 10 000. */
	private int fillTicks() {
		int ticks = 0;
		while (filledWith < 0 && ticks < 10_000) {
			fuelTick();
			ticks++;
		}
		return ticks;
	}

	@Test
	void fuelValues() {
		assertEquals(2548, CannerRule.Fuel.COALFUEL_CELL.value(0));
		assertEquals(868, CannerRule.Fuel.BIOFUEL_CELL.value(5000));
		assertEquals(0, CannerRule.Fuel.REDSTONE.value(0));
		assertEquals(509, CannerRule.Fuel.REDSTONE.value(2548));
		assertEquals(917, CannerRule.Fuel.GLOWSTONE_DUST.value(3057));
		assertEquals(1589, CannerRule.Fuel.GUNPOWDER.value(3974));
		assertEquals(CannerRule.FUEL_TICKS, CannerRule.ticks(CannerRule.Mode.FUEL, 0));
		assertEquals(150, CannerRule.ticks(CannerRule.Mode.FOOD, 3));
		assertEquals(0, CannerRule.ticks(CannerRule.Mode.NONE, 3));
	}

	@Test
	void sixCoalfuelCellsFillACanOnTick601() {
		fuels.addAll(List.of(CannerRule.Fuel.COALFUEL_CELL, CannerRule.Fuel.COALFUEL_CELL, CannerRule.Fuel.COALFUEL_CELL,
				CannerRule.Fuel.COALFUEL_CELL, CannerRule.Fuel.COALFUEL_CELL, CannerRule.Fuel.COALFUEL_CELL));
		canner.buffer().setEnergy(CannerRule.STORAGE);

		assertEquals(601, fillTicks());
		assertEquals(15288, filledWith);
		assertTrue(fuels.isEmpty());
		assertEquals(0, canner.buffer().energy());
		assertEquals(0, canner.progress());
		assertEquals(0, canner.fuelGathered());
		assertFalse(active);
	}

	@Test
	void boostersAddAShareOfWhatIsGathered() {
		fuels.addAll(List.of(CannerRule.Fuel.COALFUEL_CELL, CannerRule.Fuel.REDSTONE, CannerRule.Fuel.GLOWSTONE_DUST,
				CannerRule.Fuel.GUNPOWDER, CannerRule.Fuel.GUNPOWDER, CannerRule.Fuel.GUNPOWDER));
		canner.buffer().setEnergy(CannerRule.STORAGE);
		for (int i = 0; i < 150; i++) {
			fuelTick();
		}
		// The coalfuel cell on tick 101; the redstone waits for tick 201.
		assertEquals(2548, canner.fuelGathered());

		assertEquals(601, 150 + fillTicks());
		assertEquals(10903, filledWith);
	}

	@Test
	void aBoosterAloneDoesNotStart() {
		fuels.add(CannerRule.Fuel.REDSTONE);
		canner.buffer().setEnergy(CannerRule.STORAGE);
		for (int i = 0; i < 10; i++) {
			fuelTick();
		}
		assertEquals(0, canner.progress());
		assertEquals(CannerRule.STORAGE, canner.buffer().energy());
		assertFalse(active);
	}

	@Test
	void runningOutOfFuelKeepsProgressAndFuel() {
		fuels.addAll(List.of(CannerRule.Fuel.COALFUEL_CELL, CannerRule.Fuel.BIOFUEL_CELL));
		canner.buffer().setEnergy(CannerRule.STORAGE);
		for (int i = 0; i < 300; i++) {
			fuelTick();
		}
		// The tick that takes the second cell still works once.
		assertEquals(201, canner.progress());
		assertEquals(3416, canner.fuelGathered());
		assertEquals(CannerRule.STORAGE - 201, canner.buffer().energy());
		assertFalse(active);

		fuels.addAll(List.of(CannerRule.Fuel.BIOFUEL_CELL, CannerRule.Fuel.BIOFUEL_CELL, CannerRule.Fuel.BIOFUEL_CELL,
				CannerRule.Fuel.BIOFUEL_CELL));
		assertEquals(700, 300 + fillTicks());
		assertEquals(6888, filledWith);
	}

	@Test
	void aFullOutputPausesTheFilling() {
		fuels.add(CannerRule.Fuel.COALFUEL_CELL);
		outputFull = true;
		canner.setProgress(100);
		canner.setFuelGathered(500);
		canner.buffer().setEnergy(CannerRule.STORAGE);
		fuelTick();
		assertEquals(100, canner.progress());
		assertEquals(500, canner.fuelGathered());
		assertEquals(1, fuels.size());
	}

	@Test
	void foodModeWithoutWorkClearsTheFuelGathered() {
		canner.setProgress(250);
		canner.setFuelGathered(3000);
		tick();
		assertEquals(0, canner.progress());
		assertEquals(0, canner.fuelGathered());
	}

	/** 1.95b's quirk: energy gone on a step keeps the progress there, and each tick takes one more item. */
	@Test
	void energyGoneOnAStepTakesAnItemEachTick() {
		fuels.add(CannerRule.Fuel.COALFUEL_CELL);
		for (int i = 0; i < 5; i++) {
			fuels.add(CannerRule.Fuel.BIOFUEL_CELL);
		}
		canner.buffer().setEnergy(200);
		for (int i = 0; i < 200; i++) {
			fuelTick();
		}
		assertEquals(200, canner.progress());
		assertEquals(2548, canner.fuelGathered());
		assertEquals(5, fuels.size());

		fuelTick();
		assertEquals(3416, canner.fuelGathered());
		assertEquals(4, fuels.size());
		assertFalse(active);
		fuelTick();
		assertEquals(4284, canner.fuelGathered());
		for (int i = 0; i < 10; i++) {
			fuelTick();
		}
		assertEquals(200, canner.progress());
		assertEquals(6888, canner.fuelGathered());
		assertTrue(fuels.isEmpty());
		assertEquals(-1, filledWith);
	}

	// Foam mode. Numbers stepped from the original's statements in jshell.

	private int packDamage;
	private int pellets;
	private boolean packInSlot = true;
	/** Damage of the pack in the output, -1 while the output is empty. */
	private int outputDamage = -1;

	private final ProcessCycle.Work foamWork = new ProcessCycle.Work() {
		@Override
		public boolean canWork() {
			return packInSlot && CannerRule.canFoam(packDamage, pellets, outputDamage < 0);
		}

		@Override
		public boolean feed() {
			return false;
		}

		@Override
		public void finish() {
			pellets--;
			packDamage = CannerRule.foamRepaired(packDamage);
			if (CannerRule.foamLeaves(packDamage, pellets)) {
				packInSlot = false;
				outputDamage = packDamage;
			}
		}
	};

	private void foamTick() {
		active = canner.foamTick(active, foamWork);
	}

	/** Ticks until the pack reaches the output, at most {@code limit}. */
	private int foamUntilOutput(int limit) {
		int ticks = 0;
		while (outputDamage < 0 && ticks < limit) {
			foamTick();
			ticks++;
		}
		return ticks;
	}

	@Test
	void foamModeRefillsTheSprayerFromOnePellet() {
		// One pellet takes 2 off the damage; with no pellet left the item leaves for the output.
		packDamage = 100;
		pellets = 1;
		canner.buffer().setEnergy(CannerRule.STORAGE);

		assertEquals(51, foamUntilOutput(10_000));
		assertEquals(98, outputDamage);
		assertEquals(0, pellets);
		assertEquals(549, canner.buffer().energy());
		assertTrue(active);
		foamTick();
		assertFalse(active);
		assertEquals(0, canner.progress());
	}

	@Test
	void foamModeRefillsTheCfPackOnePelletEveryFiftyTicks() {
		packDamage = 259;
		pellets = 3;
		canner.buffer().setEnergy(CannerRule.STORAGE);

		assertEquals(151, foamUntilOutput(10_000));
		assertEquals(253, outputDamage);
		assertEquals(0, pellets);
		assertEquals(449, canner.buffer().energy());
	}

	@Test
	void foamModeStopsWhenThePackIsWhole() {
		packDamage = 7;
		pellets = 10;
		canner.buffer().setEnergy(CannerRule.STORAGE);

		assertEquals(151, foamUntilOutput(10_000));
		assertEquals(1, outputDamage);
		assertEquals(7, pellets);
	}

	@Test
	void anEmptyCfPackTakes129Pellets() {
		packDamage = 259;
		pellets = 200;
		int ticks = 0;
		while (outputDamage < 0 && ticks < 100_000) {
			canner.buffer().setEnergy(CannerRule.STORAGE);
			foamTick();
			ticks++;
		}
		assertEquals(6451, ticks);
		assertEquals(1, outputDamage);
		assertEquals(71, pellets);
	}

	@Test
	void foamModeNeedsDamageAbove2APelletAndAnEmptyOutput() {
		assertTrue(CannerRule.canFoam(3, 1, true));
		assertFalse(CannerRule.canFoam(2, 1, true));
		assertFalse(CannerRule.canFoam(3, 0, true));
		assertFalse(CannerRule.canFoam(3, 1, false));
		assertEquals(CannerRule.FOAM_TICKS, CannerRule.ticks(CannerRule.Mode.FOAM, 0));
	}

	@Test
	void foamModeWithoutPelletsResetsTheProgress() {
		packDamage = 100;
		pellets = 1;
		canner.buffer().setEnergy(CannerRule.STORAGE);
		for (int i = 0; i < 30; i++) {
			foamTick();
		}
		assertEquals(30, canner.progress());
		pellets = 0;
		foamTick();
		assertFalse(active);
		assertEquals(0, canner.progress());
	}
}
