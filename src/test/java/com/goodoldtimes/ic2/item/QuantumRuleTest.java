package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.item.QuantumRule.Boots;
import com.goodoldtimes.ic2.item.QuantumRule.Helmet;
import com.goodoldtimes.ic2.item.QuantumRule.Leggings;
import com.goodoldtimes.ic2.item.QuantumRule.State;

/**
 * The quantum suit's effects, with no game. Expected speeds and fall numbers were stepped in
 * jshell from the reference statements.
 */
class QuantumRuleTest {
	private static final double EPS = 1e-9;
	private static final int FULL = 1000000;

	// ------------------------------------------------ helmet

	@Test
	void helmetRefillsAirBelowAHundredForAThousand() {
		Helmet h = QuantumRule.helmet(FULL, 99, 20);
		assertEquals(299, h.air());
		assertFalse(h.feed());
		assertEquals(1000, h.spent());

		assertEquals(100, QuantumRule.helmet(FULL, 100, 20).air());
		assertEquals(0, QuantumRule.helmet(FULL, 100, 20).spent());
		assertEquals(50, QuantumRule.helmet(999, 50, 20).air());
	}

	@Test
	void quantumHelmetFeedsForTenThousand() {
		Helmet h = QuantumRule.helmet(FULL, 300, 17);
		assertTrue(h.feed());
		assertEquals(10000, h.spent());

		assertEquals(1, QuantumRule.FOOD_POINTS);
		assertEquals(0.9F, QuantumRule.FOOD_SATURATION_MODIFIER);
		assertFalse(QuantumRule.helmet(FULL, 300, 18).feed());
		assertFalse(QuantumRule.helmet(9999, 300, 0).feed());
	}

	@Test
	void helmetPaysAirBeforeFood() {
		Helmet h = QuantumRule.helmet(10500, 10, 5);
		assertEquals(210, h.air());
		assertFalse(h.feed());
		assertEquals(1000, h.spent());

		Helmet both = QuantumRule.helmet(11000, 10, 5);
		assertTrue(both.feed());
		assertEquals(11000, both.spent());
	}

	@Test
	void chestplateAlwaysPutsOutFire() {
		assertTrue(QuantumRule.CHESTPLATE_PUTS_OUT_FIRE);
	}

	// ------------------------------------------------ leggings

	@Test
	void leggingsPushWhileSprintingOnTheGroundAndPayEveryTenTicks() {
		State state = new State();
		int spent = 0;
		for (int tick = 1; tick <= 20; tick++) {
			Leggings l = QuantumRule.leggings(state, FULL, true, false, 0.2, 0, true, false, false, true);
			assertEquals(0.2199999988079071, l.push(), EPS);
			assertEquals(0, l.rise(), EPS);
			assertEquals(tick % 10 == 0 ? 1000 : 0, l.spent());
			spent += l.spent();
		}
		assertEquals(2000, spent);
		assertEquals(0, state.speedTicker());
	}

	@Test
	void leggingsNeedMovementSprintAndCharge() {
		State state = new State();
		assertSame(Leggings.NONE, QuantumRule.leggings(state, FULL, true, false, 0.05, 0.05, true, false, false, true));
		assertSame(Leggings.NONE, QuantumRule.leggings(state, FULL, false, false, 0.5, 0, true, false, false, true));
		assertSame(Leggings.NONE, QuantumRule.leggings(state, FULL, true, false, 0.5, 0, false, true, false, true));
		assertSame(Leggings.NONE, QuantumRule.leggings(state, 999, true, false, 0.5, 0, true, false, false, true));
		assertEquals(0, state.speedTicker());
		// With the setting off, Boost is what counts.
		assertEquals(0.2199999988079071,
				QuantumRule.leggings(state, FULL, true, false, 0.5, 0, false, true, false, false).push(), EPS);
	}

	@Test
	void leggingsInWaterAreSlowerAndLiftWithJump() {
		Leggings l = QuantumRule.leggings(new State(), FULL, false, true, 0, 0, true, false, true, true);
		assertEquals(0.10000000149011612, l.push(), EPS);
		assertEquals(0.10000000149011612, l.rise(), EPS);

		Leggings noJump = QuantumRule.leggings(new State(), FULL, false, true, 0, 0, true, false, false, true);
		assertEquals(0.10000000149011612, noJump.push(), EPS);
		assertEquals(0, noJump.rise(), EPS);
	}

	// ------------------------------------------------ boots

	@Test
	void boostedJumpSpeedsUpAndFades() {
		State state = new State();
		Boots first = QuantumRule.boots(state, FULL, true, false, 0.2, 0.0, -0.1, true, true, 0);
		assertEquals(0.7000000000000001, first.xSpeed(), EPS);
		assertEquals(0.30000001192092896, first.ySpeed(), EPS);
		assertEquals(-0.35000000000000003, first.zSpeed(), EPS);
		assertEquals(0.75F, state.jumpCharge());
		assertEquals(0, first.spent());

		Boots second = QuantumRule.boots(state, FULL, false, false, 0.7, 0.30000001192092896, 0, true, true, 0);
		assertEquals(0.5250000208616257, second.ySpeed(), EPS);
		assertEquals(0.7, second.xSpeed(), EPS);
		assertEquals(0.5625F, state.jumpCharge());
	}

