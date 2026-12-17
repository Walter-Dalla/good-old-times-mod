package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.goodoldtimes.forestry.cultivation.GermlingRule.Kind;
import com.goodoldtimes.forestry.cultivation.GermlingRule.Mushroom;
import com.goodoldtimes.forestry.cultivation.GermlingRule.Step;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The farm germlings, with no game: light, draws, the two successes, ground, survival and drops. */
class GermlingRuleTest {
	private static final IntUnaryOperator ZERO = bound -> 0;

	/** A light in which this kind grows. */
	private static int goodLight(Kind kind) {
		return kind == Kind.MUSHROOM ? 0 : 15;
	}

	@ParameterizedTest
	@EnumSource
	void failedGrowthMakesTheGermlingImmature(Kind kind) {
		boolean mature = GermlingRule.afterFailedGrowth();
		assertFalse(mature);
		assertEquals(Step.MATURE, GermlingRule.tick(kind, mature, goodLight(kind), ZERO), "it needs two successes again");
	}

	@ParameterizedTest
	@EnumSource
	void secondSuccessGrows(Kind kind) {
		assertEquals(Step.MATURE, GermlingRule.tick(kind, false, goodLight(kind), ZERO));
		assertEquals(Step.GROW, GermlingRule.tick(kind, true, goodLight(kind), ZERO));
	}

	@Test
	void rubberIsOneInEight() {
		assertOneIn(8, Kind.RUBBER);
	}

	@Test
	void saplingIsOneInFifteenAndMushroomOneInTen() {
		assertOneIn(15, Kind.SAPLING);
		assertOneIn(10, Kind.MUSHROOM);
	}

	private static void assertOneIn(int expected, Kind kind) {
		int successes = 0;
		for (int roll = 0; roll < expected; roll++) {
			int drawn = roll;
			Step step = GermlingRule.tick(kind, false, goodLight(kind), bound -> {
				assertEquals(expected, bound);
				return drawn;
			});
			successes += step == Step.MATURE ? 1 : 0;
		}
		assertEquals(1, successes);
	}

	@Test
	void treesNeedLightNineAbove() {
		for (Kind kind : new Kind[] {Kind.SAPLING, Kind.RUBBER}) {
			assertEquals(Step.NOTHING, GermlingRule.tick(kind, true, 8, bound -> fail("no draw in the dark")));
			assertEquals(Step.GROW, GermlingRule.tick(kind, true, 9, ZERO));
		}
	}

	@Test
	void mushroomGrowsOnlyInTheDark() {
		assertEquals(Step.GROW, GermlingRule.tick(Kind.MUSHROOM, true, 7, ZERO));
		assertEquals(Step.NOTHING, GermlingRule.tick(Kind.MUSHROOM, true, 8, bound -> fail("no draw in the light")));
	}

	@Test
	void mushroomFallsInTheDarkWhenANeighbourChanges() {
		assertEquals(Step.GROW, GermlingRule.tick(Kind.MUSHROOM, true, 0, ZERO), "a tick in the dark grows it");
		assertFalse(GermlingRule.survives(0, false), "a change beside it in the same dark breaks it");
		assertFalse(GermlingRule.survives(7, false));
		assertTrue(GermlingRule.survives(8, false));
		assertTrue(GermlingRule.survives(0, true), "the open sky is enough, at night too");
	}

	@Test
	void everyKindStandsOnHumusBogEarthOrMycelium() {
		assertTrue(GermlingRule.standsOn("good-old-times:humus"));
		assertTrue(GermlingRule.standsOn("good-old-times:bog_earth"));
		assertTrue(GermlingRule.standsOn("minecraft:mycelium"));
		assertFalse(GermlingRule.standsOn("minecraft:dirt"));
		assertFalse(GermlingRule.standsOn("minecraft:grass_block"));
		assertFalse(GermlingRule.standsOn("minecraft:sand"));
	}

	@Test
	void tickGrownMushroomIsBrown() {
		assertEquals(Mushroom.BROWN, GermlingRule.grownByTick());
		assertEquals(Mushroom.BROWN, GermlingRule.grownByBoneMeal(ZERO));
		assertEquals(Mushroom.RED, GermlingRule.grownByBoneMeal(bound -> bound - 1));
	}

	@Test
	void dropsWhatWasPlanted() {
		assertEquals("minecraft:oak_sapling", GermlingRule.drop(Kind.SAPLING, ZERO));
		assertEquals("good-old-times:rubber_sapling", GermlingRule.drop(Kind.RUBBER, ZERO));
		assertEquals("minecraft:brown_mushroom", GermlingRule.drop(Kind.MUSHROOM, ZERO));
		assertEquals("minecraft:red_mushroom", GermlingRule.drop(Kind.MUSHROOM, bound -> {
			assertEquals(2, bound);
			return 1;
		}));
	}
}
