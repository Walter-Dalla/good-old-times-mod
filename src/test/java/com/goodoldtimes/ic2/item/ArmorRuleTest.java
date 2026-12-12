package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.item.ArmorRule.Slot;

/** The electric armour's numbers and the rubber boots, from the spec doc, with no game. */
class ArmorRuleTest {
	private static final double EPS = 1e-9;
	private static final int NANO_EU = 40;
	private static final int QUANTUM_EU = 30;

	private static double[] suit(double chestRatio) {
		return new double[] {
				ArmorRule.share(Slot.HELMET, 1.0),
				ArmorRule.share(Slot.CHESTPLATE, chestRatio),
				ArmorRule.share(Slot.LEGGINGS, 1.0),
				ArmorRule.share(Slot.BOOTS, 1.0) };
	}

	@Test
	void slotFractionsAddUpToOne() {
		assertEquals(0.15, ArmorRule.share(Slot.HELMET, 1.0), EPS);
		assertEquals(0.40, ArmorRule.share(Slot.CHESTPLATE, 1.0), EPS);
		assertEquals(0.30, ArmorRule.share(Slot.LEGGINGS, 1.0), EPS);
		assertEquals(0.15, ArmorRule.share(Slot.BOOTS, 1.0), EPS);
		assertEquals(0.44, ArmorRule.share(Slot.CHESTPLATE, 1.1), EPS);
		assertEquals(0.0, ArmorRule.share(Slot.CHESTPLATE, 0.0), EPS);
	}

	@Test
	void limitIsChargeOverEuPerDamage() {
		assertEquals(2500, ArmorRule.limit(100000, NANO_EU));
		assertEquals(33333, ArmorRule.limit(1000000, QUANTUM_EU));
		assertEquals(0, ArmorRule.limit(39, NANO_EU));
		assertEquals(1, ArmorRule.limit(40, NANO_EU));
		// The packs spend no EU per damage and hold nothing.
		assertEquals(0, ArmorRule.limit(60000, 0));
		assertEquals(0, ArmorRule.limit(-40, NANO_EU));
	}

	@Test
	void absorbedAllNeedsOneLimitPerShare() {
		assertThrows(IllegalArgumentException.class,
				() -> ArmorRule.absorbedAll(10, new double[] { 0.15, 0.4 }, new int[] { 1 }));
	}

	@Test
	void chargedNanoSuitAbsorbsTheWholeHit() {
		int full = ArmorRule.limit(100000, NANO_EU);
		double[] held = ArmorRule.absorbedAll(10, suit(1.0), new int[] { full, full, full, full });

		assertArrayEquals(new double[] { 1.5, 4.0, 3.0, 1.5 }, held, EPS);
		assertEquals(10.0, held[0] + held[1] + held[2] + held[3], EPS);
		assertEquals(40, ArmorRule.energy(held[0], NANO_EU));
		assertEquals(160, ArmorRule.energy(held[1], NANO_EU));
		assertEquals(120, ArmorRule.energy(held[2], NANO_EU));
		assertEquals(40, ArmorRule.energy(held[3], NANO_EU));
	}

	@Test
	void emptyPieceHoldsNothingAndALowChargeHoldsItsLimit() {
		double[] held = ArmorRule.absorbedAll(10, suit(1.0), new int[] { 0, 2, 2500, 2500 });

		assertArrayEquals(new double[] { 0.0, 2.0, 3.0, 1.5 }, held, EPS);
		assertEquals(0, ArmorRule.energy(held[0], NANO_EU));
		assertEquals(80, ArmorRule.energy(held[1], NANO_EU));
	}

	@Test
	void quantumSuitSharesAreScaledToTheHit() {
		int full = ArmorRule.limit(1000000, QUANTUM_EU);
		double[] held = ArmorRule.absorbedAll(20, suit(1.1), new int[] { full, full, full, full });

		assertEquals(20.0, held[0] + held[1] + held[2] + held[3], EPS);
		assertEquals(20 * 0.44 / 1.04, held[1], EPS);
		assertEquals(20 * 0.15 / 1.04, held[0], EPS);
	}

	@Test
	void energyIsWholePointsAtLeastOne() {
		assertEquals(0, ArmorRule.energy(0, NANO_EU));
		assertEquals(40, ArmorRule.energy(0.2, NANO_EU));
		assertEquals(40, ArmorRule.energy(1.99, NANO_EU));
		assertEquals(60, ArmorRule.energy(2.0, QUANTUM_EU));
	}

	@Test
	void displayIsRoundedTwentyTimesTheShare() {
		assertEquals(3, ArmorRule.display(ArmorRule.share(Slot.HELMET, 1.0)));
		assertEquals(8, ArmorRule.display(ArmorRule.share(Slot.CHESTPLATE, 1.0)));
		assertEquals(6, ArmorRule.display(ArmorRule.share(Slot.LEGGINGS, 1.0)));
		assertEquals(3, ArmorRule.display(ArmorRule.share(Slot.BOOTS, 1.0)));
		assertEquals(9, ArmorRule.display(ArmorRule.share(Slot.CHESTPLATE, 1.1)));
		assertEquals(0, ArmorRule.display(ArmorRule.share(Slot.CHESTPLATE, 0.0)));
	}

	@Test
	void rubberBootsHoldAShortFallWhole() {
		assertEquals(1.0, ArmorRule.rubberBootsShare(7.9), EPS);
		assertEquals(7.0, ArmorRule.absorbed(7, ArmorRule.rubberBootsShare(7), Integer.MAX_VALUE), EPS);
		assertEquals(4, ArmorRule.rubberBootsWear(7));
		assertEquals(1, ArmorRule.rubberBootsWear(1));
		assertEquals(1, ArmorRule.rubberBootsWear(0.5));
		assertEquals(0, ArmorRule.rubberBootsWear(0));
	}

	@Test
	void rubberBootsHoldPartOfALargeFall() {
		assertEquals(0.875, ArmorRule.rubberBootsShare(8), EPS);
		double held = ArmorRule.absorbed(12, ArmorRule.rubberBootsShare(12), Integer.MAX_VALUE);
		assertEquals(10.5, held, EPS);
		assertEquals(5, ArmorRule.rubberBootsWear(held));
	}
}