	@Test
	void releasingTheKeysEndsTheJumpAndTheGroundRechargesIt() {
		State state = new State();
		QuantumRule.boots(state, FULL, true, false, 0, 0, 0, true, true, 0);
		QuantumRule.boots(state, FULL, false, false, 0, 0.2, 0, false, false, 0);
		assertEquals(0.0F, state.jumpCharge());

		Boots landed = QuantumRule.boots(state, FULL, true, false, 0, -0.08, 0, false, false, 0);
		assertEquals(1.0F, state.jumpCharge());
		assertEquals(1000, landed.spent());
	}

	@Test
	void noBoostedJumpInWater() {
		Boots b = QuantumRule.boots(new State(), FULL, false, true, 0.2, 0, 0, true, true, 0);
		assertEquals(0, b.ySpeed(), EPS);
		assertEquals(0.2, b.xSpeed(), EPS);
	}

	@Test
	void onlyPositiveHorizontalSpeedsAreCapped() {
		Boots b = QuantumRule.boots(new State(), FULL, false, false, 8, -1, -8, false, false, 0);
		assertEquals(6.0, b.xSpeed(), EPS);
		assertEquals(-8.0, b.zSpeed(), EPS);
	}

	@Test
	void quantumBootsSwallowAFall() {
		State state = new State();
		float fall = 0;
		for (int tick = 0; tick < 8; tick++) {
			Boots b = QuantumRule.boots(state, FULL, false, false, 0, -1, 0, false, false, fall + 1.5F);
			fall = b.fallDistance();
			assertEquals(0, b.spent());
		}
		assertEquals(4.0F, fall);
		assertEquals(8.0F, state.fallStorage());

		Boots landed = QuantumRule.boots(state, FULL, true, false, 0, 0, 0, false, false, fall);
		assertEquals(3.0F, landed.fallDistance());
		assertEquals(0.0F, state.fallStorage());
		// A stored fall of 9 is worth 6 damage: no charge.
		assertEquals(0, landed.spent());
	}

	@Test
	void aLongFallCostsAThousand() {
		State state = new State();
		float fall = 0;
		for (int tick = 0; tick < 11; tick++) {
			fall = QuantumRule.boots(state, FULL, false, false, 0, -1, 0, false, false, fall + 2.0F).fallDistance();
		}
		assertEquals(11.0F, state.fallStorage());
		// 12 stored on landing: ceil(12 - 3) = 9 damage, above 8.
		assertEquals(1000, QuantumRule.boots(state, FULL, true, false, 0, 0, 0, false, false, fall).spent());

		State eleven = new State();
		fall = 0;
		for (int tick = 0; tick < 10; tick++) {
			fall = QuantumRule.boots(eleven, FULL, false, false, 0, -1, 0, false, false, fall + 2.0F).fallDistance();
		}
		// 11 stored on landing: 8 damage, free.
		assertEquals(0, QuantumRule.boots(eleven, FULL, true, false, 0, 0, 0, false, false, fall).spent());
	}

	@Test
	void waterClearsTheStoredFall() {
		State state = new State();
		QuantumRule.boots(state, FULL, false, false, 0, -1, 0, false, false, 5);
		assertEquals(1.0F, state.fallStorage());
		Boots b = QuantumRule.boots(state, FULL, false, true, 0, -1, 0, false, false, 0.5F);
		assertEquals(0.0F, state.fallStorage());
		assertEquals(0.5F, b.fallDistance());
	}

	@Test
	void withoutAThousandTheFallIsLeftAlone() {
		State state = new State();
		QuantumRule.boots(state, FULL, false, false, 0, -1, 0, false, false, 5);
		Boots b = QuantumRule.boots(state, 999, false, false, 0, -1, 0, false, false, 6);
		assertEquals(6.0F, b.fallDistance());
		assertEquals(0.0F, state.fallStorage());
		assertEquals(0, b.spent());
	}

	@Test
	void rechargeAndFallCanBothBePaidInOneTick() {
		State state = new State();
		QuantumRule.boots(state, FULL, true, false, 0, 0, 0, true, true, 0);
		float fall = 0;
		for (int tick = 0; tick < 11; tick++) {
			fall = QuantumRule.boots(state, FULL, false, false, 0, -1, 0, false, false, fall + 2.0F).fallDistance();
		}
		assertEquals(2000, QuantumRule.boots(state, FULL, true, false, 0, 0, 0, false, false, fall).spent());
		// With 1999 the recharge leaves 999: the fall is not soaked.
		State poor = new State();
		QuantumRule.boots(poor, FULL, true, false, 0, 0, 0, true, true, 0);
		QuantumRule.boots(poor, FULL, false, false, 0, -1, 0, false, false, 5);
		Boots b = QuantumRule.boots(poor, 1999, true, false, 0, 0, 0, false, false, 4);
		assertEquals(1000, b.spent());
		assertEquals(4.0F, b.fallDistance());
		assertEquals(0.0F, poor.fallStorage());
	}

	/** The helmet starves the player only below the feeding cost and at food level 0. */
	@Test
	void helmetStarvesOnlyWithoutTheFeedingCostAtFoodZero() {
		assertTrue(QuantumRule.starves(QuantumRule.FOOD_COST - 1, 0));
		assertTrue(QuantumRule.starves(0, 0));
		assertFalse(QuantumRule.starves(QuantumRule.FOOD_COST, 0));
		assertFalse(QuantumRule.starves(QuantumRule.FOOD_COST - 1, 1));
		assertFalse(QuantumRule.starves(0, 20));
	}
}
