package com.goodoldtimes.wirelessredstone.ether;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.wirelessredstone.ether.JamRule.Event;
import com.goodoldtimes.wirelessredstone.ether.JamRule.Step;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

/** The jammer's clocks, with the draws fixed. Expected numbers stepped from the original statements. */
class JamRuleTest {
	private static final IntUnaryOperator LOWEST = bound -> 0;
	private static final IntUnaryOperator HIGHEST = bound -> bound - 1;

	/** Ticks until the clock asks for something, with a jammer near or not. */
	private static int ticksUntil(JamRule rule, int clock, boolean near, Event event) {
		for (int ticks = 1; ticks < 10_000; ticks++) {
			Step step = rule.tick(clock, () -> near);
			if (step.event() != Event.NONE) {
				assertEquals(event, step.event());
				return ticks;
			}
			clock = step.clock();
		}
		throw new AssertionError("nothing in 10000 ticks");
	}

	/** Runs a target always in range from {@code from}, as the ticks of the world do, and says when bolts are fired. */
	private static List<Long> bolts(JamRule rule, long from, long to, IntUnaryOperator random) {
		List<Long> fired = new ArrayList<>();
		int clock = rule.start(random);
		for (long time = from + 1; time <= to; time++) {
			Step step = rule.tick(clock, () -> true);
			clock = step.clock();
			if (step.event() == Event.BOLT) {
				fired.add(time);
			}
			if (rule.isDrawnAgain(time, clock)) {
				clock = rule.start(random);
			}
		}
		return fired;
	}

	private static IntUnaryOperator draws(Integer... values) {
		Deque<Integer> left = new ArrayDeque<>(Arrays.asList(values));
		return bound -> left.isEmpty() ? 0 : left.removeFirst();
	}

	@Test
	void theFirstBoltAtABlockComesBetween201And400Ticks() {
		assertEquals(0, JamRule.BLOCK.start(LOWEST));
		assertEquals(-199, JamRule.BLOCK.start(HIGHEST));
		assertEquals(400, ticksUntil(JamRule.BLOCK, 0, true, Event.BOLT));
		assertEquals(201, ticksUntil(JamRule.BLOCK, -199, true, Event.BOLT));
	}

	@Test
	void aWaitingBlockIsDrawnAgainEvery600Ticks() {
		// In at 300, it would be hit at 700; drawn again at 600, it is hit at 1000.
		assertEquals(List.of(1000L), bolts(JamRule.BLOCK, 300, 1000, draws(0, 0)));
		// The latest a first bolt may come: 799 ticks after going in.
		assertEquals(List.of(1000L), bolts(JamRule.BLOCK, 201, 1000, draws(0, 0)));
		assertEquals(List.of(600L, 1000L), bolts(JamRule.BLOCK, 200, 1000, draws(0, 0)), "hit in the very tick of the draw");
		// Drawn at 601, the second draw may also bring it forward.
		assertEquals(List.of(801L), bolts(JamRule.BLOCK, 500, 900, draws(0, 199)));
	}

	@Test
	void aJammedBlockIsNotDrawnAgain() {
		assertTrue(JamRule.BLOCK.isDrawnAgain(1200, 0));
		assertTrue(JamRule.BLOCK.isDrawnAgain(1200, -350));
		assertFalse(JamRule.BLOCK.isDrawnAgain(1200, 1));
		assertFalse(JamRule.BLOCK.isDrawnAgain(1210, 0));
	}

	@Test
	void aJamLasts800To1599Ticks() {
		assertEquals(800, JamRule.term(LOWEST));
		assertEquals(1599, JamRule.term(HIGHEST));
		assertEquals(800, ticksUntil(JamRule.BLOCK, 800, false, Event.FREE), "with no jammer near it frees itself");
		assertEquals(1599, ticksUntil(JamRule.BLOCK, 1599, true, Event.BOLT), "with one near, a new bolt");
	}

	@Test
	void aBlockStaysJammedWhileTheNewBoltTravels() {
		Step step = JamRule.BLOCK.tick(1, () -> true);
		assertEquals(new Step(1200, Event.BOLT), step);
		assertTrue(JamRule.isJammed(step.clock()));
	}

	@Test
	void aWaitingBlockWithNoJammerLeftIsForgotten() {
		assertEquals(new Step(0, Event.FREE), JamRule.BLOCK.tick(-399, () -> false));
		assertFalse(JamRule.isJammed(0));
	}

	@Test
	void aFastPulseIsNeverJammed() {
		int clock = JamRule.BLOCK.start(HIGHEST);
		for (int tick = 1; tick <= 100_000; tick++) {
			Step step = JamRule.BLOCK.tick(clock, () -> true);
			assertEquals(Event.NONE, step.event());
			clock = tick % 200 == 0 ? JamRule.BLOCK.start(HIGHEST) : step.clock();
		}
	}

	@Test
	void aCreatureIsHitBetween1And100TicksAfterItsLastDraw() {
		for (JamRule rule : List.of(JamRule.PLAYER, JamRule.MOB)) {
			assertEquals(100, ticksUntil(rule, rule.start(LOWEST), true, Event.BOLT));
			assertEquals(1, ticksUntil(rule, rule.start(HIGHEST), true, Event.BOLT));
		}
	}

	@Test
	void aCreatureIsDrawnAgainEvery10Ticks() {
		// The draws of 0 and 89 are replaced before they fire; the third, at 20, fires at 25.
		assertEquals(List.of(25L), bolts(JamRule.MOB, 0, 29, draws(0, 89, 95)));
		assertEquals(List.of(), bolts(JamRule.MOB, 0, 5_000, LOWEST), "there is no limit to the delay");
		assertEquals(List.of(), bolts(JamRule.MOB, 0, 5_000, draws(50, 89)));
	}

	@Test
	void onlyAJammedPlayerKeepsTheJam() {
		assertTrue(JamRule.MOB.isDrawnAgain(20, 900));
		assertFalse(JamRule.PLAYER.isDrawnAgain(20, 900));
		assertTrue(JamRule.PLAYER.isDrawnAgain(20, -30));
		assertFalse(JamRule.MOB.isDrawnAgain(21, 900));
	}

	@Test
	void aJammedPlayerIsHitAgainAtEachMultipleOf200Left() {
		assertEquals(new Step(1000, Event.BOLT), JamRule.PLAYER.tick(1001, () -> true));
		assertEquals(new Step(1000, Event.NONE), JamRule.PLAYER.tick(1001, () -> false), "out of range it is still jammed");
		assertEquals(new Step(1000, Event.NONE), JamRule.BLOCK.tick(1001, () -> true));
		assertEquals(new Step(0, Event.FREE), JamRule.PLAYER.tick(1, () -> false));
	}

	@Test
	void theRangeIsBelow10Blocks() {
		assertTrue(JamRule.isInRange(99.999));
		assertFalse(JamRule.isInRange(100.0));
	}
}
