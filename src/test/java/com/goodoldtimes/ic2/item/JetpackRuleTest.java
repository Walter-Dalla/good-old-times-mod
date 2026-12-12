package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.item.JetpackRule.Flight;
import com.goodoldtimes.ic2.item.JetpackRule.Toggle;

/**
 * The jetpacks' tick, with no game. Expected speeds were stepped in jshell from the reference
 * statements, float arithmetic included.
 */
class JetpackRuleTest {
	private static final double EPS = 1e-9;
	private static final int HEIGHT = 256;
	private static final int FUEL_CEILING = JetpackRule.ceiling(HEIGHT, false);
	private static final int ELECTRIC_CEILING = JetpackRule.ceiling(HEIGHT, true);

	@Test
	void ceilingIsBuildHeightAndElectricOneOverOnePointTwoEight() {
		assertEquals(256, FUEL_CEILING);
		assertEquals(200, ELECTRIC_CEILING);
		assertEquals(250, JetpackRule.ceiling(320, true));
	}

	@Test
	void fullFuelPackRisesAndSpendsThirteen() {
		Flight f = JetpackRule.fly(JetpackRule.FUEL_FULL, false, false, true, false, 64, FUEL_CEILING, 0);

		assertTrue(f.flew());
		assertEquals(0.20000000298023224, f.verticalSpeed(), EPS);
		assertEquals(0, f.forwardPush(), EPS);
		assertEquals(13, f.spent());
	}

	@Test
	void fuelPackHoveringSpendsTen() {
		assertEquals(10, JetpackRule.fly(5000, false, true, false, false, 64, FUEL_CEILING, -0.5).spent());
	}

	@Test
	void newFuelPackHoldsSeventeenThousandNineHundredNinetyEight() {
		assertEquals(17998, JetpackRule.FUEL_FULL);
		assertEquals(18000, JetpackRule.FUEL_CAPACITY);
	}

	@Test
	void fuelPackFadesAtTwentyPercentAndPushesForward() {
		Flight f = JetpackRule.fly(1800, false, false, true, true, 64, FUEL_CEILING, -0.5);

		assertEquals(-0.3999999985098839, f.verticalSpeed(), EPS);
		assertEquals(0.0012F, f.forwardPush(), EPS);
		// 3601 is above the fade: full thrust.
		assertEquals(0.20000000298023224,
				JetpackRule.fly(3601, false, false, true, false, 64, FUEL_CEILING, 0).verticalSpeed(), EPS);
	}

	@Test
	void electricPackSpendsSevenAndFour() {
		assertEquals(7, JetpackRule.fly(30000, true, false, true, false, 64, ELECTRIC_CEILING, 0).spent());
		assertEquals(4, JetpackRule.fly(30000, true, true, false, false, 64, ELECTRIC_CEILING, -0.5).spent());
	}

	@Test
	void electricPackDoesNotFadeAboveOneEu() {
		Flight f = JetpackRule.fly(2, true, false, true, false, 64, ELECTRIC_CEILING, 0);

		assertEquals(0.14000000059604645, f.verticalSpeed(), EPS);
		assertEquals(2, f.spent());
	}

	@Test
	void electricPackFadesAtOneEuAndHoverClimbsWithJump() {
		Flight f = JetpackRule.fly(1, true, true, true, true, 64, ELECTRIC_CEILING, 0);

		assertEquals(0.10000000149011612, f.verticalSpeed(), EPS);
		assertEquals(0.005824F, f.forwardPush(), EPS);
		assertEquals(1, f.spent());
	}

	@Test
	void electricPackForwardPushAndRiseCap() {
		Flight f = JetpackRule.fly(30000, true, false, true, true, 64, ELECTRIC_CEILING, 0.5);

		assertEquals(0.6000000238418579, f.verticalSpeed(), EPS);
		assertEquals(0.0033600002F, f.forwardPush(), EPS);
	}

	@Test
	void thrustFadesNearTheCeilingAndStopsAboveIt() {
		assertEquals(0.0560000017285347,
				JetpackRule.fly(30000, true, false, true, false, 190, ELECTRIC_CEILING, 0).verticalSpeed(), EPS);
		Flight above = JetpackRule.fly(5000, false, false, true, false, 300, FUEL_CEILING, 0.1);
		assertEquals(0.1, above.verticalSpeed(), EPS);
		assertEquals(13, above.spent());
	}

