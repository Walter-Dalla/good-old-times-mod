package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.forestry.apiculture.BeeTables.HiveDrop;
import com.goodoldtimes.forestry.apiculture.HiveDropRule.Drop;

/**
 * The bees of a hive with scripted draws. In a script, the first draws are the shuffle: one less than the rows
 * of the hive, each the last index, which leaves the order of the table.
 */
class HiveDropRuleTest {
	private static final int PASS = 0;
	private static final int FAIL = 99;

	@Test
	void oneRowPerRoundGivesAPrincessAndADroneOfTheSameGenes() {
		List<Drop> drops = HiveDropRule.roll("forest", script(2, 1, PASS, FAIL, FAIL, FAIL, FAIL, PASS));
		assertEquals(List.of("princess", "drone"), kinds(drops));
		assertEquals(Genome.template("valiant"), drops.get(0).genome());
		assertEquals(drops.get(0).genome(), drops.get(1).genome());
	}

	@Test
	void twoRowsInTheFirstRoundGiveTwoPrincessesAndNoDrone() {
		List<Drop> drops = HiveDropRule.roll("forest", script(2, 1, PASS, FAIL, PASS));
		assertEquals(List.of("princess", "princess"), kinds(drops));
		assertEquals(Genome.template("valiant"), drops.get(0).genome());
		assertEquals(drops.get(0).genome(), drops.get(1).genome());
	}

	@Test
	void aRoundWhereNothingPassesIsRepeated() {
		List<Drop> drops = HiveDropRule.roll("snow", script(1, FAIL, FAIL, FAIL, FAIL, PASS, FAIL, PASS));
		assertEquals(List.of("princess", "drone"), kinds(drops));
		assertEquals(Genome.template("wintry"), drops.get(0).genome());
	}

	@Test
	void theThirdRowOfTheForestFliesInTheRain() {
		Genome genome = HiveDropRule.roll("forest", script(2, 1, PASS, FAIL, FAIL, FAIL, PASS)).get(1).genome();
		assertTrue(genome.tolerantFlyer());
		assertEquals(new Genome.Pair("bool_true", "bool_true"), genome.pair(Genome.Gene.TOLERANT_FLYER));
		assertEquals("forest", genome.species());
		assertFalse(Genome.template("forest").tolerantFlyer());
	}

	@Test
	void aChanceOfEightyPassesBelowEighty() {
		assertEquals(Genome.template("modest"), HiveDropRule.roll("desert", script(1, 79, FAIL, 79)).get(1).genome());
		assertEquals(Genome.template("valiant"), HiveDropRule.roll("desert", script(1, 80, 3, 80, 4, 80, 3)).get(1).genome());
	}

	@Test
	void theShuffleChangesWhichRowIsAskedFirst() {
		assertEquals(Genome.template("valiant"), HiveDropRule.roll("desert", script(0, PASS, FAIL, PASS)).get(1).genome());
	}

	/** Exact: every order of the rows, and every row passing or not, by the chances of the table. In 100 000. */
	@ParameterizedTest
	@CsvSource({"forest, 11426", "meadows, 3960", "desert, 3960", "jungle, 3960", "snow, 3960", "end, 0"})
	void chanceOfTwoPrincesses(String hive, int expected) {
		Odds odds = new Odds();
		explore(hive, new int[0], 1.0, odds);
		assertEquals(1.0, odds.twoPrincesses + odds.pair + odds.repeated, 1e-9);
		// a first round where nothing passed starts over with the same chances
		assertEquals(expected, Math.round(100_000 * odds.twoPrincesses / (1 - odds.repeated)));
	}

	private static final class Odds {
		private double twoPrincesses;
		private double pair;
		private double repeated;
	}

	/** Says which draw the rule asked for when the script had no answer left. */
	private static final class Asked extends RuntimeException {
		private final int bound;

		private Asked(int bound) {
			this.bound = bound;
		}
	}

	/** Runs the rule with the draws so far and, each time it asks for one more, once for each answer that may matter. */
	private static void explore(String hive, int[] draws, double chance, Odds odds) {
		List<HiveDrop> rows = BeeTables.HIVES.get(hive);
		int bound;
		try {
			assertEquals(List.of("princess", "princess"), kinds(HiveDropRule.roll(hive, scripted(draws))));
			odds.twoPrincesses += chance;
			return;
		} catch (Asked asked) {
			bound = asked.bound;
		}
		int shuffleAndFirstRound = 2 * rows.size() - 1;
		if (draws.length == shuffleAndFirstRound) {
			if (firstRoundGaveOne(hive, draws)) {
				odds.pair += chance;
			} else {
				odds.repeated += chance;
			}
			return;
		}
		// draws between two chances of the table are all alike, so the lowest stands for them
		TreeSet<Integer> starts = new TreeSet<>(Set.of(0));
		if (bound == 100) {
			rows.forEach(row -> starts.add(row.chance()));
		} else {
			IntStream.range(0, bound).forEach(starts::add);
		}
		for (int start : starts) {
			Integer end = starts.higher(start);
			explore(hive, with(draws, start), chance * ((end == null ? bound : end) - start) / bound, odds);
		}
	}

	/** Whether one bee is already out: with draws that pass from here on, only one more is asked for. */
	private static boolean firstRoundGaveOne(String hive, int[] draws) {
		int[] asked = {0};
		HiveDropRule.roll(hive, bound -> asked[0] < draws.length ? draws[asked[0]++] : pass(asked));
		return asked[0] == draws.length + 1;
	}

	private static int pass(int[] asked) {
		asked[0]++;
		return PASS;
	}

	private static int[] with(int[] draws, int answer) {
		int[] more = Arrays.copyOf(draws, draws.length + 1);
		more[draws.length] = answer;
		return more;
	}

	private static IntUnaryOperator scripted(int[] draws) {
		int[] next = {0};
		return bound -> {
			if (next[0] == draws.length) {
				throw new Asked(bound);
			}
			return draws[next[0]++];
		};
	}

	private static IntUnaryOperator script(int... draws) {
		return scripted(draws);
	}

	private static List<String> kinds(List<Drop> drops) {
		return drops.stream().map(Drop::kind).toList();
	}
}
