package com.goodoldtimes.ee2.charge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.charge.ChargeRule.Cue;
import com.goodoldtimes.ee2.charge.ChargeRule.Sound;
import com.goodoldtimes.ee2.charge.ChargeRule.State;
import com.goodoldtimes.ee2.charge.ChargeRule.Step;

/**
 * The charge of an item, against {@code ItemEECharged.doChargeTick}/{@code doUncharge} and {@code
 * EEBase.doCharge}. The original runs the tick from {@code PlayerInventory.tick}, once per game
 * tick for every slot, held or not.
 */
class ChargeRuleTest {
	private static final int MAX = 4;

	private static State after(State state, int ticks) {
		State current = state;
		for (int i = 0; i < ticks; i++) {
			current = ChargeRule.tick(current, MAX).state();
		}
		return current;
	}

	@Test
	void aPressRaisesTheGoalAndNotTheLevel() {
		assertEquals(new State(0, 1, 0), ChargeRule.raiseGoal(State.EMPTY, MAX));
		assertEquals(new State(1, 3, 4), ChargeRule.raiseGoal(new State(1, 2, 4), MAX));
	}

	@Test
	void theGoalStopsAtTheMaximum() {
		State climbing = new State(1, MAX, 3);
		assertEquals(climbing, ChargeRule.raiseGoal(climbing, MAX));
		State full = new State(MAX, MAX, 0);
		assertEquals(full, ChargeRule.raiseGoal(full, MAX));
	}

	@Test
	void inAnySlotTenTicksAreCountedAndTheEleventhRaisesTheLevel() {
		State start = new State(0, 1, 0);
		assertEquals(new State(0, 1, 10), after(start, 10));
		assertEquals(new State(1, 1, 0), after(start, 11));
	}

	@Test
	void aGoalOfTwoIsReachedAtTick22() {
		State start = new State(0, 2, 0);
		assertEquals(new State(1, 2, 10), after(start, 21));
		assertEquals(new State(2, 2, 0), after(start, 22));
		assertEquals(new State(2, 2, 0), after(start, 60));
	}

	@Test
	void aCountingTickSoundsHigherAsTheChargeGrows() {
		assertEquals(new Cue(Sound.TICK, 1.0F, 0.5F), ChargeRule.tick(new State(0, 1, 0), MAX).cue());
		assertEquals(new Cue(Sound.TICK, 1.0F, 0.5F + 25.0F / 41.0F), ChargeRule.tick(new State(2, 3, 5), MAX).cue());
	}

	@Test
	void theLevelReachedFlashes() {
		assertEquals(new Cue(Sound.FLASH, 1.0F, 0.5F + 10.0F / 41.0F), ChargeRule.tick(new State(0, 1, 10), MAX).cue());
	}

	@Test
	void nothingRisesNorSoundsAtTheGoal() {
		State full = new State(MAX, MAX, 0);
		assertEquals(new Step(full, null), ChargeRule.tick(full, MAX));
	}

	@Test
	void unchargingTakesOneLevelAndEndsTheClimb() {
		assertEquals(new Step(new State(2, 2, 0), new Cue(Sound.BREAK, 0.5F, 1.0F)), ChargeRule.uncharge(new State(3, 4, 7), MAX));
		assertEquals(new State(2, 2, 0), ChargeRule.uncharge(new State(3, 3, 0), MAX).state());
	}

	@Test
	void unchargingAtZeroStillSoundsAndDropsTheGoal() {
		assertEquals(new Step(State.EMPTY, new Cue(Sound.BREAK, 0.5F, 0.5F)), ChargeRule.uncharge(new State(0, 2, 6), MAX));
	}

	@Test
	void theBarHasTenPartsPerLevelAndOnePerTick() {
		assertEquals(0.0F, ChargeRule.fill(State.EMPTY, MAX));
		assertEquals(23.0F / 41.0F, ChargeRule.fill(new State(2, 3, 3), MAX));
		assertEquals(40.0F / 41.0F, ChargeRule.fill(new State(MAX, MAX, 0), MAX));
	}

	@Test
	void anItemWithoutChargeIgnoresEverything() {
		State state = new State(0, 1, 5);
		assertEquals(State.EMPTY, ChargeRule.raiseGoal(State.EMPTY, 0));
		assertEquals(new Step(state, null), ChargeRule.tick(state, 0));
		assertNull(ChargeRule.uncharge(State.EMPTY, 0).cue());
		assertEquals(0.0F, ChargeRule.fill(state, 0));
	}
}
