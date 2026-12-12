package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The canning machine in food mode. */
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
}
