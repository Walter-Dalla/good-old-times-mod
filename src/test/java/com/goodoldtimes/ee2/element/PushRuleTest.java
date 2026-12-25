package com.goodoldtimes.ee2.element;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.element.PushRule.Push;

/** The push of the Swiftwolf's Rending Gale. */
class PushRuleTest {
	@Test
	void toTheSidesOnlyTheDirectionCounts() {
		assertEquals(new Push(0.12, 0.0, -0.12), PushRule.push(0.5, 0.0, -4.0));
		assertEquals(new Push(-0.12, 0.0, 0.0), PushRule.push(-5.9, 0.0, 0.0));
	}

	/** 0.02 x 216 x 3 / 81 up at three blocks above; the same below is past the limit and turns into the plain push up. */
	@Test
	void whatIsBelowIsRaisedToo() {
		assertEquals(0.16, PushRule.push(0.0, 3.0, 0.0).y(), 1.0E-6);
		assertEquals(0.12, PushRule.push(0.0, -3.0, 0.0).y());
		assertEquals(0.12, PushRule.push(0.0, 1.0, 0.0).y());
		assertEquals(-0.0675, PushRule.push(0.0, -4.0, 0.0).y(), 1.0E-6);
	}

	@Test
	void nothingMovesBeyondSixBlocksOrInTheMiddle() {
		assertEquals(Push.NONE, PushRule.push(0.0, 0.0, 6.01));
		assertEquals(Push.NONE, PushRule.push(0.0, 0.0, 0.0));
	}
}
