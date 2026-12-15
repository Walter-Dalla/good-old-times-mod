package com.goodoldtimes.buildcraft.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The combustion engine stepped tick by tick with no game. The expected numbers come from
 * stepping the reference statements one tick at a time.
 */
class CombustionEngineRuleTest {
	private static final Consumer<CombustionEngineRule> NO_BUCKET = engine -> {};

	/** A receiver that takes anything and counts nothing. */
	private static final MjReceiver FRONT = new MjReceiver() {
		@Override
		public int minReceived() {
			return 1;
		}

		@Override
		public int maxReceived() {
			return 100;
		}

		@Override
		public void receive(float quantity, MjSide from) {
		}
	};

	private final List<Integer> explosions = new ArrayList<>();

	private CombustionEngineRule engine() {
		return new CombustionEngineRule(explosions::add, NO_BUCKET);
	}

	@Test
	void theNumbersOfTheKind() {
		CombustionEngineRule engine = engine();
		assertEquals(100000, engine.maxEnergy());
		assertEquals(500, engine.maxExtracted());
		assertEquals(2000, engine.maxReceived());
		assertEquals(8, engine.explosionRange());
		assertEquals(0.04F, engine.pistonSpeed());
		engine.setHeat(80000);
		assertEquals(0.07F, engine.pistonSpeed());
	}

	@ParameterizedTest
	@CsvSource({"LAVA, 1, 20000", "OIL, 2, 10000", "FUEL, 5, 50000", "BIOFUEL, 5, 40000"})
	void fuelNumbers(EngineFuel fuel, int perTick, int total) {
		assertEquals(perTick, fuel.perTick());
		assertEquals(total, fuel.totalBurningTime());
	}

	@ParameterizedTest
	@CsvSource({"LAVA, 21", "OIL, 22", "FUEL, 255", "BIOFUEL, 205"})
	void oneUnitOfEachFuel(EngineFuel fuel, int expected) {
		CombustionEngineRule engine = engine();
		assertEquals(1, engine.fillFuel(fuel, 1, true));

		for (long time = 1; time < 200; time++) {
			engine.tick(true, time, null);
		}

		// stepped: the tick that spends the unit plus total / 1000 burn ticks
		assertEquals(expected, engine.energy());
		assertEquals(expected, engine.heat());
		assertEquals(0, engine.fuelQty());
		assertEquals(0, engine.burnTime());
		assertFalse(engine.burning());
		assertEquals(fuel, engine.fuel());
	}

	/** Heat and energy are put back to 0 each tick: no explosion and no cap gets in the way of the count. */
	@Test
	void biofuelBurnsFortyThousandTicksABucket() {
		CombustionEngineRule engine = engine();
		assertEquals(1000, engine.fillFuel(EngineFuel.BIOFUEL, CombustionEngineRule.BUCKET, true));

		int spending = 0;
		int burning = 0;
		int energy = 0;
		for (long time = 1; time <= 60000; time++) {
			int fuelBefore = engine.fuelQty();
			int burnBefore = engine.burnTime();
			engine.tick(true, time, null);
			if (engine.fuelQty() < fuelBefore) {
				spending++;
			} else if (engine.burnTime() < burnBefore) {
				burning++;
			}
			energy += engine.energy();
			engine.setEnergy(0);
			engine.setHeat(0);
		}

		// stepped: 1000 ticks that spend a unit, 40000 that burn it, 5 MJ in each
		assertEquals(1000, spending);
		assertEquals(40000, burning);
		assertEquals(205000, energy);
		assertEquals(List.of(), explosions);
	}

	@Test
	void aSecondKindIsRefusedUntilTheTankIsEmpty() {
		CombustionEngineRule engine = engine();
		assertNull(engine.fuel());
		assertEquals(1000, engine.fillFuel(EngineFuel.LAVA, 1000, true));
		assertEquals(0, engine.fillFuel(EngineFuel.OIL, 1000, true));
		assertEquals(0, engine.fillFuel(EngineFuel.OIL, 1000, false));
		assertEquals(EngineFuel.LAVA, engine.fuel());

		engine.setFuelQty(0);
		assertEquals(1000, engine.fillFuel(EngineFuel.OIL, 1000, false));
		assertEquals(EngineFuel.LAVA, engine.fuel());
		assertEquals(1000, engine.fillFuel(EngineFuel.OIL, 1000, true));
		assertEquals(EngineFuel.OIL, engine.fuel());
		assertEquals(1000, engine.fuelQty());
	}

