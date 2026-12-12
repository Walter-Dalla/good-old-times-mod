package com.goodoldtimes.ic2.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.goodoldtimes.ic2.generator.TankFakes.Taker;

/** The solar panel's rule, with a scripted sky and no game. */
class SolarRuleTest {
	private final GeneratorBuffer buffer = new GeneratorBuffer(GeneratorKind.SOLAR_PANEL);
	private boolean sky;

	@Test
	void aVisibleSunProducesOneEuPerTick() {
		sky = true;
		SolarRule rule = new SolarRule(0, () -> sky);
		Taker taker = new Taker();
		taker.tick(buffer, rule);
		assertEquals(0, taker.eu, "the first tick's fuel burns from the next tick");

		for (int i = 1; i <= 1000; i++) {
			taker.tick(buffer, rule);
			assertEquals(i, taker.eu);
		}
	}

	/**
	 * Phase 0: looks on the first tick and on tick 1 + 128. Clouding over after tick {@code k},
	 * every tick up to that look still produces.
	 */
	@ParameterizedTest
	@ValueSource(ints = {1, 60, 127, 128})
	void cloudingOverIsNoticedOnlyAtTheNextLook(int cloudAfter) {
		sky = true;
		SolarRule rule = new SolarRule(0, () -> sky);
		Taker taker = new Taker();
		for (int i = 0; i < cloudAfter; i++) {
			taker.tick(buffer, rule);
		}
		sky = false;
		int before = taker.eu;

		for (int i = 0; i < 1000; i++) {
			taker.tick(buffer, rule);
		}

		int late = taker.eu - before;
		int lookTick = 1 + SolarRule.LOOK_PERIOD;
		assertEquals(lookTick - cloudAfter, late);
		// sun seen after it was gone: the ticks before the look, at most 127
		assertTrue(late - 1 <= SolarRule.LOOK_PERIOD - 1);
	}

	@Test
	void nightProducesNothing() {
		sky = false;
		SolarRule rule = new SolarRule(37, () -> sky);
		Taker taker = new Taker();

		for (int i = 0; i < 10000; i++) {
			taker.tick(buffer, rule);
		}

		assertEquals(0, taker.eu);
		assertEquals(0, taker.producing);
	}

	@Test
	void theSunIsLookedAtOnTheFirstTickAndThenEvery128Ticks() {
		int[] looks = {0};
		SolarRule rule = new SolarRule(100, () -> {
			looks[0]++;
			return true;
		});

		for (int i = 0; i < 1 + (128 - 100) + 128; i++) {
			rule.gain();
		}

		// first tick, then ticker 128 (28 ticks later) and 256 (128 more)
		assertEquals(3, looks[0]);
	}
}
