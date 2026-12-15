package com.goodoldtimes.forestry.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The common Forestry engine rule through a bare kind, stepped tick by tick with no game. */
class ForestryEngineRuleTest {
	/** A receiver that records every delivery. */
	static final class FakeReceiver implements MjReceiver {
		final int min;
		final int max;
		final List<Float> amounts = new ArrayList<>();
		final List<MjSide> sides = new ArrayList<>();

		FakeReceiver(int min, int max) {
			this.min = min;
			this.max = max;
		}

		@Override
		public int minReceived() {
			return min;
		}

		@Override
		public int maxReceived() {
			return max;
		}

		@Override
		public void receive(float quantity, MjSide from) {
			amounts.add(quantity);
			sides.add(from);
		}
	}

	/** A kind with no update, heat or burn step of its own, and the call order recorded. */
	static final class BareEngine extends ForestryEngineRule {
		final List<String> calls = new ArrayList<>();

		@Override
		public int maxEnergy() {
			return 1000;
		}

		@Override
		public int maxExtracted() {
			return 100;
		}

		@Override
		public int maxHeat() {
			return 3000;
		}

		@Override
		public boolean burning() {
			return false;
		}

		@Override
		protected void update(boolean powered) {
			calls.add("update");
		}

		@Override
		protected void dissipateHeat(boolean powered) {
			calls.add("dissipate");
		}

		@Override
		protected void generateHeat(boolean powered) {
			calls.add("generate");
		}

		@Override
		protected void burn(boolean powered) {
			calls.add("burn");
		}
	}

	private static BareEngine engine(int energy) {
		BareEngine engine = new BareEngine();
		engine.setEnergy(energy);
		return engine;
	}

	@ParameterizedTest
	@CsvSource({
		"0, COOL, 0.03", "-500, COOL, 0.03", "749, COOL, 0.03", "750, WARMED_UP, 0.04",
		"1499, WARMED_UP, 0.04", "1500, OPERATING, 0.05", "2249, OPERATING, 0.05",
		"2250, OVERHEATING, 0.06", "3000, OVERHEATING, 0.06", "3001, EXPLODING, 0.0"})
	void stageFollowsHeat(int heat, HeatStage stage, float speed) {
		BareEngine engine = engine(0);
		engine.setHeat(heat);
		assertEquals(stage, engine.stage());
		assertEquals(speed, engine.pistonSpeed());
	}

	@ParameterizedTest
	@CsvSource({
		// energy, min, max, expected
		"50, 60, 500, 0",
		"500, 60, 500, 100",
		"500, 1, 30, 30",
		"40, 1, 500, 40",
		"100, 100, 100, 100"})
	void extractTakesTheSmallestLimit(int energy, int min, int max, int expected) {
		BareEngine engine = engine(energy);
		assertEquals(expected, engine.extract(min, max, false));
		assertEquals(energy, engine.energy());
		assertEquals(expected, engine.extract(min, max, true));
		assertEquals(energy - expected, engine.energy());
	}

	@Test
	void energyIsCappedAtTheMaximum() {
		BareEngine engine = engine(990);
		engine.addEnergy(50);
		assertEquals(1000, engine.energy());
	}

	@Test
	void theOwnStore() {
		BareEngine engine = engine(0);
		assertEquals(10, engine.buffer().minReceived());
		assertEquals(200, engine.buffer().maxReceived());
		assertEquals(10, engine.buffer().minActivation());
		assertEquals(100000, engine.buffer().capacity());
		assertEquals(0, engine.buffer().powerRequest());
		assertEquals(MjSide.WEST, engine.facing());
	}

	@ParameterizedTest
	@CsvSource({
		// received, energy after one tick, left in the store
		"100, 95, 0",
		"30, 28, 0",
		"250, 190, 50",
		"9, 0, 9"})
	void storeGivesNinetyFivePercent(int received, int energy, int left) {
		BareEngine engine = engine(0);
		engine.buffer().receive(received, MjSide.UP);
		engine.tick(false, 0, null);
		assertEquals(energy, engine.energy());
		assertEquals(left, engine.buffer().stored());
	}

	@Test
	void tickOrder() {
		BareEngine engine = engine(0);
		engine.tick(true, 0, null);
		assertEquals(List.of("update", "dissipate", "generate", "burn"), engine.calls);
	}

