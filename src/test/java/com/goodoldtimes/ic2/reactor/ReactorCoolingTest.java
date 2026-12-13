package com.goodoldtimes.ic2.reactor;

import static com.goodoldtimes.ic2.reactor.ReactorFakes.damage;
import static com.goodoldtimes.ic2.reactor.ReactorFakes.reactor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Cooling parts, buckets, ice and isotopes; expected numbers stepped in jshell from the spec. */
class ReactorCoolingTest {
	/** Seeds spread apart: the first roll of nearby small seeds is nearly the same. */
	private static final long SPREAD = 1_000_003L;
	private static final int SEEDS = 4000;

	private static ReactorRule tick(ReactorRule rule) {
		rule.setOutput(0);
		rule.processChambers(true);
		return rule;
	}

	private static ReactorRule withDamage(ReactorRule rule, int x, int y, int damage) {
		rule.grid().get(x, y).setDamage(damage);
		return rule;
	}

	private static ReactorRule withHeat(ReactorRule rule, int heat) {
		rule.setHeat(heat);
		return rule;
	}

	@Test
	void damagedCoolantCoolsByOne() {
		ReactorRule rule = tick(withDamage(reactor(1, "C"), 0, 0, 50));
		assertEquals(49, damage(rule, 0, 0));
		assertEquals(0, rule.heat());
	}

	@Test
	void damagedPlatingCoolsOneTimeInTen() {
		assertEquals(49, damage(tick(withDamage(reactor(0, "P"), 0, 0, 50)), 0, 0));
		assertEquals(50, damage(tick(withDamage(reactor(1, "P"), 0, 0, 50)), 0, 0));
		int cooled = 0;
		for (long s = 0; s < SEEDS; s++) {
			if (damage(tick(withDamage(reactor(s * SPREAD, "P"), 0, 0, 50)), 0, 0) == 49) {
				cooled++;
			}
		}
		assertEquals(381, cooled);
	}

	@Test
	void spentCellsHeatTheHullByOneEach() {
		ReactorRule rule = tick(reactor(1, "NIR"));
		assertEquals(3, rule.heat());
	}

	@Test
	void waterBucketCoolsAboveFourThousand() {
		ReactorRule hot = tick(withHeat(reactor(1, "W"), 4001));
		assertEquals(3751, hot.heat());
		assertTrue(hot.grid().is(0, 0, ReactorPart.EMPTY_BUCKET));

		ReactorRule warm = tick(withHeat(reactor(1, "W"), 4000));
		assertEquals(4000, warm.heat());
		assertTrue(warm.grid().is(0, 0, ReactorPart.WATER_BUCKET));
	}

	@Test
	void lavaBucketHeatsAndEmpties() {
		ReactorRule rule = tick(reactor(1, "L"));
		assertEquals(2000, rule.heat());
		assertTrue(rule.grid().is(0, 0, ReactorPart.EMPTY_BUCKET));
	}

	@Test
	void iceCoolsAboveThreeHundredOneAtATime() {
		ReactorRule two = withHeat(reactor(1, "i"), 301);
		two.grid().get(0, 0).setCount(2);
		tick(two);
		assertEquals(1, two.heat());
		assertEquals(1, two.grid().get(0, 0).count());

		ReactorRule cold = tick(withHeat(reactor(1, "i"), 300));
		assertEquals(300, cold.heat());
		assertEquals(1, cold.grid().get(0, 0).count());

		ReactorRule last = tick(withHeat(reactor(1, "i"), 1000));
		assertEquals(700, last.heat());
		assertNull(last.grid().get(0, 0));
	}

	@Test
	void disperserGivesToCoolantThenToTheHull() {
		ReactorRule rule = tick(withDamage(reactor(1, "CD"), 1, 0, 100));
		assertEquals(6, damage(rule, 0, 0));
		assertEquals(69, damage(rule, 1, 0));
		assertEquals(25, rule.heat());
	}

	@Test
	void disperserTakesFromCoolant() {
		ReactorRule rule = tick(withDamage(reactor(1, "CD"), 0, 0, 100));
		assertEquals(93, damage(rule, 0, 0));
		assertEquals(3, damage(rule, 1, 0));
		assertEquals(3, rule.heat());
	}

	@Test
	void disperserPassesHeatThroughAPlating() {
		ReactorRule rule = tick(withDamage(reactor(1, "DPC"), 0, 0, 100));
		assertEquals(69, damage(rule, 0, 0));
		assertEquals(0, damage(rule, 1, 0));
		assertEquals(5, damage(rule, 2, 0));
		assertEquals(25, rule.heat());
	}

