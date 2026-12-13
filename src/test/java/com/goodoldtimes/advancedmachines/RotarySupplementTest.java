package com.goodoldtimes.advancedmachines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.advancedmachines.RotarySupplement.Normal;
import com.goodoldtimes.advancedmachines.RotarySupplement.Result;
import com.goodoldtimes.advancedmachines.RotarySupplement.Supplement;
import org.junit.jupiter.api.Test;

/** The supplement rule of TileEntityRotaryMacerator and ContainerRotaryMacerator. */
class RotarySupplementTest {
	private final RotarySupplement rule = new RotarySupplement();

	@Test
	void theThreePairsAndTheirBatches() {
		assertEquals(Result.REFINED_IRON_DUST, rule.result(Normal.IRON_DUST, Supplement.COAL));
		assertEquals(128, rule.left());
		assertEquals(2, Result.REFINED_IRON_DUST.count(2));

		RotarySupplement bronze = new RotarySupplement();
		assertEquals(Result.BRONZE_DUST, bronze.result(Normal.COPPER_DUST, Supplement.TIN_DUST_SOURCE));
		assertEquals(4, bronze.left());
		assertEquals(2, Result.BRONZE_DUST.count(2));

		RotarySupplement hydrated = new RotarySupplement();
		assertEquals(Result.HYDRATED_COAL_DUST, hydrated.result(Normal.COAL_DUST, Supplement.WATER_CELL));
		assertEquals(8, hydrated.left());
		assertEquals(1, Result.HYDRATED_COAL_DUST.count(1));
	}

	@Test
	void noPairOrNoSupplementGivesTheNormalResult() {
		assertEquals(Result.NORMAL, rule.result(Normal.IRON_DUST, null));
		assertEquals(Result.NORMAL, rule.result(Normal.IRON_DUST, Supplement.WATER_CELL));
		assertEquals(Result.NORMAL, rule.result(Normal.OTHER, Supplement.COAL));
		assertEquals(0, rule.left());
		assertEquals(Result.NONE, rule.result(null, Supplement.COAL));
		assertNull(RotarySupplement.special(Normal.COPPER_DUST, Supplement.COAL));
	}

	@Test
	void oneCoalServesExactly128Placements() {
		assertEquals(Result.REFINED_IRON_DUST, rule.result(Normal.IRON_DUST, Supplement.COAL));
		for (int i = 1; i < 128; i++) {
			assertEquals(Result.REFINED_IRON_DUST, rule.result(Normal.IRON_DUST, Supplement.COAL));
			assertFalse(rule.placed(true));
		}
		assertEquals(1, rule.left());
		assertTrue(rule.placed(true));
		assertEquals(0, rule.left());

		assertEquals(Result.REFINED_IRON_DUST, rule.result(Normal.IRON_DUST, Supplement.COAL));
		assertEquals(128, rule.left());
	}

	@Test
	void aResultSplitOverTwoSlotsCountsTwice() {
		rule.result(Normal.COPPER_DUST, Supplement.TIN_DUST_SOURCE);
		assertFalse(rule.placed(true));
		assertFalse(rule.placed(true));
		assertEquals(2, rule.left());
		assertFalse(rule.placed(true));
		assertTrue(rule.placed(true));
		assertEquals(0, rule.left());
	}

	@Test
	void aWrongSupplementMidBatchStallsTheMachine() {
		rule.result(Normal.IRON_DUST, Supplement.COAL);
		rule.placed(true);
		assertEquals(Result.NONE, rule.result(Normal.IRON_DUST, Supplement.WATER_CELL));
		assertEquals(Result.NONE, rule.result(Normal.OTHER, Supplement.COAL));
		assertEquals(127, rule.left());
		// The pair back, or the supplement out, frees it.
		assertEquals(Result.REFINED_IRON_DUST, rule.result(Normal.IRON_DUST, Supplement.COAL));
		assertEquals(Result.NORMAL, rule.result(Normal.IRON_DUST, null));
	}

	@Test
	void anotherValidPairMidBatchKeepsTheCount() {
		rule.result(Normal.IRON_DUST, Supplement.COAL);
		rule.placed(true);
		assertEquals(Result.HYDRATED_COAL_DUST, rule.result(Normal.COAL_DUST, Supplement.WATER_CELL));
		assertEquals(127, rule.left());
	}

	@Test
	void clickingTheSupplementMidBatchCostsOneAndEndsIt() {
		assertFalse(rule.slotClicked(true));
		rule.result(Normal.COAL_DUST, Supplement.WATER_CELL);
		rule.placed(true);
		assertFalse(rule.slotClicked(false));
		assertEquals(7, rule.left());
		assertTrue(rule.slotClicked(true));
		assertEquals(0, rule.left());
		assertFalse(rule.slotClicked(true));
	}

	@Test
	void anEmptySupplementSlotJustEndsTheBatch() {
		rule.result(Normal.IRON_DUST, Supplement.COAL);
		rule.placed(true);
		assertFalse(rule.placed(false));
		assertEquals(0, rule.left());

		RotarySupplement last = new RotarySupplement();
		last.result(Normal.COPPER_DUST, Supplement.TIN_DUST_SOURCE);
		last.placed(true);
		last.placed(true);
		last.placed(true);
		assertEquals(1, last.left());
		assertFalse(last.placed(false));
		assertEquals(0, last.left());
	}

	@Test
	void withNoBatchAPlacementDoesNothing() {
		assertFalse(rule.placed(true));
		assertFalse(rule.placed(false));
		assertEquals(0, rule.left());
	}
}