	@Test
	void strokeStartsOnlyPoweredWithATakingReceiver() {
		assertFalse(engine(500).tick(false, 0, new FakeReceiver(1, 1000)));
		assertFalse(engine(500).tick(true, 0, null));
		assertFalse(engine(500).tick(true, 0, new FakeReceiver(600, 1000)));
		assertFalse(engine(0).tick(true, 0, new FakeReceiver(0, 1000)));
		BareEngine engine = engine(500);
		assertTrue(engine.tick(true, 0, new FakeReceiver(1, 1000)));
		assertEquals(ForestryEngineRule.GOING, engine.strokePart());
		assertEquals(0.0F, engine.progress());
		assertEquals(500, engine.energy());
	}

	@Test
	void strokeDeliversPastTheMiddle() {
		// COOL: 0.03 per tick; the 17th sum after the start passes 0.5, the 34th reaches 1 (jshell).
		BareEngine engine = engine(500);
		FakeReceiver front = new FakeReceiver(1, 1000);
		assertTrue(engine.tick(true, 0, front));
		for (int t = 1; t <= 16; t++) {
			assertFalse(engine.tick(true, t, front));
		}
		assertTrue(front.amounts.isEmpty());
		engine.tick(true, 17, front);
		assertEquals(List.of(100.0F), front.amounts);
		assertEquals(List.of(MjSide.EAST), front.sides);
		assertEquals(400, engine.energy());
		assertEquals(ForestryEngineRule.RETURNING, engine.strokePart());
	}

	@Test
	void strokeEndsAtOne() {
		BareEngine engine = engine(500);
		FakeReceiver front = new FakeReceiver(1, 1000);
		engine.tick(true, 0, front);
		for (int t = 1; t <= 33; t++) {
			engine.tick(true, t, front);
		}
		assertEquals(ForestryEngineRule.RETURNING, engine.strokePart());
		engine.tick(true, 34, front);
		assertEquals(ForestryEngineRule.IDLE, engine.strokePart());
		assertEquals(0.0F, engine.progress());
		assertEquals(1, front.amounts.size());
		// Next tick a new stroke may start.
		assertTrue(engine.tick(true, 35, front));
	}

	@Test
	void hotterStrokeIsFaster() {
		// OVERHEATING: 0.06 per tick; delivery on the 9th sum, end on the 17th (jshell).
		BareEngine engine = engine(500);
		engine.setHeat(2500);
		FakeReceiver front = new FakeReceiver(1, 1000);
		engine.tick(true, 0, front);
		for (int t = 1; t <= 8; t++) {
			engine.tick(true, t, front);
		}
		assertTrue(front.amounts.isEmpty());
		engine.tick(true, 9, front);
		assertEquals(1, front.amounts.size());
		for (int t = 10; t <= 17; t++) {
			engine.tick(true, t, front);
		}
		assertEquals(ForestryEngineRule.IDLE, engine.strokePart());
	}

	@Test
	void runningStrokeEndsWithoutReceiver() {
		BareEngine engine = engine(500);
		engine.tick(true, 0, new FakeReceiver(1, 1000));
		for (int t = 1; t <= 34; t++) {
			engine.tick(false, t, null);
		}
		assertEquals(ForestryEngineRule.IDLE, engine.strokePart());
		assertEquals(500, engine.energy());
	}

	@Test
	void fuelTables() {
		assertEquals(new EngineFuels.ItemFuel(1, 5000), EngineFuels.item("good-old-times:peat"));
		assertEquals(new EngineFuels.ItemFuel(2, 6000), EngineFuels.item("good-old-times:bituminous_peat"));
		assertEquals(new EngineFuels.FluidFuel(1, 1000, 2), EngineFuels.fluid("minecraft:water"));
		assertEquals(new EngineFuels.FluidFuel(5, 10000, 1), EngineFuels.fluid("good-old-times:biomass"));
		assertNull(EngineFuels.fluid("minecraft:lava"));
		assertNull(EngineFuels.item(null));
		assertTrue(EngineFuels.isHeating("minecraft:lava"));
		assertEquals(8, EngineFuels.HEAT_PER_HEATING_UNIT);
		assertThrows(UnsupportedOperationException.class, () -> EngineFuels.ITEMS.put("x", null));
	}

	@Test
	void newLiquidFuels() {
		assertEquals(new EngineFuels.FluidFuel(2, 40000, 1), EngineFuels.fluid("good-old-times:milk"));
		assertEquals(new EngineFuels.FluidFuel(3, 10000, 1), EngineFuels.fluid("good-old-times:seed_oil"));
		assertEquals(new EngineFuels.FluidFuel(1, 10000, 1), EngineFuels.fluid("good-old-times:honey"));
		assertNull(EngineFuels.fluid("good-old-times:apple_juice"));
	}
}
