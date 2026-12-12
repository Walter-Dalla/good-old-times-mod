package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The iron furnace's fuel and progress. */
class IronFurnaceRuleTest {
	private final IronFurnaceRule furnace = new IronFurnaceRule();
	private int inputs;
	private int fuelItems;
	private int fuelTicks;
	private int smelted;

	private boolean tick() {
		return furnace.tick(() -> inputs > 0, () -> {
			if (fuelItems == 0) {
				return 0;
			}
			fuelItems--;
			return fuelTicks;
		}, () -> {
			inputs--;
			smelted++;
		});
	}

	@Test
	void oneFuelOf1600TicksSmeltsTenItems() {
		inputs = 64;
		fuelItems = 1;
		fuelTicks = 1600;

		int ticks = 0;
		boolean burning = tick();
		ticks++;
		while (burning && ticks < 100_000) {
			burning = tick();
			ticks++;
		}

		// The doc: 1600 ÷ 160.
		assertEquals(1600 / IronFurnaceRule.TICKS, smelted);
		assertEquals(10, smelted);
		assertEquals(1600, ticks);
		assertEquals(0, fuelItems);
		assertEquals(0, furnace.progress());
	}

	@Test
	void noFuelIsTakenWithoutWork() {
		fuelItems = 1;
		fuelTicks = 1600;
		assertFalse(tick());
		assertEquals(1, fuelItems);
	}

	@Test
	void fuelBurnsAwayWithoutWorkAndTheProgressResets() {
		inputs = 1;
		fuelItems = 1;
		fuelTicks = IronFurnaceRule.LAVA_BUCKET_FUEL;
		for (int i = 0; i < 50; i++) {
			assertTrue(tick());
		}
		assertEquals(50, furnace.progress());
		assertEquals(IronFurnaceRule.LAVA_BUCKET_FUEL, furnace.maxFuel());

		inputs = 0;
		assertTrue(tick());
		assertEquals(0, furnace.progress());
		assertEquals(IronFurnaceRule.LAVA_BUCKET_FUEL - 51, furnace.fuel());
	}

	@Test
	void numbers() {
		assertEquals(160, IronFurnaceRule.TICKS);
		assertEquals(2000, IronFurnaceRule.LAVA_BUCKET_FUEL);
	}
}
