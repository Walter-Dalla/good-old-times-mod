package com.goodoldtimes.forestry.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

/** The bio generator, stepped tick by tick with no game; numbers stepped in jshell. */
class BioGeneratorRuleTest {
	private static final String BIOMASS = BioGeneratorRule.BIOMASS;
	private static final String BIOFUEL = BioGeneratorRule.BIOFUEL;
	/** A network that takes every packet whole. */
	private static final IntUnaryOperator TAKES_ALL = amount -> 0;
	/** A network with no sink: every packet comes back. */
	private static final IntUnaryOperator TAKES_NONE = amount -> amount;

	/** A container slot holding {@code count} full containers of one fluid. */
	static final class FakeSlot implements BiogasEngineRule.ContainerSlot {
		String fluid;
		int count;

		FakeSlot(String fluid, int count) {
			this.fluid = fluid;
			this.count = count;
		}

		@Override
		public String fluid() {
			return count > 0 ? fluid : null;
		}

		@Override
		public void empty() {
			count--;
		}
	}

	/** A network that takes every packet whole and records each one. */
	static final class Recorder implements IntUnaryOperator {
		final List<Integer> packets = new ArrayList<>();

		@Override
		public int applyAsInt(int amount) {
			packets.add(amount);
			return 0;
		}
	}

	private static BioGeneratorRule generator() {
		return new BioGeneratorRule(new FakeSlot(null, 0));
	}

	private static void run(BioGeneratorRule generator, IntUnaryOperator emit, int ticks) {
		for (int t = 0; t < ticks; t++) {
			generator.tick(emit);
		}
	}

	@Test
	void theNumbers() {
		BioGeneratorRule generator = generator();
		assertEquals(10000, generator.tank().capacity());
		assertEquals(30000, BioGeneratorRule.MAX_STORED);
		assertEquals(20, BioGeneratorRule.MAX_OUTPUT);
		assertEquals(0, generator.stored());
		assertFalse(generator.halfTick());
	}

	@Test
	void biofuelEmitsThirtyTwoAndUsesAUnitEverySecondTick() {
		// jshell: 1000 biofuel, all taken: 1000, 999, 999, 998, 998 after ticks 1 to 5, 32 each.
		BioGeneratorRule generator = generator();
		generator.fill(BIOFUEL, 1000, true);
		Recorder network = new Recorder();
		int[] expected = {1000, 999, 999, 998, 998};
		for (int t = 0; t < expected.length; t++) {
			generator.tick(network);
			assertEquals(expected[t], generator.tank().amount());
		}
		assertEquals(List.of(32, 32, 32, 32, 32), network.packets);
		assertEquals(0, generator.stored());
		assertTrue(generator.halfTick());
	}

	@Test
	void biomassEmitsEightAndUsesAUnitEveryTick() {
		// jshell: 1000 biomass, all taken: 999, 998, 997 after ticks 1 to 3, 8 each.
		BioGeneratorRule generator = generator();
		generator.fill(BIOMASS, 1000, true);
		Recorder network = new Recorder();
		run(generator, network, 3);
		assertEquals(997, generator.tank().amount());
		assertEquals(List.of(8, 8, 8), network.packets);
		assertEquals(0, generator.stored());
	}

	@Test
	void biofuelWithNoSinkFillsTheStoreThenStopsUsingFuel() {
		// jshell: 10000 biofuel, nothing taken: 938 ticks to pass the bound, store 30016, tank 9531;
		// 100 more ticks change neither.
		BioGeneratorRule generator = generator();
		generator.fill(BIOFUEL, 10000, true);
		int ticks = 0;
		while (generator.stored() <= BioGeneratorRule.MAX_STORED - BioGeneratorRule.STORE_HEADROOM) {
			generator.tick(TAKES_NONE);
			ticks++;
		}
		assertEquals(938, ticks);
		assertEquals(30016, generator.stored());
		assertEquals(9531, generator.tank().amount());
		run(generator, TAKES_NONE, 100);
		assertEquals(30016, generator.stored());
		assertEquals(9531, generator.tank().amount());
	}

	@Test
	void biomassWithNoSinkFillsTheStoreToItsBound() {
		// jshell: 10000 biomass, nothing taken: 3749 ticks, store 29992, tank 6251.
		BioGeneratorRule generator = generator();
		generator.fill(BIOMASS, 10000, true);
		int ticks = 0;
		while (generator.stored() <= BioGeneratorRule.MAX_STORED - BioGeneratorRule.STORE_HEADROOM) {
			generator.tick(TAKES_NONE);
			ticks++;
		}
		assertEquals(3749, ticks);
		assertEquals(29992, generator.stored());
		assertEquals(6251, generator.tank().amount());
	}

