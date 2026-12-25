package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.GateState.LEFT;
import static com.goodoldtimes.redpower.logic.GateState.RIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.logic.EdgeRulesTest.Gate;
import org.junit.jupiter.api.Test;

/** The RS latch in its four modes. The same sequences run beside the original in the oracle case redpower-gates. */
class LatchRuleTest {
	private static Gate latch(int mode, boolean wired, Integer... draws) {
		Gate gate = new Gate(new LatchRule(), wired, draws);
		if (mode != 0) {
			gate.config(mode);
		}
		return gate;
	}

	@Test
	void aLatchJustPlacedLightsRightAndBackWithNoDraw() {
		Gate gate = latch(0, false);
		assertEquals("RB RB RB", gate.lit(2));
		assertEquals(GateState.NO_TICK, gate.state.tickAt());
	}

	/** With a wire on each input side and without, whatever the length of the pulse. */
	@Test
	void theSwapShowsOnlyTheWinningInputSideForTwoTicks() {
		for (boolean wired : new boolean[] {false, true}) {
			for (int length : new int[] {1, 2, 3, 6}) {
				String[][] modes = {{"L L LF LF LF LF LF LF LF", "R R RB RB RB RB RB RB RB"},
						{"L L BL BL BL BL BL BL BL", "R R RF RF RF RF RF RF RF"}};
				for (int mode = 0; mode < 2; mode++) {
					Gate gate = latch(mode, wired);
					assertEquals(mode == 0 ? "RB" : "RF", gate.lit());
					for (int swap = 0; swap < 2; swap++) {
						int side = swap == 0 ? LEFT : RIGHT;
						gate.on(side);
						StringBuilder lit = new StringBuilder(gate.lit());
						for (int tick = 1; tick <= 8; tick++) {
							if (tick == length) {
								gate.off(side);
							}
							gate.tick();
							lit.append(' ').append(gate.lit());
						}
						assertEquals(modes[mode][swap], lit.toString(), "wired " + wired + " length " + length);
					}
				}
			}
		}
	}

	@Test
	void bothInputsTurnEverythingOffAndTheOneThatStaysDecides() {
		Gate gate = latch(0, false);
		gate.on(RIGHT | LEFT);
		assertEquals("L L - - -", gate.lit(4));
		gate.off(RIGHT);
		gate.run(4);
		assertEquals("LF", gate.lit());

		gate.on(RIGHT);
		gate.run(4);
		assertEquals("-", gate.lit());
		gate.off(LEFT);
		gate.run(4);
		assertEquals("RB", gate.lit());
	}

	@Test
	void withNothingLeftThereIsADraw() {
		for (int draw = 0; draw < 2; draw++) {
			Gate gate = latch(0, false, draw);
			gate.on(RIGHT | LEFT);
			gate.run(4);
			gate.off(RIGHT | LEFT);
			gate.run(4);
			assertEquals(draw == 0 ? "LF" : "RB", gate.lit());
		}
	}

	@Test
	void modesTwoAndThreeDrawWhenChosenAndLightOneSide() {
		String[][] drawn = {{"B", "F"}, {"F", "B"}};
		for (int mode = 2; mode < 4; mode++) {
			for (int draw = 0; draw < 2; draw++) {
				Gate gate = latch(mode, false, draw);
				String lit = drawn[mode - 2][draw];
				assertEquals("- - " + lit + " " + lit, gate.lit(3), "mode " + mode);
			}
		}
	}

	@Test
	void modesTwoAndThreeGoDarkWithBothInputs() {
		Gate gate = latch(2, false, 0, 1);
		gate.run(2);
		gate.on(LEFT);
		gate.run(2);
		assertEquals("F", gate.lit());
		gate.on(RIGHT);
		gate.run(2);
		assertEquals("-", gate.lit());
		gate.off(LEFT);
		gate.run(2);
		assertEquals("B", gate.lit());
		gate.on(LEFT);
		gate.run(2);
		gate.off(RIGHT | LEFT);
		gate.run(2);
		assertEquals("F", gate.lit());
	}

	@Test
	void aChangeInTheTickThatIsDueIsKeptAndNotAnswered() {
		Gate gate = latch(0, false);
		gate.on(LEFT);
		gate.off(LEFT);
		gate.run(1);
		gate.now++;
		gate.on(RIGHT);
		assertEquals(RIGHT, gate.state.inputs());
		assertEquals("L", gate.lit());
		gate.gateTick();
		// The gate reads again once it tells what it lights, and swaps back.
		assertEquals("R R RB", gate.lit(2));
	}

	@Test
	void aModeChangeKeepsDisabled() {
		Gate gate = latch(0, false);
		gate.on(RIGHT | LEFT);
		gate.run(10);
		assertEquals("-", gate.lit());
		gate.config(1);
		assertTrue(gate.state.is(GateState.DISABLED));
		assertFalse(gate.state.is(GateState.POWERED));
		assertEquals("- - - - - - -", gate.lit(6));
		// Its tick is still pending, so it wakes.
		gate.off(LEFT);
		gate.run(4);
		assertEquals("RF", gate.lit());
	}

	/** Kept from the original. */
	@Test
	void modesZeroTwoThreeZeroWithBothInputsHeldLeaveItDead() {
		Gate gate = latch(0, false);
		gate.on(RIGHT | LEFT);
		gate.run(10);
		for (int mode : new int[] {2, 3, 0}) {
			gate.config(mode);
			gate.run(6);
		}
		assertEquals(GateState.NO_TICK, gate.state.tickAt());
		gate.off(RIGHT | LEFT);
		gate.run(50);
		gate.on(LEFT);
		gate.run(50);
		assertEquals("-", gate.lit());
		assertEquals(GateState.NO_TICK, gate.state.tickAt());
	}
}
