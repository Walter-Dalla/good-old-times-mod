package com.goodoldtimes.buildcraft.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.IntSupplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The steam engine, with a fake fuel slot, stepped tick by tick with no game. */
class SteamEngineRuleTest {
	/** A fuel slot holding a fixed list of items, given by their burn ticks. */
	private static final class FakeSlot implements IntSupplier {
		final Deque<Integer> items = new ArrayDeque<>();
		int calls;

		FakeSlot(Integer... burnTicks) {
			items.addAll(List.of(burnTicks));
		}

		@Override
		public int getAsInt() {
			calls++;
			Integer next = items.poll();
			return next == null ? 0 : next;
		}
	}

	private final List<Integer> explosions = new ArrayList<>();

	@Test
	void theNumbersOfTheKind() {
		SteamEngineRule engine = new SteamEngineRule(explosions::add, new FakeSlot());
		assertEquals(10000, engine.maxEnergy());
		assertEquals(100, engine.maxExtracted());
		assertEquals(200, engine.maxReceived());
		assertEquals(4, engine.explosionRange());
		assertEquals(0.02F, engine.pistonSpeed());
		engine.setEnergy(2501);
		assertEquals(0.04F, engine.pistonSpeed());
	}

	@Test
	void aCoalOf1600TicksGivesExactly1600() {
		FakeSlot slot = new FakeSlot(1600);
		SteamEngineRule engine = new SteamEngineRule(explosions::add, slot);

		// tick 1 takes the item; ticks 2 .. 1601 burn it, 1 energy each
		engine.tick(true, 1, null);
		assertEquals(0, engine.energy());
		assertEquals(1600, engine.burnTime());
		assertEquals(1600, engine.totalBurnTime());
		for (long time = 2; time < 1601; time++) {
			engine.tick(true, time, null);
		}
		assertEquals(1599, engine.energy());
		assertEquals(1, slot.calls);
		assertTrue(engine.burning());

		// tick 1601: the last burn tick, then the empty slot is asked
		engine.tick(true, 1601, null);
		assertEquals(1600, engine.energy());
		assertEquals(2, slot.calls);
		assertFalse(engine.burning());
		assertEquals(0, engine.totalBurnTime());

		for (long time = 1602; time < 1700; time++) {
			engine.tick(true, time, null);
		}
		assertEquals(1600, engine.energy());
		assertEquals(List.of(), explosions);
	}

	@Test
	void unpoweredTheRunningFuelBurnsOutButNoNewItemIsTaken() {
		FakeSlot slot = new FakeSlot(100, 100);
		SteamEngineRule engine = new SteamEngineRule(explosions::add, slot);
		engine.tick(true, 1, null);
		assertEquals(100, engine.burnTime());

		for (long time = 2; time < 102; time++) {
			engine.tick(false, time, null);
		}
		assertEquals(0, engine.burnTime());
		assertFalse(engine.burning());
		for (long time = 102; time < 200; time++) {
			engine.tick(false, time, null);
		}
		assertEquals(1, slot.calls);
		assertEquals(1, slot.items.size());
	}

	@Test
	void anEmptySlotIsAskedEveryPoweredTick() {
		FakeSlot slot = new FakeSlot();
		SteamEngineRule engine = new SteamEngineRule(explosions::add, slot);
		for (long time = 1; time < 11; time++) {
			engine.tick(true, time, null);
		}
		assertEquals(10, slot.calls);
		assertEquals(0, engine.energy());
	}

	@Test
	void passingTheMaximumExplodesWithRange4() {
		SteamEngineRule engine = new SteamEngineRule(explosions::add, new FakeSlot());
		engine.setEnergy(9999);
		engine.setBurnTime(5);
		engine.setTotalBurnTime(5);

		engine.tick(true, 1, null);
		assertEquals(10000, engine.energy());
		assertEquals(List.of(), explosions);
		engine.tick(true, 2, null);
		assertEquals(List.of(4), explosions);
		assertEquals(10000, engine.energy());
	}

	@ParameterizedTest
	@CsvSource({"800, 1600, 14, 7", "1600, 1600, 14, 14", "1, 1600, 14, 0", "0, 0, 14, 0", "5, 0, 14, 0"})
	void scaledBurnTime(int burnTime, int total, int scale, int expected) {
		SteamEngineRule engine = new SteamEngineRule(explosions::add, new FakeSlot());
		engine.setBurnTime(burnTime);
		engine.setTotalBurnTime(total);
		assertEquals(expected, engine.scaledBurnTime(scale));
	}
}
