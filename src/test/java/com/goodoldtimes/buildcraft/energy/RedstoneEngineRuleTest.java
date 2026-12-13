package com.goodoldtimes.buildcraft.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The common engine rule through the redstone engine, stepped tick by tick with no game. */
class RedstoneEngineRuleTest {
	/** A receiver that records every delivery. */
	static final class FakeReceiver implements MjReceiver {
		final int min;
		final int max;
		final List<Float> amounts = new ArrayList<>();
		final List<MjSide> sides = new ArrayList<>();
		final List<Long> times = new ArrayList<>();
		long now;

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
			times.add(now);
		}
	}

	private final List<Integer> explosions = new ArrayList<>();

	private RedstoneEngineRule engine(int energy) {
		RedstoneEngineRule engine = new RedstoneEngineRule(explosions::add);
		engine.setEnergy(energy);
		return engine;
	}

	@ParameterizedTest
	@CsvSource({
		"0, BLUE", "250, BLUE", "251, GREEN", "500, GREEN", "501, YELLOW",
		"750, YELLOW", "751, RED", "1000, RED", "1001, EXPLOSION"})
	void stageBorders(int energy, EnergyStage stage) {
		assertEquals(stage, engine(energy).stage());
	}

	@ParameterizedTest
	@CsvSource({"100, 0.01", "300, 0.02", "600, 0.04", "800, 0.08", "1001, 0.0"})
	void pistonSpeedByStage(int energy, float speed) {
		assertEquals(speed, engine(energy).pistonSpeed());
	}

	@Test
	void theNumbersOfTheKind() {
		RedstoneEngineRule engine = engine(0);
		assertEquals(1000, engine.maxEnergy());
		assertEquals(1, engine.maxExtracted());
		assertEquals(50, engine.maxReceived());
		assertEquals(1, engine.explosionRange());
		assertEquals(1, engine.buffer().minReceived());
		assertEquals(50, engine.buffer().maxReceived());
		assertEquals(1, engine.buffer().minActivation());
		assertEquals(1000, engine.buffer().capacity());
	}

	@Test
	void engineRequestsNoPower() {
		assertEquals(0, engine(0).buffer().powerRequest());
	}

	@Test
	void poweredGainsOneOnlyAtAMultipleOf20() {
		RedstoneEngineRule engine = engine(10);
		engine.tick(true, 19, null);
		assertEquals(10, engine.energy());
		engine.tick(true, 20, null);
		assertEquals(11, engine.energy());
		engine.tick(true, 21, null);
		assertEquals(11, engine.energy());
		engine.tick(true, 40, null);
		assertEquals(12, engine.energy());
		assertTrue(engine.burning());
	}

	@Test
	void unpoweredLosesOnePerTickDownToOneAndGainsNothing() {
		RedstoneEngineRule engine = engine(5);
		int[] expected = {4, 3, 2, 1, 1, 1};
		for (int tick = 0; tick < expected.length; tick++) {
			engine.tick(false, 20 * (tick + 1), null);
			assertEquals(expected[tick], engine.energy());
		}
		assertFalse(engine.burning());
	}

	@Test
	void thePoweredGainNeitherExplodesNorCaps() {
		RedstoneEngineRule engine = engine(1000);
		engine.tick(true, 20, null);
		assertEquals(1001, engine.energy());
		assertEquals(List.of(), explosions);
	}

	@Test
	void aFullStrokeDeliversOnceAtTheFirstTickPastTheMiddleAndEndsAtOne() {
		RedstoneEngineRule engine = engine(100);
		engine.setFacing(MjSide.NORTH);
		FakeReceiver front = new FakeReceiver(1, 50);
		List<Long> starts = new ArrayList<>();
		long resetAt = -1;

		// world ticks 1 to 103; the energy stays blue (0.01 per tick)
		for (long time = 1; time < 104; time++) {
			front.now = time;
			if (engine.tick(true, time, front)) {
				starts.add(time);
			}
			if (resetAt < 0 && time > 1 && engine.strokePart() == EngineRule.IDLE) {
				resetAt = time;
			}
		}

		// stepped: start at 1, 51 additions of 0.01F pass 0.5 at tick 52, 101 reach 1 at tick 102
		assertEquals(List.of(1L, 103L), starts);
		assertEquals(List.of(52L), front.times);
		assertEquals(List.of(1F), front.amounts);
		assertEquals(List.of(MjSide.SOUTH), front.sides);
		assertEquals(102, resetAt);
		// 100 + 5 gains (ticks 20..100) - 1 delivered
		assertEquals(104, engine.energy());
	}

	@Test
	void noStrokeWithoutAReceiverInFront() {
		RedstoneEngineRule engine = engine(100);
		for (long time = 1; time < 200; time++) {
			assertFalse(engine.tick(true, time, null));
			assertEquals(EngineRule.IDLE, engine.strokePart());
		}
	}

	@Test
	void noStrokeWhenTheReceiverWouldTakeNothing() {
		RedstoneEngineRule engine = engine(100);
		FakeReceiver front = new FakeReceiver(500, 600);
		for (long time = 1; time < 50; time++) {
			assertFalse(engine.tick(true, time, front));
		}
		assertEquals(EngineRule.IDLE, engine.strokePart());
	}

	@Test
	void anEngineFedByAnotherGets95PercentTruncated() {
		RedstoneEngineRule engine = engine(0);
		engine.buffer().receive(30, MjSide.DOWN);
		engine.tick(true, 1, null);
		assertEquals(28, engine.energy());

		RedstoneEngineRule big = engine(0);
		big.buffer().receive(60, MjSide.DOWN);
		big.tick(true, 1, null);
		// 50 taken: 47.5 truncated
		assertEquals(47, big.energy());
		big.tick(true, 2, null);
		// the 10 left: 9.5 truncated
		assertEquals(56, big.energy());
		assertEquals(0, big.buffer().stored());
	}

	@Test
	void addEnergyAboveTheMaximumExplodesWithTheRangeAndCaps() {
		RedstoneEngineRule engine = engine(0);
		engine.addEnergy(1000);
		assertEquals(List.of(), explosions);
		engine.addEnergy(1);
		assertEquals(List.of(1), explosions);
		assertEquals(1000, engine.energy());
	}

	@Test
	void extractInItsRanges() {
		RedstoneEngineRule engine = engine(5);
		assertEquals(0, engine.extract(6, 50, true));
		assertEquals(1, engine.extract(1, 50, false));
		assertEquals(5, engine.energy());
		assertEquals(1, engine.extract(1, 50, true));
		assertEquals(4, engine.energy());
		engine.setEnergy(0);
		assertEquals(0, engine.extract(0, 50, true));
	}
}
