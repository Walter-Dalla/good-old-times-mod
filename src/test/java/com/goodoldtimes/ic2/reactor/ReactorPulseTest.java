package com.goodoldtimes.ic2.reactor;

import static com.goodoldtimes.ic2.reactor.ReactorFakes.damage;
import static com.goodoldtimes.ic2.reactor.ReactorFakes.reactor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Uranium pulses and where their heat goes; expected numbers stepped in jshell from the spec. */
class ReactorPulseTest {
	private static void tick(ReactorRule rule) {
		rule.setOutput(0);
		rule.processChambers(true);
	}

	@Test
	void loneCellGivesTenEuAndTenHullHeat() {
		ReactorRule rule = reactor(1, "U");
		tick(rule);
		assertEquals(10, rule.output());
		assertEquals(10, rule.heat());
		assertEquals(1, damage(rule, 0, 0));
	}

	@Test
	void twoAdjacentCellsGiveFortyEu() {
		ReactorRule rule = reactor(1, "UU");
		tick(rule);
		assertEquals(40, rule.output());
		assertEquals(40, rule.heat());
	}

	@Test
	void oneCoolantNeighbourTakesAllTheHeat() {
		ReactorRule rule = reactor(1, "CU");
		tick(rule);
		assertEquals(10, rule.output());
		assertEquals(0, rule.heat());
		assertEquals(10, damage(rule, 0, 0));
	}

	@Test
	void twoByTwoBlockOverFiveTicks() {
		ReactorRule rule = reactor(1, "UU", "UU");
		for (int i = 0; i < 5; i++) {
			tick(rule);
		}
		assertEquals(120, rule.output());
		assertEquals(600, rule.heat());
		for (int y = 0; y < 2; y++) {
			for (int x = 0; x < 2; x++) {
				assertEquals(5, damage(rule, x, y));
			}
		}
	}

	@Test
	void fourPlatingsKeepTheHeatThatDoesNotDivide() {
		ReactorRule rule = reactor(1, "CPC", "PUP", "CPC");
		tick(rule);
		assertEquals(10, rule.output());
		assertEquals(0, rule.heat());
		assertEquals(1, damage(rule, 1, 0));
		assertEquals(1, damage(rule, 0, 1));
		assertEquals(1, damage(rule, 2, 1));
		assertEquals(1, damage(rule, 1, 2));
		assertEquals(0, damage(rule, 0, 0));
		assertEquals(0, damage(rule, 2, 2));
	}

	@Test
	void redstoneStopsThePulses() {
		ReactorRule rule = reactor(1, "U");
		rule.processChambers(false);
		assertEquals(0, rule.output());
		assertEquals(0, rule.heat());
		assertEquals(0, damage(rule, 0, 0));
	}

	@Test
	void onlyTheColumnsOfTheSizeAreVisited() {
		ReactorRule rule = reactor(1, "U....U");
		rule.setSize(3);
		tick(rule);
		assertEquals(10, rule.output());
		assertEquals(0, damage(rule, 5, 0));
	}

	@Test
	void lastUseTurnsNearDepletedOneTimeInThree() {
		ReactorRule turned = reactor(0, "U");
		turned.grid().get(0, 0).setDamage(9999);
		tick(turned);
		assertTrue(turned.grid().is(0, 0, ReactorPart.NEAR_DEPLETED_URANIUM_CELL));
		assertEquals(0, damage(turned, 0, 0));
		assertEquals(10, turned.heat());

		ReactorRule kept = reactor(2, "U");
		kept.grid().get(0, 0).setDamage(9999);
		tick(kept);
		assertTrue(kept.grid().is(0, 0, ReactorPart.URANIUM_CELL));
		assertEquals(10000, damage(kept, 0, 0));
		assertEquals(1, kept.grid().get(0, 0).count());
	}
}
