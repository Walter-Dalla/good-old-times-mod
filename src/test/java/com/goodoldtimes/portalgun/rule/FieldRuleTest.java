package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.FieldRule.Cell;
import com.goodoldtimes.portalgun.rule.FieldRule.Row;
import com.goodoldtimes.portalgun.rule.GunRule.Single;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

/** The dissolving field: the gap it fills, what holds it and what it closes. */
class FieldRuleTest {
	/** A facing emitter after {@code gap} empty cells, and stone behind it. */
	private static Row emitterAfter(int gap) {
		return steps -> steps <= gap ? Cell.EMPTY : steps == gap + 1 ? Cell.EMITTER_SAME_AXIS : Cell.OTHER;
	}

	@Test
	void fieldFillsTheGapBetweenTwoFacingEmitters() {
		for (int gap : new int[] {0, 1, 12, 13}) {
			assertEquals(OptionalInt.of(gap), FieldRule.span(emitterAfter(gap)));
		}
		assertEquals(OptionalInt.empty(), FieldRule.span(emitterAfter(14)));
	}

	@Test
	void aBlockOnTheWayStopsTheField() {
		Row emitter = emitterAfter(5);
		assertEquals(OptionalInt.empty(), FieldRule.span(steps -> steps == 3 ? Cell.OTHER : emitter.at(steps)));
		assertEquals(OptionalInt.empty(), FieldRule.span(steps -> Cell.EMPTY));
	}

	@Test
	void theEmitterNeedsAWallAndTheFieldBothNeighbours() {
		assertTrue(FieldRule.emitterStays(true));
		assertFalse(FieldRule.emitterStays(false));
		assertTrue(FieldRule.fieldStays(true));
		assertFalse(FieldRule.fieldStays(false));
	}

	@Test
	void emitterIsOnBesideItsFieldOrBetweenTwoSolids() {
		assertTrue(FieldRule.emitterOn(true, false));
		assertTrue(FieldRule.emitterOn(false, true));
		assertFalse(FieldRule.emitterOn(false, false));
	}

	@Test
	void aCrossingClosesThePortalsTheGunCanOpen() {
		assertTrue(FieldRule.closes(Single.NONE, PortalColour.BLUE));
		assertTrue(FieldRule.closes(Single.NONE, PortalColour.ORANGE));
		assertTrue(FieldRule.closes(Single.BLUE, PortalColour.BLUE));
		assertFalse(FieldRule.closes(Single.BLUE, PortalColour.ORANGE));
		assertFalse(FieldRule.closes(Single.ORANGE, PortalColour.BLUE));
		assertTrue(FieldRule.closes(Single.ORANGE, PortalColour.ORANGE));
	}
}
