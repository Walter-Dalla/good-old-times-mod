package com.goodoldtimes.ee2.element;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.FuelPayer.Slot;

/** Which coal pays for the lava of a shot at each x. */
class LavaPriceRuleTest {
	private static final Slot COAL = new Slot("minecraft:coal", 3, 0);
	private static final Slot CHARCOAL = new Slot("minecraft:charcoal", 2, 0);
	private static final Slot STICK = new Slot("minecraft:stick", 5, 0);

	@Test
	void atZeroTwoCoalPay() {
		assertEquals(Optional.of(List.of(CHARCOAL, new Slot("minecraft:coal", 1, 0))), LavaPriceRule.payCoal(List.of(CHARCOAL, COAL), 0));
		assertEquals(Optional.empty(), LavaPriceRule.payCoal(List.of(CHARCOAL), 0));
	}

	@Test
	void atOneTwoCharcoalPay() {
		assertEquals(Optional.of(List.of(COAL, Slot.EMPTY)), LavaPriceRule.payCoal(List.of(COAL, CHARCOAL), 1));
		assertEquals(Optional.empty(), LavaPriceRule.payCoal(List.of(COAL), 1));
	}

	@Test
	void atMinusOneTheTwoKindsPayTogether() {
		Slot oneCoal = new Slot("minecraft:coal", 1, 0);
		assertEquals(Optional.of(List.of(Slot.EMPTY, STICK, new Slot("minecraft:charcoal", 1, 0))),
				LavaPriceRule.payCoal(List.of(oneCoal, STICK, CHARCOAL), -1));
		assertEquals(Optional.empty(), LavaPriceRule.payCoal(List.of(oneCoal, STICK), -1));
	}

	@Test
	void anywhereElseNothingPays() {
		for (int x : new int[] {-1000, -2, 2, 64}) {
			assertEquals(Optional.empty(), LavaPriceRule.payCoal(List.of(COAL, CHARCOAL), x), "x " + x);
		}
	}
}
