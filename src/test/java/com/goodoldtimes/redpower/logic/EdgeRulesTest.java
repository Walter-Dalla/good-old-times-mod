package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.GateState.BACK;
import static com.goodoldtimes.redpower.logic.GateState.FRONT;
import static com.goodoldtimes.redpower.logic.GateState.LEFT;
import static com.goodoldtimes.redpower.logic.GateState.RIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The gates that answer to an edge, tick by tick. The same sequences run beside the original in the oracle case redpower-gates. */
class EdgeRulesTest {
	/** Hosts one rule as {@link GateState.Rule} says, with a switch on each side. */
	static final class Gate {
		final GateState.Rule rule;
		private final Deque<Integer> draws = new ArrayDeque<>();
		private final boolean wired;
		GateState state;
		long now = 1000;
		long dayTime;
		private int inputs;

		/** @param wired whether each input side has a wire, on which the gate reads back what it lights there */
		Gate(GateState.Rule rule, boolean wired, Integer... draws) {
			this.rule = rule;
			this.wired = wired;
			this.draws.addAll(List.of(draws));
			state = rule.placed();
			notice();
		}

		Gate(GateState.Rule rule, Integer... draws) {
			this(rule, false, draws);
		}

		void on(int sides) {
			inputs |= sides;
			notice();
		}

		void off(int sides) {
			inputs &= ~sides;
			notice();
		}

		void config(int value) {
			state = rule.onConfig(state, value);
			notice();
		}

		void click() {
			state = rule.onClick(state);
			notice();
		}

		void tick() {
			now++;
			gateTick();
		}

		/** The gate's own part of a tick whose time has already come. */
		void gateTick() {
			dayTime++;
			if (state.isDue(now)) {
				step(rule.onTick(state, read(), now, bound -> draws.removeFirst()));
				step(rule.afterTick(state, read(), now));
			}
			step(rule.eachTick(state, now, dayTime));
		}

		void run(int ticks) {
			for (int i = 0; i < ticks; i++) {
				tick();
			}
		}

		/** The sides lit now and after each of the next ticks. */
		String lit(int ticks) {
			StringBuilder lit = new StringBuilder(lit());
			for (int i = 0; i < ticks; i++) {
				tick();
				lit.append(' ').append(lit());
			}
			return lit.toString();
		}

		String lit() {
			String names = "RBLF";
			StringBuilder lit = new StringBuilder();
			for (int side = 0; side < 4; side++) {
				lit.append((state.outputs() >> side & 1) != 0 ? names.charAt(side) : "");
			}
			return lit.isEmpty() ? "-" : lit.toString();
		}

		private int read() {
			return (inputs | (wired ? state.outputs() : 0)) & rule.inputSides();
		}

		private void notice() {
			step(rule.onInput(state, read(), now));
		}

		private void step(GateState next) {
			boolean changed = next.outputs() != state.outputs() || next.flags() != state.flags();
			state = next;
			if (changed) {
				notice();
			}
		}
	}

	@Test
	void aStateSharesItsArraysWithNobody() {
		int[] strengths = {1, 2};
		GateState state = GateState.EMPTY.withStrengths(strengths);
		strengths[0] = 9;
		state.strengths()[1] = 9;
		assertEquals(GateState.EMPTY.withStrengths(new int[] {1, 2}), state);
		assertEquals(GateState.EMPTY.withStrengths(new int[] {1, 2}).hashCode(), state.hashCode());
		assertNotEquals(GateState.EMPTY, state);
	}

	@Test
	void theEarlierOfTwoTicksStays() {
		GateState asked = GateState.EMPTY.ask(100, 4);
		assertEquals(104, asked.tickAt());
		assertEquals(102, asked.ask(100, 2).tickAt());
		assertEquals(104, asked.ask(103, 2).tickAt());
	}

	@Test
	void thePulseFormerPulsesOnceUntilTheInputFalls() {
		Gate gate = new Gate(EdgeRules.PULSE_FORMER);
		gate.on(BACK);
		assertEquals("F F - - - -", gate.lit(5));
		gate.off(BACK);
		gate.on(BACK);
		assertEquals("F F -", gate.lit(2));
	}

	@Test
	void anInputShorterThanThePulseDoesNotCutIt() {
		Gate gate = new Gate(EdgeRules.PULSE_FORMER);
		gate.on(BACK);
		gate.off(BACK);
		assertEquals("F F - -", gate.lit(3));
	}

	@Test
	void theToggleLatchSwapsTwoTicksAfterARise() {
		Gate gate = new Gate(EdgeRules.TOGGLE_LATCH);
		gate.on(RIGHT);
		assertEquals("F F B B", gate.lit(3));
		gate.off(RIGHT);
		assertEquals("B B B", gate.lit(2));
		gate.on(LEFT);
		assertEquals("B B F", gate.lit(2));
	}

