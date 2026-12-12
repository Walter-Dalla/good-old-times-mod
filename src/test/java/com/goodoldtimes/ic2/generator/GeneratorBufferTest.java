package com.goodoldtimes.ic2.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** The tick every generator shares, with a fake fuel side and no game. */
class GeneratorBufferTest {
	private static final IntUnaryOperator NO_CHARGE = stored -> 0;
	private static final IntUnaryOperator TAKES_NOTHING = amount -> amount;
	private static final IntUnaryOperator TAKES_ALL = amount -> 0;

	/** A fuel side with the default rules: a fixed stock handed out once, one unit per gain. */
	private static final class FakeFuel implements GeneratorBuffer.Fuel {
		final int packet;
		int fuel;
		int stock;
		int gains;
		int burnt;

		FakeFuel(int packet, int stock) {
			this.packet = packet;
			this.stock = stock;
		}

		@Override
		public int fuel() {
			return fuel;
		}

		@Override
		public int packet() {
			return packet;
		}

		@Override
		public boolean gain() {
			gains++;
			if (stock <= 0) {
				return false;
			}
			fuel += stock;
			stock = 0;
			return true;
		}

		@Override
		public void burn() {
			fuel--;
			burnt++;
		}
	}

	@ParameterizedTest
	@CsvSource({
		"GENERATOR, ic2_generator, 10, 4000, false",
		"GEOTHERMAL, geothermal_generator, 20, 100, false",
		"WATER_MILL, water_mill, 2, 100, true",
		"SOLAR_PANEL, ic2_solar_panel, 1, 100, true",
		"WIND_MILL, wind_mill, 4, 100, true"})
	void kindNumbers(GeneratorKind kind, String id, int packet, int buffer, boolean delayedLook) {
		assertEquals(id, kind.id());
		assertEquals(packet, kind.packet());
		assertEquals(buffer, kind.buffer());
		assertEquals(delayedLook, kind.delayedLook());
	}

	@ParameterizedTest
	@EnumSource(GeneratorKind.class)
	void onlyTheWaterMillDropsItself(GeneratorKind kind) {
		assertEquals(kind == GeneratorKind.WATER_MILL ? kind : GeneratorKind.GENERATOR, kind.drop());
	}

	@Test
	void aFullBufferStopsConvertingAndBurnsNoFuel() {
		GeneratorBuffer buffer = new GeneratorBuffer(100);
		buffer.setStored(100);
		FakeFuel fuel = new FakeFuel(10, 50);
		fuel.fuel = 5;

		for (int i = 0; i < 20; i++) {
			assertFalse(buffer.tick(fuel, NO_CHARGE, TAKES_NOTHING));
		}

		assertEquals(5, fuel.fuel);
		assertEquals(0, fuel.burnt);
		assertEquals(0, fuel.gains);
		assertEquals(100, buffer.stored());
	}

	@Test
	void aNetworkThatTakesNothingLeavesTheBufferAtTheCapacity() {
		GeneratorBuffer buffer = new GeneratorBuffer(100);
		FakeFuel fuel = new FakeFuel(10, 1000);

		for (int i = 0; i < 200; i++) {
			buffer.tick(fuel, NO_CHARGE, TAKES_NOTHING);
		}

		assertEquals(100, buffer.stored());
		assertEquals(100 / 10, fuel.burnt);
	}

	@Test
	void aNetworkThatTakesEverythingLeavesItAtZeroEachTick() {
		GeneratorBuffer buffer = new GeneratorBuffer(100);
		FakeFuel fuel = new FakeFuel(10, 30);
		List<Integer> sent = new ArrayList<>();

		for (int i = 0; i < 40; i++) {
			buffer.tick(fuel, NO_CHARGE, amount -> {
				sent.add(amount);
				return 0;
			});
			assertEquals(0, buffer.stored());
		}

		assertEquals(30, sent.size());
		assertTrue(sent.stream().allMatch(amount -> amount == 10));
	}

	@Test
	void fuelGainedInATickBurnsFromTheNextTick() {
		GeneratorBuffer buffer = new GeneratorBuffer(100);
		FakeFuel fuel = new FakeFuel(10, 3);

		assertFalse(buffer.tick(fuel, NO_CHARGE, TAKES_ALL));
		assertEquals(3, fuel.fuel);
		assertTrue(buffer.tick(fuel, NO_CHARGE, TAKES_ALL));
		assertTrue(buffer.tick(fuel, NO_CHARGE, TAKES_ALL));
		assertTrue(buffer.tick(fuel, NO_CHARGE, TAKES_ALL));
		assertFalse(buffer.tick(fuel, NO_CHARGE, TAKES_ALL));
		assertEquals(0, fuel.fuel);
	}

	@Test
	void theChargeSlotTakesFirstThenTheNetworkGetsWhatIsLeft() {
		GeneratorBuffer buffer = new GeneratorBuffer(100);
		buffer.setStored(15);
		FakeFuel fuel = new FakeFuel(10, 0);
		List<Integer> sent = new ArrayList<>();

		buffer.tick(fuel, stored -> 8, amount -> {
			sent.add(amount);
			return 0;
		});

		assertEquals(List.of(7), sent);
		assertEquals(0, buffer.stored());
	}

	@Test
	void maxOutputFollowsTheFuelPacket() {
		GeneratorBuffer buffer = new GeneratorBuffer(GeneratorKind.WIND_MILL);
		assertEquals(GeneratorKind.WIND_MILL.packet(), buffer.maxOutput());
		assertEquals(0, new GeneratorBuffer(100).maxOutput());

		buffer.tick(new FakeFuel(3, 0), NO_CHARGE, TAKES_ALL);

		assertEquals(3, buffer.maxOutput());
	}

	@Test
	void setStoredIsClamped() {
		GeneratorBuffer buffer = new GeneratorBuffer(100);
		buffer.setStored(-5);
		assertEquals(0, buffer.stored());
		buffer.setStored(500);
		assertEquals(100, buffer.stored());
	}

	@Test
	void theLookIsDecidedEvery256TicksByTheBalanceOfProducingTicks() {
		ActivityMeter meter = new ActivityMeter(1);
		for (int i = 1; i < ActivityMeter.PERIOD; i++) {
			assertFalse(meter.tick(true));
		}
		// tick 256: decision from 255 producing ticks
		assertTrue(meter.tick(false));
		for (int i = 1; i < ActivityMeter.PERIOD; i++) {
			assertTrue(meter.tick(i % 2 == 0));
		}
		// 1 + 128 non-producing against 127 producing: balance below 0
		assertFalse(meter.tick(true));
	}
}
