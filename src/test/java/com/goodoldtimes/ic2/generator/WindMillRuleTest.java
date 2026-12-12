package com.goodoldtimes.ic2.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.goodoldtimes.ic2.generator.TankFakes.Taker;

/** The wind mill's rule, with a fixed site, a fixed wind and no game. */
class WindMillRuleTest {
	private static final int TICKS = 12800;

	private final GeneratorBuffer buffer = new GeneratorBuffer(GeneratorKind.WIND_MILL);
	private int breaks;
	private int obstructionCounts;

	private WindSite site(int y, boolean thunder, boolean rain) {
		return new WindSite() {
			@Override
			public int y() {
				return y;
			}

			@Override
			public int obstruction() {
				obstructionCounts++;
				return 0;
			}

			@Override
			public boolean thundering() {
				return thunder;
			}

			@Override
			public boolean raining() {
				return rain;
			}
		};
	}

	private WindMillRule mill(int strength, WindSite site, int breakRoll) {
		return new WindMillRule(0, () -> strength, site, bound -> breakRoll, () -> breaks++);
	}

	private Taker run(WindMillRule rule, int ticks) {
		Taker taker = new Taker();
		for (int i = 0; i < ticks; i++) {
			taker.tick(buffer, rule);
		}
		return taker;
	}

	/**
	 * A second, independent count of the spec rule with every packet taken and a constant value:
	 * the decision to convert comes before the gain, so a tick whose packet is 0 still burns the
	 * unit the previous tick gained, and the next positive packet is gained without burning.
	 */
	private static int specCount(double value, int ticks) {
		double store = 0;
		int fuel = 0;
		int eu = 0;
		for (int t = 0; t < ticks; t++) {
			boolean converting = fuel > 0;
			store += value;
			int packet = (int) store;
			store -= packet;
			if (packet > 0) {
				fuel++;
			}
			if (converting) {
				eu += packet;
				fuel--;
			}
		}
		return eu;
	}

	private static double value(int strength, int y) {
		return strength * (y - 64) / 750.0;
	}

	@Test
	void atHeight64ItGivesNothing() {
		Taker taker = run(mill(20, site(64, false, false), 4999), TICKS);

		assertEquals(0, taker.eu);
		assertEquals(0, taker.producing);
	}

	@ParameterizedTest
	@ValueSource(ints = {100, 160, 250})
	void atStrength20TheEuIsWhatTheSpecRuleCounts(int y) {
		Taker taker = run(mill(20, site(y, false, false), 4999), TICKS);

		int expected = specCount(value(20, y), TICKS);
		assertEquals(expected, taker.eu);
		assertTrue(taker.eu <= value(20, y) * TICKS, "not above the plain formula: " + taker.eu);
		assertEquals(0, breaks);
	}

	@ParameterizedTest
	@CsvSource({"false, true, 1.2", "true, false, 1.5", "true, true, 1.5"})
	void rainAndThunderMultiplyTheValue(boolean thunder, boolean rain, double factor) {
		WindMillRule rule = mill(20, site(160, thunder, rain), 4999);

		Taker taker = run(rule, TICKS);

		assertEquals(value(20, 160) * factor, rule.value());
		assertEquals(specCount(value(20, 160) * factor, TICKS), taker.eu);
	}

	/** Strength 25 at Y 244: value 6, so a roll at or below 1 breaks it. */
	@ParameterizedTest
	@CsvSource({"0, 1", "1, 1", "2, 0"})
	void theBreakRollAtItsBoundary(int roll, int expectedBreaks) {
		assertEquals(1.0, value(25, 244) - 5.0);
		WindMillRule rule = mill(25, site(244, false, false), roll);

		Taker taker = run(rule, 1);

		assertEquals(expectedBreaks, breaks);
		if (expectedBreaks == 1) {
			assertEquals(0.0, rule.value());
			assertEquals(0, taker.producing);
			assertEquals(0, rule.fuel());
		}
	}

	@Test
	void aValueOfExactlyFiveNeverBreaks() {
		assertEquals(5.0, value(25, 214));
		run(mill(25, site(214, false, false), 0), TICKS);

		assertEquals(0, breaks);
	}

	@Test
	void theObstructionIsRecountedOnTheFirstTickAndThenEvery1024() {
		run(mill(20, site(160, false, false), 4999), 2 * WindMillRule.OBSTRUCTION_PERIOD);

		// ticker 1 (first tick), 1024 and 2048
		assertEquals(3, obstructionCounts);
	}

	@Test
	void obstructingBlocksLowerTheHeight() {
		WindMillRule rule = new WindMillRule(0, () -> 20, new WindSite() {
			@Override
			public int y() {
				return 160;
			}

			@Override
			public int obstruction() {
				return 30;
			}

			@Override
			public boolean thundering() {
				return false;
			}

			@Override
			public boolean raining() {
				return false;
			}
		}, bound -> 4999, () -> breaks++);

		run(rule, 1);

		assertEquals(value(20, 160 - 30), rule.value());
	}
}
