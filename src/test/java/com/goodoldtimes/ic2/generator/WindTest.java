package com.goodoldtimes.ic2.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The server's wind walk, with a scripted random and no game. */
class WindTest {
	/** Hands out the scripted rolls in order, then repeats the last one. */
	private static final class Script {
		final Deque<Integer> rolls = new ArrayDeque<>();
		int last;

		Script(Integer... rolls) {
			this.rolls.addAll(List.of(rolls));
		}

		int roll(int bound) {
			if (!rolls.isEmpty()) {
				last = rolls.poll();
			}
			return last;
		}
	}

	@ParameterizedTest
	@CsvSource({"0, 10", "9, 19"})
	void startsAtTenPlusARollOfZeroToNine(int roll, int start) {
		assertEquals(start, new Wind(bound -> roll).strength());
	}

	/** Strength, rise roll, fall roll, strength after the update. */
	@ParameterizedTest
	@CsvSource({
		"20, 10, 99, 21",
		"20, 11, 10, 19",
		"20, 11, 11, 20",
		"25, 5, 99, 26",
		"25, 6, 10, 24",
		"5, 11, 5, 4",
		"5, 11, 6, 5",
		"30, 0, 99, 31",
		"31, 0, 0, 30"})
	void aRollAtOrBelowTheChanceSucceedsAndTheRiseIsTriedFirst(int strength, int up, int down, int after) {
		Script script = new Script(0, up, down);
		Wind wind = new Wind(script::roll);
		wind.setStrength(strength);

		wind.update();

		assertEquals(after, wind.strength());
	}

	@Test
	void alwaysRollingZeroTheWalkTopsOutAt31() {
		Wind wind = new Wind(bound -> 0);
		int max = Integer.MIN_VALUE;
		for (int i = 0; i < 1000; i++) {
			wind.update();
			max = Math.max(max, wind.strength());
		}
		// the rise chance at 30 is 0, and 0 <= 0; at 31 it is -1
		assertEquals(20 + 10 + 1, max);
	}

	@Test
	void failingEveryRiseAndPassingEveryFallTheWalkBottomsOutAtMinusOne() {
		int[] calls = {0};
		// first roll the start, then alternate: rise roll 99 (fails), fall roll 0
		Wind wind = new Wind(bound -> calls[0]++ == 0 ? 0 : (calls[0] % 2 == 0 ? 99 : 0));
		int min = Integer.MAX_VALUE;
		for (int i = 0; i < 1000; i++) {
			wind.update();
			min = Math.min(min, wind.strength());
		}
		// the fall chance at 0 is 0, and 0 <= 0; at -1 it is -1
		assertEquals(10 - 10 - 1, min);
	}

	@Test
	void theWindUpdatesOnTheFirstTickAndThenEvery128() {
		int[] rolls = {0};
		Wind wind = new Wind(bound -> {
			rolls[0]++;
			return 99;
		});
		rolls[0] = 0;

		for (int i = 0; i < 2 * Wind.UPDATE_PERIOD + 1; i++) {
			wind.tick();
		}

		// three updates, two rolls each (rise and fall both fail)
		assertEquals(3 * 2, rolls[0]);
	}
}