	@Test
	void storeDrainsTwentyPerTick() {
		// jshell: store 50, empty tank, all taken: 30, 10, 0, 0 after ticks 1 to 4 (packets 20, 20, 10).
		BioGeneratorRule generator = generator();
		generator.setStored(50);
		Recorder network = new Recorder();
		int[] expected = {30, 10, 0, 0};
		for (int t = 0; t < expected.length; t++) {
			generator.tick(network);
			assertEquals(expected[t], generator.stored());
		}
		assertEquals(List.of(20, 20, 10), network.packets);
	}

	@Test
	void storeTakesBackWhatTheNetworkLeft() {
		// jshell: store 50, the network takes 15 of each packet: 35, 20, 5.
		BioGeneratorRule generator = generator();
		generator.setStored(50);
		int[] expected = {35, 20, 5};
		for (int t = 0; t < expected.length; t++) {
			generator.tick(amount -> Math.max(0, amount - 15));
			assertEquals(expected[t], generator.stored());
		}
	}

	@Test
	void fullStoreDrainsBeforeTheFuelBurnsAgain() {
		// jshell: store 29995 with 100 biofuel, all taken: drains to 29975, then burns (100, 100, 99).
		BioGeneratorRule generator = generator();
		generator.fill(BIOFUEL, 100, true);
		generator.setStored(29995);
		Recorder network = new Recorder();
		int[] expected = {100, 100, 99};
		for (int t = 0; t < expected.length; t++) {
			generator.tick(network);
			assertEquals(29975, generator.stored());
			assertEquals(expected[t], generator.tank().amount());
		}
		assertEquals(List.of(20, 32, 32), network.packets);
	}

	@Test
	void fillTakesOnlyBiomassAndBiofuel() {
		BioGeneratorRule generator = generator();
		assertEquals(0, generator.fill("minecraft:water", 1000, true));
		assertEquals(0, generator.fill("minecraft:lava", 1000, true));
		assertEquals(4000, generator.fill(BIOMASS, 4000, true));
		// Not the other fuel while biomass is in.
		assertEquals(0, generator.fill(BIOFUEL, 1000, true));
		assertEquals(6000, generator.fill(BIOMASS, 9000, false));
		assertEquals(4000, generator.tank().amount());
		assertEquals(6000, generator.fill(BIOMASS, 9000, true));
		assertEquals(10000, generator.tank().amount());
		assertEquals(BIOMASS, generator.tank().fluid());
	}

	@Test
	void containerPoursOnlyWhenAllOfItFits() {
		FakeSlot slot = new FakeSlot(BIOFUEL, 3);
		BioGeneratorRule generator = new BioGeneratorRule(slot);
		generator.fill(BIOFUEL, 8500, true);
		// The tick burns first (a unit on the second tick only), then pours.
		generator.tick(TAKES_ALL);
		assertEquals(9500, generator.tank().amount());
		assertEquals(2, slot.count);
		generator.tick(TAKES_ALL);
		assertEquals(9499, generator.tank().amount());
		assertEquals(2, slot.count);
	}

	@Test
	void containerOfAnotherFluidIsLeft() {
		FakeSlot water = new FakeSlot("minecraft:water", 1);
		BioGeneratorRule generator = new BioGeneratorRule(water);
		generator.tick(TAKES_ALL);
		assertEquals(1, water.count);
		assertEquals(0, generator.tank().amount());

		FakeSlot biomass = new FakeSlot(BIOMASS, 1);
		BioGeneratorRule holdingBiofuel = new BioGeneratorRule(biomass);
		holdingBiofuel.fill(BIOFUEL, 10, true);
		holdingBiofuel.tick(TAKES_ALL);
		assertEquals(1, biomass.count);
	}

	@Test
	void tankLevelSteps() {
		assertEquals(0, BioGeneratorRule.tankLevel(0));
		assertEquals(0, BioGeneratorRule.tankLevel(499));
		assertEquals(1, BioGeneratorRule.tankLevel(500));
		assertEquals(1, BioGeneratorRule.tankLevel(2999));
		assertEquals(2, BioGeneratorRule.tankLevel(3000));
		assertEquals(3, BioGeneratorRule.tankLevel(6000));
		assertEquals(3, BioGeneratorRule.tankLevel(8999));
		assertEquals(4, BioGeneratorRule.tankLevel(9000));
		assertEquals(4, BioGeneratorRule.tankLevel(10000));
	}
}
