package com.goodoldtimes.ee2.device;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.device.MindStoneRule.State;

/** Expected numbers from stepping the statements of ItemMindStone.java:43-71 with the cost of a level the game asks now. */
class MindStoneRuleTest {
	@Test
	void aPointGoesFromTheBarToTheStone() {
		assertEquals(new State(5, 0.44117647F, 1), times(1, new State(5, 0.5F, 0), MindStoneRule::store));
	}

	@Test
	void withoutAPointInTheBarAWholeLevelGoes() {
		assertEquals(new State(4, 0.0F, 15), times(1, new State(5, 0.0F, 0), MindStoneRule::store));
		assertEquals(new State(2, 0.01F, 46), times(3, new State(5, 0.01F, 7), MindStoneRule::store));
		assertEquals(new State(29, 0.0F, 219), times(2, new State(31, 0.0F, 0), MindStoneRule::store));
	}

	@Test
	void atLevelZeroItGoesOnAndThePlayerOwes() {
		assertEquals(new State(0, -0.09740262F, 22), times(8, new State(2, 0.5F, 0), MindStoneRule::store));
		State owing = times(10, new State(0, 0.0F, 0), MindStoneRule::store);
		assertEquals(new State(0, -1.4285716F, 10), owing);
		assertEquals(new State(0, -2.9802322E-8F, 0), MindStoneRule.giveBack(owing));
	}

	@Test
	void aUseGivesOneLevelBack() {
		State full = new State(0, 0.0F, 30);
		assertEquals(new State(1, 0.0F, 23), times(1, full, MindStoneRule::giveBack));
		assertEquals(new State(2, 0.0F, 14), times(2, full, MindStoneRule::giveBack));
		assertEquals(new State(3, 0.23076937F, 0), times(5, full, MindStoneRule::giveBack));
	}

	private static State times(int times, State from, UnaryOperator<State> rule) {
		State state = from;
		for (int i = 0; i < times; i++) {
			state = rule.apply(state);
		}
		return state;
	}
}
