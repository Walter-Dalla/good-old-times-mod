package com.goodoldtimes.ee2.armor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.armor.MatterArmorRule.Cause;
import com.goodoldtimes.ee2.armor.MatterArmorRule.Matter;
import com.goodoldtimes.ic2.item.ArmorRule;
import com.goodoldtimes.ic2.item.ArmorRule.Slot;

/** What the full sets hold, from the spec doc; every other suit is compared with the original by the oracle case ee2-armor. */
class MatterArmorRuleTest {
	private static final double EPS = 1e-9;

	private static double left(double hit, Matter matter, Cause cause, Slot... slots) {
		return ArmorRule.apply(hit, Arrays.stream(slots).map(slot -> MatterArmorRule.piece(matter, slot, cause)).toList()).left();
	}

	private static double leftBySet(double hit, Matter matter, Cause cause) {
		return left(hit, matter, cause, Slot.BOOTS, Slot.LEGGINGS, Slot.CHESTPLATE, Slot.HELMET);
	}

	@Test
	void aFullSetHoldsEveryHitUpToItsLimit() {
		for (Cause cause : new Cause[] { Cause.PAST_ARMOR, Cause.OTHER }) {
			assertEquals(0, leftBySet(20, Matter.DARK, cause), EPS);
			assertEquals(1, leftBySet(21, Matter.DARK, cause), EPS);
			assertEquals(0, leftBySet(30, Matter.RED, cause), EPS);
			assertEquals(1, leftBySet(31, Matter.RED, cause), EPS);
			assertEquals(0, leftBySet(50, Matter.RED_PLUS, cause), EPS);
			assertEquals(1, leftBySet(51, Matter.RED_PLUS, cause), EPS);
		}
	}

	@Test
	void theBootsAloneHoldAFractionOfAPointOfAFall() {
		assertEquals(9.8, left(10, Matter.DARK, Cause.FALL, Slot.BOOTS), EPS);
		assertEquals(9.6, left(10, Matter.RED, Cause.FALL, Slot.BOOTS), EPS);
		assertEquals(9.4, left(10, Matter.RED_PLUS, Cause.FALL, Slot.BOOTS), EPS);
		assertEquals(8, left(10, Matter.DARK, Cause.OTHER, Slot.BOOTS), EPS);
	}

	@Test
	void onAFallTheOtherPiecesHoldFourFifthsOfTheRest() {
		assertEquals(9.8 * 0.2, leftBySet(10, Matter.DARK, Cause.FALL), EPS);
	}
}
