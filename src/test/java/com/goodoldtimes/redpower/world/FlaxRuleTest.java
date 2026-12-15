package com.goodoldtimes.redpower.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The flax rule, with no game; the expected numbers were stepped in jshell from the original statements. */
class FlaxRuleTest {
	/** Gives the scripted draws in order and records the bounds asked; a draw past the script fails. */
	private static final class ScriptedDice implements FlaxRule.Dice {
		private final int[] draws;
		private final List<Integer> bounds = new ArrayList<>();

		private ScriptedDice(int... draws) {
			this.draws = draws;
		}

		@Override
		public int nextInt(int bound) {
			int draw = draws[bounds.size()];
			assertTrue(draw >= 0 && draw < bound, "draw " + draw + " outside the bound " + bound);
			bounds.add(bound);
			return draw;
		}
	}

	private static final FlaxRule.Dice LOWEST = bound -> 0;
	private static final FlaxRule.Dice HIGHEST = bound -> bound - 1;

	@Test
	void plantsOnlyOnMoistFarmlandWithTwoBlocksOfAir() {
		assertTrue(FlaxRule.canPlant(true, true, true));
		assertFalse(FlaxRule.canPlant(false, true, true), "dry or no farmland");
		assertFalse(FlaxRule.canPlant(true, false, true), "the block is taken");
		assertFalse(FlaxRule.canPlant(true, true, false), "the block above is taken");
	}

	@ParameterizedTest
	@ValueSource(ints = {0, 1, 2, 3})
	void growsOnADrawOfZeroInThirty(int stage) {
		ScriptedDice dice = new ScriptedDice(0);
		assertTrue(FlaxRule.grows(stage, 9, true, true, dice));
		assertEquals(List.of(30), dice.bounds);
		assertFalse(FlaxRule.grows(stage, 9, true, true, new ScriptedDice(1)));
		assertFalse(FlaxRule.grows(stage, 9, true, true, new ScriptedDice(29)));
	}

	/** The empty script also proves that no draw is spent when a condition fails. */
	@Test
	void eachMissingConditionStopsTheGrowthBeforeTheDraw() {
		assertFalse(FlaxRule.grows(0, 8, true, true, new ScriptedDice()), "light 8");
		assertFalse(FlaxRule.grows(0, 15, false, true, new ScriptedDice()), "no moist farmland");
		assertFalse(FlaxRule.grows(0, 15, true, false, new ScriptedDice()), "covered");
		assertFalse(FlaxRule.grows(4, 15, true, true, new ScriptedDice()), "lower half");
		assertFalse(FlaxRule.grows(5, 15, true, true, new ScriptedDice()), "upper half");
	}

	@ParameterizedTest
	@CsvSource({"1, false", "2, false", "3, false", "4, true", "5, false"})
	void onlyReachingTheLowerHalfPlacesTheUpperOne(int newStage, boolean expected) {
		assertEquals(expected, FlaxRule.placesUpperHalf(newStage));
	}

	@Test
	void boneMealNeedsTheSameConditions() {
		for (int stage = 0; stage <= 3; stage++) {
			assertTrue(FlaxRule.fertilize(stage, 9, true, true), "stage " + stage);
		}
		assertFalse(FlaxRule.fertilize(0, 8, true, true), "light 8");
		assertFalse(FlaxRule.fertilize(0, 15, false, true), "no moist farmland");
		assertFalse(FlaxRule.fertilize(0, 15, true, false), "covered");
		assertFalse(FlaxRule.fertilize(4, 15, true, true), "lower half");
		assertFalse(FlaxRule.fertilize(5, 15, true, true), "upper half");
	}

	@Test
	void growingPlantNeedsFarmlandAndAir() {
		for (int stage = 0; stage <= 3; stage++) {
			assertTrue(FlaxRule.survives(stage, true, false, true), "stage " + stage);
			assertFalse(FlaxRule.survives(stage, false, false, true), "no farmland, stage " + stage);
			assertFalse(FlaxRule.survives(stage, true, false, false), "covered, stage " + stage);
		}
	}

	@Test
	void lowerHalfNeedsOnlyFarmland() {
		assertTrue(FlaxRule.survives(4, true, false, false));
		assertTrue(FlaxRule.survives(4, true, false, true));
		assertFalse(FlaxRule.survives(4, false, false, true));
		assertFalse(FlaxRule.survives(4, false, true, true), "a lower half does not stand on another");
	}

	@Test
	void upperHalfNeedsTheLowerHalf() {
		assertTrue(FlaxRule.survives(5, false, true, false));
		assertFalse(FlaxRule.survives(5, true, false, true));
	}

	@ParameterizedTest
	@CsvSource({"0, 1, 3", "1, 1, 4", "2, 1, 5", "3, 1, 6"})
	void grownHalvesGiveString(int fortune, int least, int most) {
		for (int stage = 4; stage <= 5; stage++) {
			assertEquals(least, FlaxRule.strings(stage, fortune, LOWEST), "least, stage " + stage);
			assertEquals(most, FlaxRule.strings(stage, fortune, HIGHEST), "most, stage " + stage);
		}
	}

	@Test
	void stringDrawsThreeSidesThenFortune() {
		ScriptedDice dice = new ScriptedDice(1, 2);
		assertEquals(4, FlaxRule.strings(4, 2, dice));
		assertEquals(List.of(3, 3), dice.bounds);
		dice = new ScriptedDice(2, 0);
		assertEquals(3, FlaxRule.strings(5, 0, dice));
		assertEquals(List.of(3, 1), dice.bounds);
	}

	@Test
	void growingPlantGivesNoString() {
		for (int stage = 0; stage <= 3; stage++) {
			assertEquals(0, FlaxRule.strings(stage, 3, HIGHEST), "stage " + stage);
		}
	}

	@ParameterizedTest
	@CsvSource({"0, 3", "1, 4", "2, 5", "3, 6"})
	void seedsAreDrawnThreeTimesPlusFortune(int fortune, int draws) {
		for (int stage = 0; stage <= 5; stage++) {
			assertEquals(draws, FlaxRule.seeds(stage, fortune, LOWEST), "most, stage " + stage);
			assertEquals(0, FlaxRule.seeds(stage, fortune, HIGHEST), "least, stage " + stage);
		}
	}

	/** Out of the eight faces of one draw, how many give a seed. */
	@ParameterizedTest
	@CsvSource({"0, 1", "1, 2", "2, 3", "3, 4", "4, 5", "5, 5"})
	void seedChanceInEighths(int stage, int faces) {
		int seeds = 0;
		for (int face = 0; face < 8; face++) {
			ScriptedDice dice = new ScriptedDice(face, 7, 7);
			seeds += FlaxRule.seeds(stage, 0, dice);
			assertEquals(List.of(8, 8, 8), dice.bounds);
		}
		assertEquals(faces, seeds);
	}

	@ParameterizedTest
	@CsvSource({"0, 0.1", "1, 0.35", "2, 0.6", "3, 0.85", "4, 1.0", "5, 1.0"})
	void heightRisesAQuarterPerStageUpToOne(int stage, float expected) {
		assertEquals(expected, FlaxRule.height(stage), 1.0E-6F);
	}
}
