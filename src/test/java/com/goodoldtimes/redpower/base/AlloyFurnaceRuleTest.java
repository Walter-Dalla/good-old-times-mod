package com.goodoldtimes.redpower.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The alloy furnace's fire and progress; the counters were stepped from the original's statements. */
class AlloyFurnaceRuleTest {
	/** A furnace whose recipe takes one input and makes one output, in a stack of up to 64. */
	private static final class Furnace implements AlloyFurnaceRule.Host {
		private int inputs;
		private int output;
		private int fuels;
		private final int fuelTicks;
		private int smelted;

		private Furnace(int inputs, int fuels, int fuelTicks) {
			this.inputs = inputs;
			this.fuels = fuels;
			this.fuelTicks = fuelTicks;
		}

		@Override
		public boolean canSmelt() {
			return inputs > 0 && output < 64;
		}

		@Override
		public int takeFuel() {
			if (fuels == 0) {
				return 0;
			}
			fuels--;
			return fuelTicks;
		}

		@Override
		public void smelt() {
			inputs--;
			output++;
			smelted++;
		}
	}

	private final AlloyFurnaceRule rule = new AlloyFurnaceRule();

	/** Runs {@code ticks} ticks and returns how many of them changed the lit state. */
	private int run(Furnace furnace, int ticks) {
		int changes = 0;
		for (int i = 0; i < ticks; i++) {
			if (rule.tick(furnace)) {
				changes++;
			}
		}
		return changes;
	}

	private void assertState(int totalBurn, int burnTime, int cookTime, boolean active) {
		assertEquals(totalBurn, rule.totalBurn(), "total burn");
		assertEquals(burnTime, rule.burnTime(), "burn time");
		assertEquals(cookTime, rule.cookTime(), "cook time");
		assertEquals(active, rule.active(), "active");
	}

	@Test
	void startsCold() {
		assertState(0, 0, 0, false);
		assertEquals(0, rule.burnScaled(14));
		assertEquals(0, rule.cookScaled(24));
		assertEquals(200, AlloyFurnaceRule.COOK_TICKS);
		assertEquals(13, AlloyFurnaceRule.LIGHT);
	}

	@Test
	void anOperationEndsOnTheTwoHundredthTick() {
		Furnace furnace = new Furnace(5, 1, 1600);
		assertEquals(1, run(furnace, 199));
		assertEquals(0, furnace.smelted);
		run(furnace, 1);
		assertEquals(1, furnace.smelted);
		assertEquals(0, rule.cookTime());
	}

	@Test
	void aFuelOf1600SmeltsExactlyEightOperations() {
		Furnace furnace = new Furnace(64, 1, 1600);
		assertEquals(1, run(furnace, 1600));
		assertEquals(8, furnace.smelted);
		assertState(1600, 1, 0, true);

		assertTrue(rule.tick(furnace));
		assertFalse(rule.active());
		run(furnace, 1000);
		assertEquals(8, furnace.smelted);
	}

	@Test
	void theNinthOperationTakesANewFuel() {
		Furnace furnace = new Furnace(64, 2, 1600);
		run(furnace, 1600);
		assertEquals(8, furnace.smelted);
		assertEquals(1, furnace.fuels);

		run(furnace, 1);
		assertEquals(0, furnace.fuels);
		assertState(1600, 1600, 1, true);
		run(furnace, 199);
		assertEquals(9, furnace.smelted);
		assertState(1600, 1401, 0, true);
	}

	@Test
	void noFuelIsTakenWithoutAMatch() {
		Furnace furnace = new Furnace(0, 1, 1600);
		assertEquals(0, run(furnace, 10));
		assertEquals(1, furnace.fuels);
		assertState(0, 0, 0, false);
	}

	@Test
	void noFuelIsTakenWithTheOutputFull() {
		Furnace furnace = new Furnace(5, 1, 1600);
		furnace.output = 64;
		assertEquals(0, run(furnace, 10));
		assertEquals(1, furnace.fuels);
		assertState(0, 0, 0, false);
	}

	@Test
	void theProgressIsLostWhenTheInputLeaves() {
		Furnace furnace = new Furnace(5, 1, 1600);
		run(furnace, 150);
		assertState(1600, 1451, 150, true);

		furnace.inputs = 0;
		run(furnace, 1);
		assertState(1600, 1450, 0, true);

		furnace.inputs = 5;
		run(furnace, 1);
		assertState(1600, 1449, 1, true);
	}

	@Test
	void theProgressIsLostInTheTickTheFireEnds() {
		Furnace furnace = new Furnace(5, 1, 300);
		run(furnace, 300);
		assertEquals(1, furnace.smelted);
		assertState(300, 1, 100, true);

		assertTrue(rule.tick(furnace));
		assertEquals(0, rule.burnTime());
		assertEquals(0, rule.cookTime());
		assertFalse(rule.active());
	}

	@Test
	void aNewFuelInTheTickTheFireEndsKeepsTheBlockLit() {
		Furnace furnace = new Furnace(5, 2, 300);
		run(furnace, 300);
		assertState(300, 1, 100, true);

		assertFalse(rule.tick(furnace));
		assertState(300, 300, 101, true);
		assertEquals(0, run(furnace, 99));
		assertEquals(2, furnace.smelted);
		assertState(300, 201, 0, true);
	}

	@Test
	void restoredCountersContinueTheOperation() {
		Furnace furnace = new Furnace(5, 1, 1600);
		run(furnace, 150);

		AlloyFurnaceRule loaded = new AlloyFurnaceRule();
		loaded.restore(rule.totalBurn(), rule.burnTime(), rule.cookTime(), rule.active());
		for (int i = 0; i < 49; i++) {
			assertFalse(loaded.tick(furnace));
		}
		assertEquals(199, loaded.cookTime());
		assertEquals(0, furnace.smelted);

		loaded.tick(furnace);
		assertEquals(1, furnace.smelted);
		assertEquals(0, loaded.cookTime());
		assertEquals(1401, loaded.burnTime());
		assertTrue(loaded.active());
	}

	@Test
	void gauges() {
		rule.restore(1600, 1451, 150, true);
		assertEquals(12, rule.burnScaled(14));
		assertEquals(18, rule.cookScaled(24));
		rule.restore(1600, 1402, 199, true);
		assertEquals(23, rule.cookScaled(24));
	}
}