	@ParameterizedTest
	@CsvSource({ "100, 0, 75, 25", "10, 3, 7, 6" })
	void disperserTakesFromTheHull(int heat, int damage, int heatAfter, int damageAfter) {
		ReactorRule rule = tick(withDamage(withHeat(reactor(1, "D"), heat), 0, 0, damage));
		assertEquals(heatAfter, rule.heat());
		assertEquals(damageAfter, damage(rule, 0, 0));
	}

	@Test
	void depletedNeighbourAddsAHeatRoundWhenTheChanceFails() {
		ReactorRule rule = tick(withDamage(reactor(1, "UI"), 1, 0, 10));
		assertEquals(10, damage(rule, 1, 0));
		assertEquals(21, rule.heat());
	}

	@ParameterizedTest
	@CsvSource({ "15000045, 0", "5000015, 3000", "1000003, 6000", "1, 9000" })
	void depletedNeighbourStepsOnALuckyRoll(long seed, int heat) {
		ReactorRule rule = tick(withDamage(withHeat(reactor(seed, "UI"), heat), 1, 0, 10));
		assertEquals(8, damage(rule, 1, 0));
		assertEquals(heat + 21, rule.heat());
	}

	@ParameterizedTest
	@CsvSource({ "5000015, 2999", "1000003, 3000" })
	void theSameSeedFailsBelowTheThreshold(long seed, int heat) {
		ReactorRule rule = tick(withDamage(withHeat(reactor(seed, "UI"), heat), 1, 0, 10));
		assertEquals(10, damage(rule, 1, 0));
	}

	@ParameterizedTest
	@CsvSource({ "0, 487", "2999, 487", "3000, 1006", "6000, 1975", "9000, 4000" })
	void chanceGrowsWithHullHeat(int heat, int expected) {
		int steps = 0;
		for (long s = 0; s < SEEDS; s++) {
			ReactorRule rule = tick(withDamage(withHeat(reactor(s * SPREAD, "UI"), heat), 1, 0, 10));
			if (damage(rule, 1, 0) == 8) {
				steps++;
			}
		}
		assertEquals(expected, steps);
	}

	@Test
	void stepWithNoDamageLeftReEnriches() {
		ReactorRule rule = tick(withHeat(reactor(1, "UI"), 9000));
		assertTrue(rule.grid().is(1, 0, ReactorPart.RE_ENRICHED_URANIUM_CELL));
		assertEquals(0, damage(rule, 1, 0));
		assertEquals(9021, rule.heat());
	}

	@Test
	void platingsAndCoolantsOverThreeTicks() {
		ReactorRule rule = reactor(1, "CPC", "PUP", "CPC");
		tick(rule);
		tick(rule);
		assertEquals(2, damage(rule, 0, 0));
		assertEquals(0, damage(rule, 1, 0));
		assertEquals(1, damage(rule, 0, 2));
		assertEquals(2, damage(rule, 1, 1));
		tick(rule);
		int[][] expected = { { 1, 1, 1 }, { 1, 3, 1 }, { 0, 1, 0 } };
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				assertEquals(expected[y][x], damage(rule, x, y), "(" + x + "," + y + ")");
			}
		}
		assertEquals(0, rule.heat());
	}

	@Test
	void mixedLayoutOverThirtyTicks() {
		ReactorRule rule = withHeat(reactor(42, "UCUC", "PDPU", "IiWU"), 5000);
		for (int i = 0; i < 30; i++) {
			tick(rule);
		}
		assertEquals(60, rule.output());
		assertEquals(4330, rule.heat());
		int[][] expected = { { 30, 320, 30, 270 }, { 286, 358, 346, 30 } };
		for (int y = 0; y < 2; y++) {
			for (int x = 0; x < 4; x++) {
				assertEquals(expected[y][x], damage(rule, x, y), "(" + x + "," + y + ")");
			}
		}
		assertTrue(rule.grid().is(0, 2, ReactorPart.DEPLETED_ISOTOPE_CELL));
		assertEquals(0, damage(rule, 0, 2));
		assertNull(rule.grid().get(1, 2));
		assertTrue(rule.grid().is(2, 2, ReactorPart.EMPTY_BUCKET));
		assertEquals(30, damage(rule, 3, 2));
	}
}
