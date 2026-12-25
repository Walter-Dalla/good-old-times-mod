package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.GateState.BACK;
import static com.goodoldtimes.redpower.logic.GateState.LEFT;
import static com.goodoldtimes.redpower.logic.GateState.RIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.goodoldtimes.redpower.logic.EdgeRulesTest.Gate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The timer, the sequencer, the state cell and the counter, tick by tick. The same sequences run beside the original in the oracle case redpower-gates. */
class ClockRulesTest {
	private static final CounterRule COUNTER = new CounterRule();

	private static Gate clock(ClockRules rule, int interval) {
		Gate gate = new Gate(rule);
		gate.state = rule.withShown(gate.state, interval);
		return gate;
	}

	/** The ticks at which something comes on, counted from now. */
	private static List<Integer> rises(Gate gate, int ticks) {
		List<Integer> rises = new ArrayList<>();
		boolean lit = gate.state.outputs() != 0;
		for (int tick = 1; tick <= ticks; tick++) {
			gate.tick();
			boolean now = gate.state.outputs() != 0;
			if (now && !lit) {
				rises.add(tick);
			}
			lit = now;
		}
		return rises;
	}

	@Test
	void aTimerJustPlacedBeatsAtOnceAndThenEveryForty() {
		Gate gate = new Gate(ClockRules.TIMER);
		assertEquals(40, ClockRules.TIMER.shown(gate.state));
		assertEquals(38, gate.state.interval());
		assertEquals(List.of(1, 41, 81, 121), rises(gate, 130));
	}

	@Test
	void theTimerPulsesForTwoTicksAtTheIntervalShown() {
		assertEquals("- RLF RLF - - RLF RLF - - RLF", clock(ClockRules.TIMER, 4).lit(9));
		assertEquals("- RLF RLF - - - RLF RLF - -", clock(ClockRules.TIMER, 5).lit(9));
	}

	/** The timer lights the wires of its own side inputs and reads them back. */
	@Test
	void wiresOnItsSidesDoNotChangeTheTimer() {
		assertEquals(List.of(1, 41, 81, 121), rises(new Gate(ClockRules.TIMER, true), 130));
	}

	@Test
	void anyInputHoldsTheTimerAtZero() {
		for (int side : new int[] {RIGHT, BACK, LEFT}) {
			Gate gate = clock(ClockRules.TIMER, 40);
			gate.run(20);
			gate.on(side);
			assertEquals(List.of(), rises(gate, 200));
			gate.off(side);
			assertEquals(List.of(38, 78), rises(gate, 80));
		}
	}

	@Test
	void theSequencerTurnsWithTheDayClock() {
		Gate gate = clock(ClockRules.SEQUENCER, 6000);
		StringBuilder lit = new StringBuilder();
		for (int config = 0; config < 2; config++) {
			gate.config(config);
			for (long time = 0; time < 24_000; time += 6000) {
				for (long at : new long[] {time, time + 5999}) {
					gate.state = gate.rule.eachTick(gate.state, 1, at);
					lit.append(gate.lit());
				}
			}
			lit.append(' ');
		}
		assertEquals("RRBBLLFF LLBBRRFF ", lit.toString());
	}

	/** The original works in float and loses single ticks past 2^24; here a step always lasts its interval. */
	@Test
	void theSequencerKeepsItsStepInAnOldWorld() {
		GateState state = ClockRules.SEQUENCER.withShown(ClockRules.SEQUENCER.placed(), 5);
		long from = 5L * 200_000_000L;
		for (int tick = 0; tick < 100; tick++) {
			state = ClockRules.SEQUENCER.eachTick(state, 1, from + tick);
			long young = 5L * 4 * 50 + tick;
			assertEquals(ClockRules.SEQUENCER.eachTick(state, 1, young).outputs(), state.outputs(), "tick " + tick);
		}
	}

	@Test
	void theStateCellRunsItsThreeSteps() {
		Gate gate = clock(ClockRules.STATE_CELL, 6);
		gate.on(BACK);
		gate.off(BACK);
		assertEquals("- - L L L L L L F F - - -", gate.lit(12));
	}

	@Test
	void anInputHoldsTheStateCellAtZero() {
		Gate gate = clock(ClockRules.STATE_CELL, 6);
		gate.on(BACK);
		gate.run(50);
		assertEquals("L", gate.lit());
		gate.off(BACK);
		assertEquals("L L L L L L F F -", gate.lit(8));

		gate.on(BACK);
		gate.off(BACK);
		gate.run(4);
		gate.on(RIGHT);
		gate.run(50);
		gate.off(RIGHT);
		assertEquals("L L L L L L F", gate.lit(6));
	}

	@Test
	void theOtherConfigurationMirrorsTheStateCell() {
		Gate gate = clock(ClockRules.STATE_CELL, 6);
		gate.config(1);
		gate.on(BACK);
		gate.off(BACK);
		gate.run(3);
		assertEquals("R", gate.lit());
		gate.on(RIGHT);
		assertFalse(gate.state.is(GateState.DISABLED));
		gate.on(LEFT);
		gate.run(50);
		assertEquals("R", gate.lit());
	}

	@Test
	void theCounterStartsAtZeroOfTen() {
		Gate gate = new Gate(COUNTER);
		assertEquals("B", gate.lit());
		for (int count = 1; count <= 12; count++) {
			gate.on(RIGHT);
			gate.off(RIGHT);
			gate.tick();
			assertEquals(Math.min(count - 1, 10), gate.state.count());
			gate.tick();
			assertEquals(Math.min(count, 10), gate.state.count());
			assertEquals(count < 10 ? "-" : "F", gate.lit());
		}
	}

	@Test
	void theCounterAddsAndTakesByItsSteps() {
		Gate gate = new Gate(COUNTER);
		gate.state = COUNTER.withSettings(gate.state, 20, 7, 3);
		gate.on(RIGHT);
		gate.run(2);
		assertEquals(7, gate.state.count());
		gate.on(LEFT);
		gate.run(2);
		assertEquals(4, gate.state.count());
		gate.off(RIGHT | LEFT);
		gate.config(1);
		gate.on(RIGHT);
		gate.run(2);
		assertEquals(1, gate.state.count());
		gate.off(RIGHT);
		gate.on(RIGHT);
		gate.run(2);
		assertEquals(0, gate.state.count());
		gate.on(LEFT);
		gate.run(2);
		assertEquals(7, gate.state.count());
	}

	/** Kept from the original. */
	@Test
	void aLowerMaximumDoesNotCorrectTheCounterUntilTheNextRise() {
		Gate gate = new Gate(COUNTER);
		gate.state = COUNTER.withSettings(gate.state, 8, 8, 1);
		gate.on(RIGHT);
		gate.run(2);
		assertEquals("F", gate.lit());
		gate.state = COUNTER.withSettings(gate.state, 5, 8, 1);
		gate.run(10);
		assertEquals(8, gate.state.count());
		assertEquals("-", gate.lit());
		gate.on(LEFT);
		gate.run(2);
		assertEquals(5, gate.state.count());
		assertEquals("F", gate.lit());
	}
}