	@Test
	void bothInputsTogetherDoNotSwapTheToggleLatch() {
		Gate gate = new Gate(EdgeRules.TOGGLE_LATCH);
		gate.on(RIGHT | LEFT);
		assertEquals("F F F F", gate.lit(3));
	}

	@Test
	void aClickSwapsTheToggleLatchAtOnce() {
		Gate gate = new Gate(EdgeRules.TOGGLE_LATCH);
		gate.click();
		assertEquals("B B", gate.lit(1));
		gate.click();
		assertEquals("F", gate.lit());
	}

	@Test
	void theRepeaterCopiesAfterEachOfItsDelays() {
		Gate gate = new Gate(EdgeRules.REPEATER);
		for (int delay : new int[] {2, 4, 6, 8, 16, 32, 64, 128, 256, 2}) {
			gate.on(BACK);
			gate.run(delay - 1);
			assertEquals("-", gate.lit(), "delay " + delay);
			gate.tick();
			assertEquals("F", gate.lit(), "delay " + delay);
			gate.off(BACK);
			gate.run(delay - 1);
			assertEquals("F", gate.lit(), "delay " + delay);
			gate.tick();
			assertEquals("-", gate.lit(), "delay " + delay);
			gate.click();
		}
	}

	@Test
	void theRepeaterIgnoresItsInputWhileItWaits() {
		Gate gate = new Gate(EdgeRules.REPEATER);
		gate.click();
		gate.on(BACK);
		gate.tick();
		gate.off(BACK);
		// The pulse still comes out, and lasts the whole delay.
		assertEquals("- - - F F F F -", gate.lit(7));
	}

	@Test
	void theSynchroniserWaitsForBothRisesInAnyOrder() {
		for (int first : new int[] {RIGHT, LEFT}) {
			Gate gate = new Gate(EdgeRules.SYNCHRONISER);
			gate.on(first);
			gate.off(first);
			gate.run(20);
			assertEquals("-", gate.lit());
			gate.on((RIGHT | LEFT) & ~first);
			assertEquals("- - F F - -", gate.lit(5));
		}
	}

	@Test
	void backClearsTheSynchroniserExceptDuringThePulse() {
		Gate gate = new Gate(EdgeRules.SYNCHRONISER);
		gate.on(RIGHT);
		gate.on(BACK);
		gate.off(BACK);
		gate.on(LEFT);
		assertEquals("- - - -", gate.lit(3));
		gate.off(RIGHT);
		gate.on(RIGHT);
		gate.run(2);
		gate.on(BACK);
		assertEquals("F F -", gate.lit(2));
	}

	/** Kept from the original: only BACK gets the gate out of there. */
	@Test
	void theSynchroniserLocksOnTwoRisesDuringThePulse() {
		for (boolean inTheTickItEnds : new boolean[] {false, true}) {
			Gate gate = new Gate(EdgeRules.SYNCHRONISER);
			gate.on(RIGHT | LEFT);
			gate.off(RIGHT | LEFT);
			gate.run(inTheTickItEnds ? 3 : 2);
			assertEquals("F", gate.lit());
			if (inTheTickItEnds) {
				gate.now++;
				gate.on(RIGHT | LEFT);
				gate.gateTick();
			} else {
				gate.on(RIGHT | LEFT);
				gate.run(2);
			}
			assertEquals("- - - -", gate.lit(3));
			assertEquals(GateState.NO_TICK, gate.state.tickAt());
			gate.off(RIGHT | LEFT);
			gate.on(RIGHT | LEFT);
			assertEquals("- - - -", gate.lit(3));
			gate.off(RIGHT | LEFT);
			gate.on(BACK);
			gate.off(BACK);
			gate.run(4);
			gate.on(RIGHT | LEFT);
			assertEquals("- - F F -", gate.lit(4));
		}
	}

	@Test
	void theRandomiserDrawsEveryFourTicksAndHolds() {
		Gate gate = new Gate(EdgeRules.RANDOMISER, 7, 1, 2, 4);
		gate.on(BACK);
		assertEquals("- - RLF RLF RLF RLF L L L L R", gate.lit(10));
		gate.off(BACK);
		// The tick already asked draws nothing.
		assertEquals("R R R R R R", gate.lit(5));
		gate.on(BACK);
		assertEquals("R R F", gate.lit(2));
	}

	@Test
	void onlyTheToggleLatchAndTheRepeaterTakeAClick() {
		assertNull(EdgeRules.PULSE_FORMER.onClick(GateState.EMPTY));
		assertNull(EdgeRules.SYNCHRONISER.onClick(GateState.EMPTY));
		assertNull(EdgeRules.RANDOMISER.onClick(GateState.EMPTY));
		assertEquals(FRONT, EdgeRules.TOGGLE_LATCH.placed().outputs());
	}
}
