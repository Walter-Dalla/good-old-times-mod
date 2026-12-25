package com.goodoldtimes.ee2.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.IntSupplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.ee2.power.FuelMeter.Levels;
import com.goodoldtimes.ee2.power.FuelMeter.Paid;

/** The five ways of filling the meter, with coal (16) and charcoal (4); the numbers come from stepping the original's statements. */
class FuelMeterTest {
	/** A player with {@code left} pieces of one fuel. */
	private static final class Purse implements IntSupplier {
		private final int unit;
		private int left;

		private Purse(int unit, int left) {
			this.unit = unit;
			this.left = left;
		}

		@Override
		public int getAsInt() {
			if (left == 0) {
				return 0;
			}
			left--;
			return unit;
		}
	}

	@ParameterizedTest
	@CsvSource({"0,16,9,16,8", "0,4,9,4,8", "1,16,9,1,9", "-5,4,9,-1,8", "-5,16,9,11,8", "0,4,0,0,0"})
	void beforeACell(int balance, int unit, int pieces, int after, int left) {
		Purse purse = new Purse(unit, pieces);
		assertEquals(after, FuelMeter.beforeCell(balance, purse));
		assertEquals(left, purse.left);
	}

	@ParameterizedTest
	@CsvSource({"0,16,9,2,14,8", "0,4,9,2,2,8", "0,16,9,4,12,8", "0,4,9,4,0,8", "0,16,9,8,8,8", "0,4,9,8,0,7", "0,4,1,8,-4,0", "0,4,0,8,-8,0", "8,4,9,8,0,9"})
	void theRodChargesPaidOrNot(int balance, int unit, int pieces, int cost, int after, int left) {
		Purse purse = new Purse(unit, pieces);
		assertEquals(after, FuelMeter.divine(balance, cost, purse));
		assertEquals(left, purse.left);
	}

	@ParameterizedTest
	@CsvSource({"0,16,9,true,0,8", "0,4,9,true,0,5", "0,4,3,false,12,0", "3,16,9,true,3,8", "3,4,9,true,3,5", "16,16,9,true,0,9", "0,16,0,false,0,0", "-20,16,9,true,12,6"})
	void aSwordLevelBuysUntilItIsPaid(int balance, int unit, int pieces, boolean paid, int after, int left) {
		Purse purse = new Purse(unit, pieces);
		assertEquals(new Paid(after, paid), FuelMeter.swordLevel(balance, purse));
		assertEquals(left, purse.left);
	}

	@ParameterizedTest
	@CsvSource({"0,16,9,0,0,0,9", "0,16,9,1,1,22,7", "0,16,9,3,3,18,6", "0,4,9,1,1,10,4", "0,4,20,3,3,10,10", "0,4,3,3,1,2,0", "0,4,2,3,0,8,0", "25,4,0,3,2,5,0",
			"-32,16,9,2,2,12,5", "-10,4,20,2,0,2,17"})
	void theShearsBuyThreeTimesAroundEachLevel(int balance, int unit, int pieces, int charge, int levels, int after, int left) {
		Purse purse = new Purse(unit, pieces);
		assertEquals(new Levels(after, levels), FuelMeter.shear(balance, charge, purse));
		assertEquals(left, purse.left);
	}

	@ParameterizedTest
	@CsvSource({"0,16,9,true,12,8", "0,4,9,true,0,8", "3,4,9,true,3,8", "4,4,9,true,0,9", "3,4,0,false,3,0", "-3,4,9,false,1,8"})
	void aStoneBuysOnce(int balance, int unit, int pieces, boolean paid, int after, int left) {
		Purse purse = new Purse(unit, pieces);
		assertEquals(new Paid(after, paid), FuelMeter.stoneUse(balance, purse));
		assertEquals(left, purse.left);
	}

	/** The original writes the fuel in 16 bits: a debt too deep becomes a fortune. */
	@Test
	void aDebtOnePastTheEndTurnsIntoTheLargestBalance() {
		assertEquals(-32768, FuelMeter.divine(-32766, 2, () -> 0));
		assertEquals(32767, FuelMeter.divine(-32767, 2, () -> 0));
		assertEquals(32760, FuelMeter.divine(-32768, 8, () -> 0));
		assertEquals(32767, FuelMeter.wrap(-32769));
	}
}
