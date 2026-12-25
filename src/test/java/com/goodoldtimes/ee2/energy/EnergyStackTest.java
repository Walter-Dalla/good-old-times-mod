package com.goodoldtimes.ee2.energy;

import static com.goodoldtimes.ee2.energy.MachineBench.ein;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.ee2.KleinStarRule;

import org.junit.jupiter.api.Test;

/** What makes two stacks equal, and what they take from the rule of the Klein stars. */
class EnergyStackTest {
	@Test
	void theLevelOfAStarComesFromItsId() {
		assertEquals(1, ein(0).starLevel());
		assertEquals(6, KleinStarRule.levelOf("good-old-times:klein_star_omega"));
		assertFalse(EnergyStack.of("minecraft:coal", 1).isStar());
	}

	@Test
	void theWearTellsAnEmptyStarFromAFullOne() {
		assertEquals(0, KleinStarRule.wear(0, 50_000));
		assertEquals(1001, KleinStarRule.wear(49, 50_000));
		assertEquals(1000, KleinStarRule.wear(50, 50_000));
		assertEquals(1, KleinStarRule.wear(50_000, 50_000));
	}

	@Test
	void starsMatchWhenTheyShowTheSameCharge() {
		assertTrue(ein(50).matches(ein(99)));
		assertFalse(ein(49).matches(ein(50)));
		assertFalse(ein(0).matches(ein(1)));
	}
}