	@Test
	void theTanksTakeWhatFits() {
		CombustionEngineRule engine = engine();
		engine.setFuelQty(9500);
		engine.setFuel(EngineFuel.FUEL);
		assertEquals(500, engine.fillFuel(EngineFuel.FUEL, 1000, false));
		assertEquals(9500, engine.fuelQty());
		assertEquals(500, engine.fillFuel(EngineFuel.FUEL, 1000, true));
		assertEquals(10000, engine.fuelQty());

		assertEquals(1000, engine.fillCoolant(1000, true));
		engine.setCoolantQty(9800);
		assertEquals(200, engine.fillCoolant(1000, true));
		assertEquals(10000, engine.coolantQty());
		assertEquals(14, engine.scaledFuel(14));
		assertEquals(7, engine.scaledCoolant(7));
		engine.setCoolantQty(5000);
		assertEquals(7, engine.scaledCoolant(14));
	}

	@Test
	void theBucketCallbackRunsEveryTick() {
		int[] calls = new int[1];
		CombustionEngineRule engine = new CombustionEngineRule(explosions::add, rule -> {
			calls[0]++;
			if (rule.fillFuel(EngineFuel.OIL, CombustionEngineRule.BUCKET, false) == CombustionEngineRule.BUCKET) {
				rule.fillFuel(EngineFuel.OIL, CombustionEngineRule.BUCKET, true);
			}
		});
		engine.setFuelQty(8500);
		engine.setFuel(EngineFuel.OIL);

		engine.tick(false, 1, null);
		assertEquals(9500, engine.fuelQty());
		engine.tick(false, 2, null);
		assertEquals(9500, engine.fuelQty());
		assertEquals(2, calls[0]);
	}

	@Test
	void theCoolantHoldsTheHeatThenItClimbsToTheExplosion() {
		CombustionEngineRule engine = engine();
		engine.fillFuel(EngineFuel.FUEL, 10000, true);
		engine.fillCoolant(100, true);
		engine.setHeat(48990);
		long coolantGone = -1;
		long firstExplosion = -1;

		for (long time = 1; time < 20000 && firstExplosion < 0; time++) {
			engine.tick(true, time, null);
			if (engine.coolantQty() > 0) {
				assertTrue(engine.heat() <= 49005, "heat " + engine.heat() + " at " + time);
			} else if (coolantGone < 0) {
				coolantGone = time;
			}
			if (!explosions.isEmpty()) {
				firstExplosion = time;
			}
		}

		assertEquals(23, coolantGone);
		assertEquals(10224, firstExplosion);
		assertEquals(List.of(8), explosions);
		assertEquals(EnergyStage.EXPLOSION, engine.stage());
	}

	@Test
	void aPowerCutStartsAPenaltyThatCountsOnlyFromHeatZero() {
		CombustionEngineRule engine = engine();
		engine.fillFuel(EngineFuel.LAVA, 1000, true);
		engine.tick(true, 1, null);
		assertTrue(engine.lastPowered());
		engine.setHeat(25);

		engine.tick(false, 2, null);
		assertEquals(15, engine.heat());
		assertEquals(600, engine.penaltyCooling());
		assertFalse(engine.active());
		engine.tick(false, 3, null);
		assertEquals(5, engine.heat());
		assertEquals(600, engine.penaltyCooling());
		engine.tick(false, 4, null);
		assertEquals(-5, engine.heat());
		assertEquals(599, engine.penaltyCooling());
		for (long time = 5; time < 8; time++) {
			engine.tick(false, time, null);
		}
		assertEquals(596, engine.penaltyCooling());

		// power back: no burn and no stroke while the penalty lasts
		long firstStroke = -1;
		for (long time = 8; time < 603; time++) {
			if (engine.tick(true, time, FRONT)) {
				firstStroke = time;
			}
			assertFalse(engine.active());
			assertFalse(engine.burning());
		}
		assertEquals(-1, firstStroke);
		assertEquals(20, engine.burnTime());
		assertEquals(-5, engine.heat());
		assertEquals(1, engine.penaltyCooling());

		// tick 603: the penalty reaches 0 in the update, so the same tick strokes and burns
		assertTrue(engine.tick(true, 603, FRONT));
		assertEquals(0, engine.penaltyCooling());
		assertTrue(engine.active());
		assertEquals(19, engine.burnTime());
		assertEquals(-4, engine.heat());
	}

	@ParameterizedTest
	@CsvSource({
		"0, BLUE", "25000, BLUE", "25001, GREEN", "50000, GREEN", "50001, YELLOW",
		"75000, YELLOW", "75001, RED", "100000, RED", "100001, EXPLOSION"})
	void stageBordersOnHeat(int heat, EnergyStage stage) {
		CombustionEngineRule engine = engine();
		engine.setEnergy(100000);
		engine.setHeat(heat);
		assertEquals(stage, engine.stage());
	}

	@Test
	void fullEnergyWithLowHeatDoesNotExplode() {
		CombustionEngineRule engine = engine();
		engine.setEnergy(100000);
		engine.addEnergy(5);
		assertEquals(List.of(), explosions);
		assertEquals(100000, engine.energy());
	}
}
