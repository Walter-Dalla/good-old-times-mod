package com.goodoldtimes.ee2.torch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The numbers come from stepping BlockEETorch.java:246-279 in jshell. */
class InterdictionRuleTest {
	private static final double SIDE = 0.22;
	private static final double UP = 0.12000000000000001;

	@Test
	void sidewaysItIsAlwaysTheSameSpeedAwayFromTheCorner() {
		check(3, 0, 0, SIDE, 0, 0);
		check(0.5, 0, 0.5, SIDE, 0, SIDE);
		check(-3, 1, 2, -SIDE, 0.022040815833879977, SIDE);
		check(-2.75, 1.5, 1.5, -SIDE, 0.04453488584716751, SIDE);
	}

	/** The push up fades with the distance; between 0.12 and 0.2 it stays as it is, above that it falls to 0.12. */
	@Test
	void aStrongPushUpBecomesAFixedOne() {
		check(0.5, 4, 0.5, SIDE, 0.06347107296147622, SIDE);
		check(0, 3, 0, 0, 0.1599999964237213, 0);
		check(0, 2.7, 0, 0, UP, 0);
		check(1, 1, 1, SIDE, UP, SIDE);
	}

	@Test
	void whatIsCloseBelowIsPushedUp() {
		check(1, -1, -1, SIDE, UP, -SIDE);
		check(2, -1, 0, SIDE, UP, 0);
		check(0, -1.5, 0, 0, UP, 0);
	}

	@Test
	void nothingIsPushedPastSixBlocks() {
		check(6, 0, 0, SIDE, 0, 0);
		assertNull(InterdictionRule.push(6.001, 0, 0));
		assertNull(InterdictionRule.push(4, 4, 3));
	}

	/** The original divides by zero there. */
	@Test
	void nothingIsPushedOnTheCornerItself() {
		assertNull(InterdictionRule.push(0, 0, 0));
	}

	/** BlockEETorch.java:104-111 and 138-143. */
	@Test
	void theSignalGivesOnePushMore() {
		assertEquals(1, InterdictionRule.pushes(0));
		assertEquals(2, InterdictionRule.pushes(1));
		assertEquals(2, InterdictionRule.pushes(InterdictionRule.POWERED_TICKS));
		assertEquals(16, InterdictionRule.POWERED_TICKS);
		assertEquals(3, InterdictionRule.NOTICE_PUSHES);
	}

	private static void check(double x, double y, double z, double pushX, double pushY, double pushZ) {
		InterdictionRule.Push push = InterdictionRule.push(x, y, z);
		assertNotNull(push);
		// The sum turns -0.0 into 0.0.
		assertEquals(pushX, push.x() + 0.0);
		assertEquals(pushY, push.y() + 0.0);
		assertEquals(pushZ, push.z() + 0.0);
	}
}
