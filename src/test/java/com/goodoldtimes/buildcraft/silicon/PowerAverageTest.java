package com.goodoldtimes.buildcraft.silicon;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The mean behind the colour of an energy laser, against {@code EntityEnergyLaser} of BuildCraft
 * 3.1.5: the ring has 100 places (line 7), all 0 at first (lines 29-31), a value takes the place of
 * the oldest (lines 11-20), and the sum is divided by the 100 places from the first value on
 * (line 23).
 */
class PowerAverageTest {
	private static final float EPSILON = 1.0e-4F;

	/** {@code count} times {@code value} into a new ring. */
	@ParameterizedTest
	@CsvSource({
			"0, 4, 0",
			"1, 4, 0.04",
			"25, 4, 1",
			"26, 4, 1.04",
			"50, 4, 2",
			"75, 4, 3",
			"99, 4, 3.96",
			"100, 4, 4",
			"1000, 4, 4",
			"100, 2.5, 2.5",
	})
	void aConstantPowerIsReachedInAHundredTicks(int count, float value, float mean) {
		PowerAverage average = new PowerAverage();
		for (int i = 0; i < count; i++) {
			average.push(value);
		}
		assertEquals(mean, average.mean(), EPSILON);
	}

	/** One tick at full power among zeros hardly shows, and leaves the ring after a hundred ticks. */
	@Test
	void aSingleSpikeDoesNotFlicker() {
		PowerAverage average = new PowerAverage();
		for (int i = 0; i < 150; i++) {
			average.push(0);
		}
		average.push(4);
		for (int i = 0; i < 100; i++) {
			assertEquals(0.04F, average.mean(), EPSILON, i + " ticks after the spike");
			average.push(0);
		}
		assertEquals(0, average.mean(), EPSILON);
	}

	/** A laser fed every fourth tick shows a quarter of its power, steadily. */
	@Test
	void aPulsingPowerShowsItsMean() {
		PowerAverage average = new PowerAverage();
		for (int i = 0; i < 100; i++) {
			average.push(i % 4 == 0 ? 4 : 0);
		}
		for (int i = 0; i < 100; i++) {
			assertEquals(1, average.mean(), 0.04F + EPSILON);
			average.push(i % 4 == 0 ? 4 : 0);
		}
	}

	/** Several frames in a tick count once, skipped ticks are made up for, and a clock set back counts nothing. */
	@Test
	void oneValueCountsPerTick() {
		PowerAverage average = new PowerAverage();
		average.advance(5000, 4);
		average.advance(5000, 4);
		average.advance(5000, 4);
		assertEquals(0.04F, average.mean(), EPSILON);
		average.advance(5010, 4);
		assertEquals(0.44F, average.mean(), EPSILON);
		average.advance(5005, 4);
		assertEquals(0.44F, average.mean(), EPSILON);
		average.advance(5006, 4);
		assertEquals(0.48F, average.mean(), EPSILON);
		average.advance(1_000_000, 2);
		assertEquals(2, average.mean(), EPSILON);
	}
}
