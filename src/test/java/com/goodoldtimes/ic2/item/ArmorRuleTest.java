package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.item.ArmorRule.Piece;
import com.goodoldtimes.ic2.item.ArmorRule.Result;
import com.goodoldtimes.ic2.item.ArmorRule.Slot;

/** The electric armour's numbers and the rubber boots, from the spec doc, with no game. */
class ArmorRuleTest {
	private static final double EPS = 1e-9;
	private static final int NANO_EU = 40;
	private static final int QUANTUM_EU = 30;

	private static final int UNLIMITED = Integer.MAX_VALUE;

	private static Piece nano(Slot slot, int charge) {
		return new Piece(0, ArmorRule.share(slot, 1.0), ArmorRule.limit(charge, NANO_EU));
	}

	private static Piece quantum(Slot slot, int max) {
		return new Piece(0, ArmorRule.share(slot, slot == Slot.CHESTPLATE ? 1.1 : 1.0), max);
	}

	private static Piece rubberBoots(double fall) {
		return new Piece(10, ArmorRule.rubberBootsShare(fall), UNLIMITED);
	}

	/**
	 * One hit through the step. The expected numbers come from the original's own statements, run on the same
	 * pieces: {@code left25} is its result times 25 plus the remainder it keeps, a whole number.
	 */
	private static Result step(double hit, int left25, int[] wear, Piece... pieces) {
		Result result = ArmorRule.apply(hit, List.of(pieces));
		assertEquals(left25, Math.floor(result.left() * 25 + EPS), "left");
		assertArrayEquals(wear, result.wear());
		return result;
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
	void noPieceLeavesTheHit() {
		Result result = ArmorRule.apply(7, List.of());

		assertEquals(7.0, result.left(), EPS);
		assertEquals(0, result.absorbed().length);
		assertEquals(0, result.wear().length);
	}

	@Test
	void nanoChestplateWithLowChargeHoldsOnePoint() {
		// 1000 EU is a limit of 25, against a part of 0.40 x 10 x 25 = 100.
		Result result = step(10, 225, new int[] { 1 }, nano(Slot.CHESTPLATE, 1000));

		assertEquals(9.0, result.left(), EPS);
		assertEquals(1.0, result.absorbed()[0], EPS);
	}

	@Test
	void chargedNanoChestplateHoldsItsPartUpToAHundredPoints() {
		assertEquals(6.0, step(10, 150, new int[] { 4 }, nano(Slot.CHESTPLATE, 100000)).left(), EPS);
		assertEquals(60.0, step(100, 1500, new int[] { 40 }, nano(Slot.CHESTPLATE, 100000)).left(), EPS);
		assertEquals(200.0, step(300, 5000, new int[] { 100 }, nano(Slot.CHESTPLATE, 100000)).left(), EPS);
	}

	@Test
	void whatIsLeftKeepsItsFraction() {
		Result result = step(2.4, 36, new int[] { 1 }, nano(Slot.CHESTPLATE, 100000));

		assertEquals(1.44, result.left(), EPS);
		assertEquals(0.96, result.absorbed()[0], EPS);
	}

	@Test
	void chargedNanoSuitHoldsTheWholeHit() {
		Result result = step(10, 0, new int[] { 1, 4, 3, 1 }, nano(Slot.HELMET, 100000), nano(Slot.CHESTPLATE, 100000),
				nano(Slot.LEGGINGS, 100000), nano(Slot.BOOTS, 100000));

		assertArrayEquals(new double[] { 1.5, 4.0, 3.0, 1.5 }, result.absorbed(), EPS);
	}

	@Test
	void anEmptyPieceHoldsNothing() {
		step(10, 250, new int[] { 0 }, nano(Slot.CHESTPLATE, 39));
	}

	@Test
	void commonArmourSharesTheStepByItsPoints() {
		// An unworn iron chestplate, 6 points and 240 uses, beside a charged nano helmet.
		Result result = step(10, 152, new int[] { 1, 2 }, nano(Slot.HELMET, 100000), ArmorRule.common(6, 240));

		assertEquals(6.1, result.left(), EPS);
		// With 9 uses left it holds 10 / 25 of a point.
		assertEquals(0.4, ArmorRule.apply(10, List.of(ArmorRule.common(6, 9))).absorbed()[0], EPS);
		assertEquals(UNLIMITED, ArmorRule.common(6, UNLIMITED).max());
	}

	@Test
	void quantumSuitSharesAreScaledToTheHit() {
		Result result = step(20, 0, new int[] { 2, 8, 5, 2 }, quantum(Slot.HELMET, 33333), quantum(Slot.CHESTPLATE, 33333),
				quantum(Slot.LEGGINGS, 33333), quantum(Slot.BOOTS, 33333));

		assertEquals(20 * 0.44 / 1.04, result.absorbed()[1], EPS);
		assertEquals(20 * 0.15 / 1.04, result.absorbed()[0], EPS);
	}

	@Test
	void aPieceAtItsLimitGivesTheOthersTheirOwnSharesBack() {
		// The chestplate stops at 100 / 25 = 4 points; the others add up to 0.60 and are not divided any more.
		Result result = step(20, 100, new int[] { 3, 4, 6, 3 }, quantum(Slot.HELMET, 33333), quantum(Slot.CHESTPLATE, 100),
				quantum(Slot.LEGGINGS, 33333), quantum(Slot.BOOTS, 33333));

		assertArrayEquals(new double[] { 3.0, 4.0, 6.0, 3.0 }, result.absorbed(), EPS);
	}

	@Test
	void aHigherPriorityTakesItsPartFirst() {
		// Listed last, the rubber boots still hold 0.875 of 8; the electric boots hold 0.15 of the 1 left.
		Result result = step(8, 21, new int[] { 1, 7 }, nano(Slot.BOOTS, 100000), rubberBoots(8));

		assertEquals(0.85, result.left(), EPS);
		assertArrayEquals(new double[] { 0.15, 7.0 }, result.absorbed(), EPS);
	}

	@Test
	void aLevelThatUsesTheHitUpLeavesNothingToTheNext() {
		step(7, 0, new int[] { 7, 0 }, rubberBoots(7), nano(Slot.BOOTS, 100000));
		// Shares above 1 in the first level use it up too.
		step(10, 0, new int[] { 5, 5, 0 }, new Piece(10, 0.8, UNLIMITED), new Piece(10, 0.8, UNLIMITED), nano(Slot.CHESTPLATE, 100000));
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
		assertEquals(7.0, step(7, 0, new int[] { 7 }, rubberBoots(7)).absorbed()[0], EPS);
		assertEquals(4, ArmorRule.rubberBootsWear(7));
		assertEquals(1, ArmorRule.rubberBootsWear(1));
		assertEquals(1, ArmorRule.rubberBootsWear(0.5));
		assertEquals(0, ArmorRule.rubberBootsWear(0));
	}

	@Test
	void rubberBootsHoldPartOfALargeFall() {
		assertEquals(0.875, ArmorRule.rubberBootsShare(8), EPS);
		double held = step(12, 37, new int[] { 10 }, rubberBoots(12)).absorbed()[0];
		assertEquals(10.5, held, EPS);
		assertEquals(5, ArmorRule.rubberBootsWear(held));
	}
}
