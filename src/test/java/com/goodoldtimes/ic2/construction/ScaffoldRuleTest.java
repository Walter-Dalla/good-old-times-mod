package com.goodoldtimes.ic2.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.construction.ScaffoldRule.Kind;
import com.goodoldtimes.ic2.construction.ScaffoldRule.Update;

/**
 * The scaffold support rule, worked as in the spec: a tower on the ground and an overhang from
 * its top. Expected numbers stepped in jshell with the 1.2.5 statements.
 */
class ScaffoldRuleTest {
	/** Strengths of a tower of {@code height} scaffolds on the ground, bottom first. */
	private static List<Integer> tower(Kind kind, int height) {
		List<Integer> strengths = new ArrayList<>();
		int below = 0;
		for (int i = 0; i < height; i++) {
			below = i == 0 ? ScaffoldRule.strengthFrom(kind, true) : ScaffoldRule.strengthFrom(kind, true, below);
			strengths.add(below);
		}
		return strengths;
	}

	/** Strengths of an overhang going sideways from a scaffold of strength {@code start}, until one would fall. */
	private static List<Integer> overhang(Kind kind, int start) {
		List<Integer> strengths = new ArrayList<>();
		int previous = start;
		while (true) {
			previous = ScaffoldRule.strengthFrom(kind, false, previous);
			strengths.add(previous);
			if (previous <= ScaffoldRule.FALLS) {
				return strengths;
			}
		}
	}

	@Test
	void aWoodenTowerHasTheStandardStrengthAtAnyHeight() {
		assertEquals(List.of(2, 2, 2, 2), tower(Kind.WOOD, 4));
	}

	@Test
	void aWoodenOverhangReachesTwoBlocks() {
		assertEquals(List.of(1, 0, -1), overhang(Kind.WOOD, 2));
	}

	@Test
	void anIronOverhangReachesFiveBlocks() {
		assertEquals(List.of(5), tower(Kind.IRON, 1));
		assertEquals(List.of(4, 3, 2, 1, 0, -1), overhang(Kind.IRON, 5));
	}

	@Test
	void aReinforcedWoodenScaffoldCarriesFiveBlocks() {
		assertEquals(List.of(4, 3, 2, 1, 0, -1), overhang(Kind.WOOD, Kind.WOOD.reinforced()));
	}

	@Test
	void aScaffoldOnAReinforcedOneTakesOneLess() {
		assertEquals(4, ScaffoldRule.strengthFrom(Kind.WOOD, true, 5));
	}

	@Test
	void aNeighbourCountsAtMostAtTheReinforcedStrength() {
		assertEquals(11, ScaffoldRule.strengthFrom(Kind.IRON, false, 12));
		assertEquals(11, ScaffoldRule.strengthFrom(Kind.IRON, false, 20));
	}

	@Test
	void withNothingAroundAScaffoldFalls() {
		assertEquals(ScaffoldRule.FALLS, ScaffoldRule.strengthFrom(Kind.WOOD, false, 0, 0, 0, 0, 0));
		assertTrue(new Update(ScaffoldRule.FALLS, false).falls());
		assertFalse(new Update(0, false).falls());
	}

	@Test
	void aReinforcedScaffoldKeepsItsStrengthWhileItIsAPillar() {
		assertEquals(new Update(5, false), ScaffoldRule.check(Kind.WOOD, 5, true, 1));
		assertEquals(new Update(12, false), ScaffoldRule.check(Kind.IRON, 12, true, 4));
	}

	@Test
	void aReinforcedScaffoldOffItsPillarLosesTheReinforcement() {
		assertEquals(new Update(1, true), ScaffoldRule.check(Kind.WOOD, 5, false, 1));
		assertEquals(new Update(-1, true), ScaffoldRule.check(Kind.IRON, 12, false, -1));
	}

	@Test
	void aPlainScaffoldTakesWhatItsNeighboursGive() {
		assertEquals(new Update(0, false), ScaffoldRule.check(Kind.WOOD, 2, true, 0));
		assertEquals(new Update(-1, false), ScaffoldRule.check(Kind.WOOD, 1, false, -1));
	}

	@Test
	void onlyAPillarNotYetReinforcedCanBeReinforced() {
		assertTrue(ScaffoldRule.canReinforce(Kind.WOOD, 2, true));
		assertFalse(ScaffoldRule.canReinforce(Kind.WOOD, 2, false));
		assertFalse(ScaffoldRule.canReinforce(Kind.WOOD, 5, true));
		assertTrue(ScaffoldRule.canReinforce(Kind.IRON, 5, true));
		assertFalse(ScaffoldRule.canReinforce(Kind.IRON, 12, true));
	}

	@Test
	void reinforcingCostsTwoSticksOrOneFence() {
		assertEquals(2, Kind.WOOD.reinforcingCost());
		assertEquals(1, Kind.IRON.reinforcingCost());
		assertEquals(2, Kind.WOOD.standard());
		assertEquals(5, Kind.IRON.standard());
	}
}
