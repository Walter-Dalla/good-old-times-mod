package com.goodoldtimes.ic2.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** The storage block rule, for every tier, with no game. */
class StorageBufferTest {
	private int explosions;

	private StorageBuffer buffer(StorageTier tier) {
		return new StorageBuffer(tier, () -> explosions++);
	}

	@ParameterizedTest
	@CsvSource({"BATBOX, batbox, 32, 40000", "MFE, mfe, 128, 600000", "MFSU, mfsu, 512, 10000000"})
	void tierNumbers(StorageTier tier, String id, int output, int capacity) {
		assertEquals(id, tier.id());
		assertEquals(output, tier.output());
		assertEquals(capacity, tier.capacity());
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void aPacketOfTheOutputIsAcceptedOneMoreExplodes(StorageTier tier) {
		StorageBuffer buffer = buffer(tier);

		assertEquals(0, buffer.inject(tier.output()));
		assertEquals(tier.output(), buffer.energy());
		assertEquals(0, explosions);

		assertEquals(0, buffer.inject(tier.output() + 1));
		assertEquals(1, explosions);
		assertEquals(tier.output(), buffer.energy());
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void aFullBufferStillTakesPacketsUpToCapacityPlusOutputMinusOne(StorageTier tier) {
		StorageBuffer buffer = buffer(tier);
		buffer.setEnergy(tier.capacity());
		assertTrue(buffer.full());
		assertFalse(buffer.demands());

		assertEquals(1, buffer.inject(tier.output()));
		assertEquals(tier.capacity() + tier.output() - 1, buffer.energy());
		assertEquals(tier.output(), buffer.inject(tier.output()));
		assertEquals(0, explosions);
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void setEnergyIsClamped(StorageTier tier) {
		StorageBuffer buffer = buffer(tier);
		buffer.setEnergy(-5);
		assertEquals(0, buffer.energy());
		buffer.setEnergy(Integer.MAX_VALUE);
		assertEquals(tier.capacity() + tier.output() - 1, buffer.energy());
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void demandsStopsAtCapacity(StorageTier tier) {
		StorageBuffer buffer = buffer(tier);
		buffer.setEnergy(tier.capacity() - 1);
		assertTrue(buffer.demands());
		assertFalse(buffer.full());
		buffer.setEnergy(tier.capacity());
		assertFalse(buffer.demands());
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void aRedstoneDustIsTakenOnlyWhenAllOfItFits(StorageTier tier) {
		StorageBuffer buffer = buffer(tier);
		buffer.setEnergy(tier.capacity() - 499);
		assertFalse(buffer.feed(500));
		assertEquals(tier.capacity() - 499, buffer.energy());

		buffer.setEnergy(tier.capacity() - 500);
		assertTrue(buffer.feed(500));
		assertEquals(tier.capacity(), buffer.energy());
		assertFalse(buffer.feed(500));
	}

	/** Expected signal at energy 0, output, output + 1 and capacity. */
	@ParameterizedTest
	@CsvSource({
		"NOTHING, false, false, false, false",
		"SIGNAL_WHEN_FULL, false, false, false, true",
		"SIGNAL_WHEN_PARTLY_FILLED, false, false, true, false",
		"SIGNAL_WHEN_EMPTY, true, false, false, false",
		"HOLD_WHEN_POWERED, false, false, false, false",
		"HOLD_WHEN_POWERED_UNLESS_FULL, false, false, false, false"})
	void redstoneSignalByMode(RedstoneMode mode, boolean atZero, boolean atOutput, boolean aboveOutput, boolean atCapacity) {
		for (StorageTier tier : StorageTier.values()) {
			StorageBuffer buffer = buffer(tier);
			buffer.setMode(mode);
			int[] energies = {0, tier.output(), tier.output() + 1, tier.capacity()};
			boolean[] expected = {atZero, atOutput, aboveOutput, atCapacity};
			for (int i = 0; i < energies.length; i++) {
				buffer.setEnergy(energies[i]);
				assertEquals(expected[i], buffer.emitsRedstone(), tier + " " + mode + " at " + energies[i]);
			}
		}
	}

	/** Packets sent by one tick, with and without strong power, half full and full. */
	@ParameterizedTest
	@CsvSource({
		"NOTHING, false, false, 1",
		"NOTHING, true, false, 1",
		"HOLD_WHEN_POWERED, false, false, 1",
		"HOLD_WHEN_POWERED, true, false, 0",
		"HOLD_WHEN_POWERED, true, true, 0",
		"HOLD_WHEN_POWERED_UNLESS_FULL, false, false, 1",
		"HOLD_WHEN_POWERED_UNLESS_FULL, true, false, 0",
		"HOLD_WHEN_POWERED_UNLESS_FULL, true, true, 1"})
	void holdModesStopTheOutputWhilePowered(RedstoneMode mode, boolean powered, boolean full, int packets) {
		for (StorageTier tier : StorageTier.values()) {
			StorageBuffer buffer = buffer(tier);
			buffer.setMode(mode);
			buffer.setEnergy(full ? tier.capacity() : tier.capacity() / 2);
			List<Integer> sent = new ArrayList<>();
			buffer.tick(powered, amount -> {
				sent.add(amount);
				return 0;
			});
			assertEquals(packets, sent.size(), tier + " " + mode);
			if (packets == 1) {
				assertEquals(List.of(tier.output()), sent);
			}
		}
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void tickSubtractsOnlyWhatTheNetworkUsed(StorageTier tier) {
		StorageBuffer buffer = buffer(tier);
		buffer.setEnergy(1000);

		buffer.tick(false, amount -> 5);

		assertEquals(1000 - (tier.output() - 5), buffer.energy());
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void noPacketBelowOneOutput(StorageTier tier) {
		StorageBuffer buffer = buffer(tier);
		buffer.setEnergy(tier.output() - 1);
		List<Integer> sent = new ArrayList<>();

		buffer.tick(false, amount -> {
			sent.add(amount);
			return 0;
		});

		assertEquals(List.of(), sent);
		assertEquals(tier.output() - 1, buffer.energy());
	}

	@Test
	void nextCyclesTheSixModes() {
		RedstoneMode[] modes = RedstoneMode.values();
		assertEquals(6, modes.length);
		RedstoneMode mode = RedstoneMode.NOTHING;
		for (int i = 1; i <= modes.length; i++) {
			mode = mode.next();
			assertEquals(modes[i % modes.length], mode);
		}
	}
}
