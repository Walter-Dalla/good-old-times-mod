package com.goodoldtimes.ee2.device;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/** Expected readings from stepping the statements of ItemDiviningRod.java:74-90 and 138-142. */
class DiviningRuleTest {
	@Test
	void eachRangeHasItsDepthAndCost() {
		assertArrayEquals(new int[] {3, 16, 64}, IntStream.range(0, 3).map(DiviningRule::depth).toArray());
		assertArrayEquals(new int[] {2, 4, 8}, IntStream.range(0, 3).map(DiviningRule::cost).toArray());
	}

	@Test
	void aBetterRodWaitsLess() {
		assertArrayEquals(new int[] {60, 30, 20}, IntStream.range(0, 3).map(DiviningRule::cooldown).toArray());
	}

	@Test
	void aRodHasAsManyRangesAsItsKindPlusOne() {
		assertArrayEquals(new int[] {0}, ranges(DiviningRule.LOW, 1));
		assertArrayEquals(new int[] {1, 0}, ranges(DiviningRule.MEDIUM, 2));
		assertArrayEquals(new int[] {1, 2, 0}, ranges(DiviningRule.HIGH, 3));
	}

	@Test
	void nothingOfValueIsNotANumber() {
		assertReading("NaN", 0, 0, 0);
	}

	@Test
	void theBestAreThoseBeatenInOrder() {
		assertReading("2752.0", 8192, 64, 1, 1, 64, 8192);
		assertReading("2752.0", 8192, 0, 0, 8192, 64, 1);
		assertReading("1704.0", 8192, 256, 64, 1, 64, 8, 256, 8192);
		assertReading("9.0", 20, 10, 5, 5, 3, 10, 7, 20);
	}

	@Test
	void theAverageIsRoundedDown() {
		assertReading("1.0", 2, 1, 0, 1, 1, 2);
		assertReading("64.0", 64, 0, 0, 64, 64);
	}

	/** A mushroom block whose second draw came out empty still count as a block. */
	@Test
	void aValueOfZeroLowersTheAverage() {
		assertReading("32.0", 64, 0, 0, 64, 0);
	}

	private static int[] ranges(int kind, int presses) {
		return IntStream.iterate(DiviningRule.nextRange(kind, 0), range -> DiviningRule.nextRange(kind, range)).limit(presses).toArray();
	}

	private static void assertReading(String average, int best, int second, int third, int... values) {
		DiviningRule.Reading reading = new DiviningRule.Reading();
		for (int value : values) {
			reading.add(value);
		}
		assertEquals(average, reading.average());
		assertArrayEquals(new int[] {best, second, third}, new int[] {reading.best(), reading.second(), reading.third()});
	}
}