	@Test
	void hoverCapsTheSpeedButNeverBelowThePreviousOne() {
		assertEquals(-0.29999999701976776,
				JetpackRule.fly(5000, false, true, false, false, 64, FUEL_CEILING, -0.5).verticalSpeed(), EPS);
		assertEquals(-0.05,
				JetpackRule.fly(5000, false, true, false, false, 64, FUEL_CEILING, -0.05).verticalSpeed(), EPS);
		assertEquals(-0.10000000149011612,
				JetpackRule.fly(5000, false, true, false, false, 64, FUEL_CEILING, -0.2).verticalSpeed(), EPS);
	}

	@Test
	void hoveringPushesForwardHarder() {
		Flight fuel = JetpackRule.fly(5000, false, true, false, true, 64, FUEL_CEILING, -0.5);
		assertEquals(-0.29999999701976776, fuel.verticalSpeed(), EPS);
		assertEquals(0.008F, fuel.forwardPush(), EPS);

		Flight electric = JetpackRule.fly(30000, true, true, false, true, 64, ELECTRIC_CEILING, -0.5);
		assertEquals(-0.35999999940395355, electric.verticalSpeed(), EPS);
		assertEquals(0.0072799996F, electric.forwardPush(), EPS);
	}

	@Test
	void hoveringNearTheCeilingKeepsTheFullForwardPush() {
		Flight fuel = JetpackRule.fly(5000, false, true, true, true, 246, FUEL_CEILING, -0.05);
		assertEquals(-0.05, fuel.verticalSpeed(), EPS);
		assertEquals(0.008F, fuel.forwardPush(), EPS);

		Flight electric = JetpackRule.fly(30000, true, true, true, true, 195, ELECTRIC_CEILING, 0.0);
		assertEquals(0.02800000086426735, electric.verticalSpeed(), EPS);
		assertEquals(0.0072799996F, electric.forwardPush(), EPS);
	}

	@Test
	void emptyPackDoesNothing() {
		Flight f = JetpackRule.fly(0, false, false, true, true, 64, FUEL_CEILING, -0.3);

		assertFalse(f.flew());
		assertEquals(-0.3, f.verticalSpeed(), EPS);
		assertEquals(0, f.forwardPush(), EPS);
		assertEquals(0, f.spent());
	}

	@Test
	void lastFuelIsAllSpent() {
		assertEquals(12, JetpackRule.fly(12, false, false, true, false, 64, FUEL_CEILING, 0).spent());
		assertEquals(3, JetpackRule.fly(3, true, false, true, false, 64, ELECTRIC_CEILING, 0).spent());
	}

	@Test
	void firesOnJumpOrHoveringWhileFallingFast() {
		assertTrue(JetpackRule.fires(true, false, 0));
		assertFalse(JetpackRule.fires(false, false, -1));
		assertFalse(JetpackRule.fires(false, true, -0.34));
		// The limit is the float -0.35F, a hair above the double -0.35, as in 1.2.5.
		assertTrue(JetpackRule.fires(false, true, -0.35));
		assertTrue(JetpackRule.fires(false, true, -0.36));
	}

	@Test
	void hoverToggleNeedsJumpAndModeSwitchAndWaitsTenTicks() {
		assertFalse(JetpackRule.toggle(false, 0, true, false).toggled());
		assertFalse(JetpackRule.toggle(false, 0, false, true).toggled());

		Toggle on = JetpackRule.toggle(false, 0, true, true);
		assertTrue(on.toggled());
		assertTrue(on.hover());
		assertEquals(9, on.timer());

		Toggle state = on;
		for (int tick = 0; tick < 9; tick++) {
			state = JetpackRule.toggle(state.hover(), state.timer(), true, true);
			assertFalse(state.toggled());
			assertTrue(state.hover());
		}
		assertEquals(0, state.timer());

		Toggle off = JetpackRule.toggle(state.hover(), state.timer(), true, true);
		assertTrue(off.toggled());
		assertFalse(off.hover());
	}
}
