package com.goodoldtimes.ic2.device;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The Tesla coil, magnetizer and luminator rules; the expected numbers were stepped in jshell. */
class SmallDeviceRulesTest {
	@Test
	void aFullTeslaShocksOnItsFirstPoweredTickThenEvery32() {
		SmallDeviceRules.Tesla tesla = new SmallDeviceRules.Tesla();
		tesla.setEnergy(SmallDeviceRules.Tesla.MAX_ENERGY);
		List<String> shocks = new ArrayList<>();
		for (int tick = 1; tick <= 40; tick++) {
			int damage = tesla.tick(true);
			if (damage > 0) {
				shocks.add(tick + ":" + damage + ":" + tesla.energy());
			}
		}
		assertEquals(List.of("1:25:9999", "33:24:9967"), shocks);
		assertEquals(9960, tesla.energy());
	}

	@Test
	void teslaDamageIsTheEnergyBeforeTheLossOver400() {
		SmallDeviceRules.Tesla tesla = new SmallDeviceRules.Tesla();
		tesla.setEnergy(799);
		assertEquals(1, tesla.tick(true));
		assertEquals(798, tesla.energy());
	}

	@Test
	void teslaWithoutSignalOrBelow400DoesNothingAndKeepsItsCount() {
		SmallDeviceRules.Tesla tesla = new SmallDeviceRules.Tesla();
		tesla.setEnergy(399);
		assertEquals(0, tesla.tick(true));
		assertEquals(399, tesla.energy());
		tesla.setEnergy(5000);
		assertEquals(0, tesla.tick(false));
		assertEquals(5000, tesla.energy());
		assertEquals(12, tesla.tick(true));
	}

	@Test
	void aTeslaThatHitsSomethingEmpties() {
		SmallDeviceRules.Tesla tesla = new SmallDeviceRules.Tesla();
		tesla.setEnergy(SmallDeviceRules.Tesla.MAX_ENERGY);
		tesla.tick(true);
		tesla.hit();
		assertEquals(0, tesla.energy());
		assertEquals(0, tesla.tick(true));
	}

	@Test
	void teslaStoresUpTo10000AndExplodesAbove128() {
		SmallDeviceRules.Tesla tesla = new SmallDeviceRules.Tesla();
		tesla.setEnergy(9990);
		assertTrue(tesla.demands());
		assertEquals(118, tesla.inject(128));
		assertEquals(10000, tesla.energy());
		assertFalse(tesla.demands());
		assertFalse(SmallDeviceRules.Tesla.explodes(128));
		assertTrue(SmallDeviceRules.Tesla.explodes(129));
	}

	@Test
	void magnetizerFillsBelowThenAboveAndPaysTheDifference() {
		SmallDeviceRules.Magnetizer magnetizer = new SmallDeviceRules.Magnetizer();
		magnetizer.setEnergy(100);
		int[] below = {0, 10, 15};
		int[] above = {3};
		assertTrue(magnetizer.due());
		assertTrue(magnetizer.pass(below, above));
		assertArrayEquals(new int[] {15, 15, 15}, below);
		assertArrayEquals(new int[] {15}, above);
		assertEquals(68, magnetizer.energy());
		assertTrue(magnetizer.due(), "a pass that changed something is followed by another on the next tick");
	}

	@Test
	void magnetizerFillsAFenceItCannotPayForAndEndsAtZero() {
		SmallDeviceRules.Magnetizer magnetizer = new SmallDeviceRules.Magnetizer();
		magnetizer.setEnergy(5);
		int[] below = {0, 0};
		int[] above = {0};
		assertTrue(magnetizer.pass(below, above));
		assertArrayEquals(new int[] {15, 0}, below);
		assertArrayEquals(new int[] {0}, above);
		assertEquals(0, magnetizer.energy());
	}

	@Test
	void magnetizerWaitsTenTicksAfterAPassThatChangedNothing() {
		SmallDeviceRules.Magnetizer magnetizer = new SmallDeviceRules.Magnetizer();
		magnetizer.setEnergy(100);
		assertFalse(magnetizer.pass(new int[] {15}, new int[0]));
		int waited = 0;
		while (!magnetizer.due()) {
			waited++;
		}
		assertEquals(10, waited);
	}

	@Test
	void magnetizerStoresUpTo100AndExplodesAbove32() {
		SmallDeviceRules.Magnetizer magnetizer = new SmallDeviceRules.Magnetizer();
		magnetizer.setEnergy(90);
		assertEquals(22, magnetizer.inject(32));
		assertEquals(100, magnetizer.energy());
		assertFalse(magnetizer.demands());
		assertFalse(SmallDeviceRules.Magnetizer.explodes(32));
		assertTrue(SmallDeviceRules.Magnetizer.explodes(33));
	}

	@Test
	void luminatorWithTwoEuGoesDarkOnItsFifthTick() {
		SmallDeviceRules.Luminator luminator = new SmallDeviceRules.Luminator();
		assertFalse(luminator.lit());
		assertEquals(0, luminator.inject(2));
		assertTrue(luminator.lit());
		int tick = 0;
		boolean lit = true;
		while (lit) {
			tick++;
			lit = luminator.tick();
		}
		assertEquals(5, tick);
		assertEquals(0, luminator.energy());
		assertFalse(luminator.lit());
	}

	@Test
	void aFullLuminatorLasts39997Ticks() {
		SmallDeviceRules.Luminator luminator = new SmallDeviceRules.Luminator();
		luminator.inject(SmallDeviceRules.Luminator.MAX_INPUT);
		luminator.setEnergy(SmallDeviceRules.Luminator.MAX_ENERGY);
		int tick = 0;
		while (luminator.tick()) {
			tick++;
		}
		assertEquals(39997, tick + 1);
	}

	@Test
	void luminatorTakesUpTo32PastItsMaximumAndPopsAbove32() {
		SmallDeviceRules.Luminator luminator = new SmallDeviceRules.Luminator();
		luminator.setEnergy(10020);
		assertFalse(luminator.demands());
		assertEquals(20, luminator.inject(32));
		assertEquals(10032, luminator.energy());
		assertEquals(0, luminator.inject(0));
		assertFalse(SmallDeviceRules.Luminator.pops(32));
		assertTrue(SmallDeviceRules.Luminator.pops(33));
	}

	@Test
	void anElectricItemFillsTheLuminatorUpTo10000() {
		SmallDeviceRules.Luminator luminator = new SmallDeviceRules.Luminator();
		luminator.setEnergy(9000);
		assertEquals(1000, luminator.room());
		luminator.charge(1000);
		assertEquals(0, luminator.room());
		luminator.setEnergy(10032);
		assertEquals(0, luminator.room());
	}
}
