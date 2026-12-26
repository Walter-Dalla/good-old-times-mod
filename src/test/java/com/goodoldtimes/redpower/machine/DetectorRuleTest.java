package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.redpower.machine.DetectorRule.Mode;
import com.goodoldtimes.redpower.machine.DetectorRule.State;
import org.junit.jupiter.api.Test;

/** The signal of the item detector, tick by tick: # lit, . dark. The rows come from stepping the statements of the original. */
class DetectorRuleTest {
	/** Steps a rule and keeps its state. */
	private static final class Detector {
		private Mode mode;
		private State state = State.DARK;

		private Detector(Mode mode) {
			this.mode = mode;
		}

		private Detector pass(int count) {
			state = DetectorRule.passed(mode, state, count);
			return this;
		}

		private void sent(boolean blocked) {
			state = DetectorRule.sent(mode, state, blocked);
		}

		private String run(int ticks) {
			StringBuilder shown = new StringBuilder();
			for (int tick = 0; tick < ticks; tick++) {
				state = DetectorRule.tick(mode, state);
				shown.append(state.lit() ? '#' : '.');
			}
			return shown.toString();
		}
	}

	@Test
	void aPulseForEachItem() {
		assertEquals("##..##..##....", new Detector(Mode.ITEMS).pass(3).run(14));
	}

	@Test
	void aPulseForEachStack() {
		assertEquals("##......", new Detector(Mode.STACKS).pass(3).run(8));
		assertEquals("##..##..", new Detector(Mode.STACKS).pass(3).pass(64).run(8));
	}

	/** What comes in the tick after the last pulse went dark begins at once. */
	@Test
	void moreItemsAddToThePulses() {
		Detector detector = new Detector(Mode.ITEMS).pass(1);
		assertEquals("##.", detector.run(3));
		assertEquals("##..##.......", detector.pass(2).run(13));
	}

	@Test
	void stateInTheMiddleOfAPulse() {
		Detector detector = new Detector(Mode.ITEMS).pass(2);
		detector.run(3);
		assertEquals(new State(false, true, 1), detector.state);
	}

	@Test
	void litWhileBlocked() {
		Detector detector = new Detector(Mode.BLOCKED).pass(3);
		detector.sent(false);
		assertEquals("..", detector.run(2));
		detector.sent(true);
		assertEquals("###", detector.run(3));
		detector.sent(true);
		assertEquals("###", detector.run(3));
		detector.sent(false);
		assertEquals("..", detector.run(2));
	}

	/** Until something is sent it stays as it was; what blocks it forgets the pulses. */
	@Test
	void modeChangedInTheMiddleOfAPulse() {
		Detector detector = new Detector(Mode.ITEMS).pass(5);
		detector.run(1);
		detector.mode = Mode.BLOCKED;
		assertEquals("####", detector.run(4));
		assertEquals(4, detector.state.pending());
		detector.sent(false);
		assertEquals(new State(false, true, 4), detector.state);
		detector.sent(true);
		assertEquals(new State(true, false, 0), detector.state);
		detector.mode = Mode.ITEMS;
		assertEquals("......", detector.run(6));
	}

	@Test
	void blockedOutputSaysNothingInTheOtherModes() {
		for (Mode mode : new Mode[] {Mode.ITEMS, Mode.STACKS}) {
			Detector detector = new Detector(mode);
			detector.sent(true);
			assertEquals("...", detector.run(3));
		}
	}
}
