package com.goodoldtimes.wirelessredstone.ether;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

/** The pearl of the wireless parts. Expected numbers come from the arithmetic of the original, written out in each test. */
class PartRuleTest {
	private static final long[] TIMES = {0, 1, 19, 20, 777, 99_999, 100_000, 100_001, 123_456_789L};

	private static IntUnaryOperator draws(Integer... values) {
		Deque<Integer> left = new ArrayDeque<>(Arrays.asList(values));
		return bound -> {
			int value = left.removeFirst();
			assertTrue(value < bound, value + " cannot come from " + bound);
			return value;
		};
	}

	@Test
	void frequencyZeroNeverTurns() {
		for (long time : TIMES) {
			assertEquals(0.0F, PartRule.rotation(time, 0, 0.5F));
			assertEquals(0.0F, PartRule.pearlAngle(3, time, 0, 0.5F));
			assertEquals(0.0F, PartRule.pearlAngle(-3, time, 0, 0.5F));
		}
	}

	@Test
	void aHigherFrequencyTurnsFaster() {
		for (int frequency : new int[] {1, 2, 100, 5000}) {
			for (long time : TIMES) {
				float turns = (float) (((int) (time % 100_000L) + 0.25F) / 20.0F * (5.960000038146972E-4 * frequency + 0.02F));
				assertEquals(turns * 6.2832F, PartRule.rotation(time, frequency, 0.25F));
			}
			assertTrue(PartRule.rotation(100, frequency, 0.0F) > PartRule.rotation(100, frequency - 1, 0.0F));
		}
	}

	/** On at 1000, off at 1300 after 300 ticks, on again at 5000. */
	@Test
	void aTransmitterSwitchedOnAgainGoesOnFromWhereItRested() {
		int frequency = 700;
		int on = PartRule.spinOffset(-1, 1000, true);
		assertEquals(999, on);
		int off = PartRule.spinOffset(on, 1300, false);
		assertEquals(-301, off);
		float rest = PartRule.rotation(301, frequency, 0.0F);
		assertEquals(rest, PartRule.pearlAngle(off, 1300, frequency, 0.0F));
		assertEquals(rest, PartRule.pearlAngle(off, 4999, frequency, 0.7F), "it moved while off");
		int again = PartRule.spinOffset(off, 5000, true);
		assertEquals(rest, PartRule.pearlAngle(again, 5000, frequency, 0.0F));
		assertEquals(PartRule.rotation(311, frequency, 0.0F), PartRule.pearlAngle(again, 5010, frequency, 0.0F));
	}

	/** The receiver turns while it is not jammed: only a jam and its end move the offset. */
	@Test
	void aReceiversOffsetMovesOnlyOnJamAndUnjam() {
		int turning = PartRule.receiverSpinOffset(0, 500, true);
		assertEquals(0, turning);
		assertEquals(turning, PartRule.receiverSpinOffset(turning, 900, true));
		int jammed = PartRule.receiverSpinOffset(turning, 1000, false);
		assertEquals(-1000, jammed);
		assertEquals(jammed, PartRule.receiverSpinOffset(jammed, 1700, false));
		int freed = PartRule.receiverSpinOffset(jammed, 2500, true);
		assertEquals(1500, freed);
		assertEquals(PartRule.pearlAngle(jammed, 2500, 9, 0.0F), PartRule.pearlAngle(freed, 2500, 9, 0.0F));
	}

	/** A quirk of the original, for both parts. */
	@Test
	void aPearlStoppedInTheTickItStartedGoesOnTurning() {
		assertEquals(0, PartRule.spinOffset(40, 40, false));
		assertEquals(0, PartRule.spinOffset(7, 100_007, false));
		assertEquals(0, PartRule.receiverSpinOffset(40, 40, false));
		assertTrue(PartRule.pearlAngle(0, 60, 9, 0.0F) > PartRule.pearlAngle(0, 50, 9, 0.0F));
	}

	/** A quirk of the original, for the receiver only: the time started over 100 ticks ago, and it had turned 500. */
	@Test
	void aReceiverFreedJustAfterTheTimeStartedOverStaysStill() {
		int freed = PartRule.receiverSpinOffset(-500, 200_100, true);
		assertEquals(-400, freed);
		assertEquals(PartRule.pearlAngle(freed, 200_100, 9, 0.0F), PartRule.pearlAngle(freed, 200_900, 9, 0.0F));
		int transmitter = PartRule.spinOffset(-500, 200_100, true);
		assertEquals(99_600, transmitter);
		assertEquals(PartRule.rotation(500, 9, 0.0F), PartRule.pearlAngle(transmitter, 200_100, 9, 0.0F));
	}

	@Test
	void theSpeedOfAJammerIsDrawnAgainNowAndThen() {
		assertEquals(1, PartRule.jammerFrequency(0, draws(50, 0)));
		assertEquals(5000, PartRule.jammerFrequency(1, draws(0, 4999)));
		assertEquals(42, PartRule.jammerFrequency(42, draws(1)));
	}

	@Test
	void aBlinkIsOverInAtMostEightSteps() {
		assertEquals(0, PartRule.blinkStart(draws(0)));
		assertEquals(255, PartRule.blinkStart(draws(255)));
		int longest = 0;
		for (int bits = 0; bits < 256; bits++) {
			int steps = 0;
			for (int left = bits; left != 0; left = PartRule.blinkStep(left)) {
				steps++;
			}
			longest = Math.max(longest, steps);
		}
		assertEquals(8, longest);
		assertEquals(0b101, PartRule.blinkStep(0b1011));
		assertEquals(24, longest * PartRule.BLINK_TICKS);
	}

	/** The eight combinations of the lowest bit, a blink running and the part lit; a running blink has a higher bit set. */
	@Test
	void theLightTable() {
		float brightness = 0.6F;
		float bright = (brightness + 1.0F) * 0.5F;
		float dim = (brightness + 1.0F) * 0.25F;
		for (boolean lowest : new boolean[] {false, true}) {
			for (boolean running : new boolean[] {false, true}) {
				for (boolean lit : new boolean[] {false, true}) {
					int bits = (lowest ? 1 : 0) | (running ? 0b100 : 0);
					float expected = !lowest && (running || lit) ? bright : dim;
					assertEquals(expected, PartRule.pearlLight(brightness, bits, false, lit, 5), "bits " + bits + ", lit " + lit);
				}
			}
		}
		assertEquals(dim, PartRule.pearlLight(brightness, 0, true, true, 5), "jammed");
		assertEquals(dim, PartRule.pearlLight(brightness, 0, false, true, 0), "tuned to nothing");
		assertEquals(bright, PartRule.jammerLight(brightness, true));
		assertEquals(brightness * 0.75F, PartRule.jammerLight(brightness, false));
	}

	@Test
	void thePearlBobsByTheTimeAndThePlace() {
		for (long time : TIMES) {
			double sine = Math.sin(((int) ((time + 2 * 3 + 64 * 5 + -7 * 9) % 100_000L) + 0.5F) * 0.017453 * 7);
			assertEquals(sine * 0.04, PartRule.bob(time, 2, 64, -7, 0.5F, PartRule.bobAmplitude(PartRule.TRANSMITTER)));
			assertEquals(sine * 0.02, PartRule.bob(time, 2, 64, -7, 0.5F, PartRule.bobAmplitude(PartRule.RECEIVER)));
			assertEquals(sine * 0.02, PartRule.bob(time, 2, 64, -7, 0.5F, PartRule.bobAmplitude(PartRule.JAMMER)));
		}
	}

	@Test
	void theReceiverHoldsItsPearlOnTheDish() {
		assertArrayEquals(new double[] {0.08, 0.755, 0.0}, PartRule.pearlOffset(PartRule.RECEIVER));
		assertArrayEquals(new double[] {0.0755, 0.255, 0.0}, PartRule.focusOffset(PartRule.RECEIVER));
		assertEquals(0.04F, PartRule.pearlScale(PartRule.RECEIVER));
		assertEquals(0.7854F, PartRule.pearlTilt(PartRule.RECEIVER));
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.JAMMER}) {
			assertArrayEquals(new double[] {0.3125, 0.74, 0.0}, PartRule.pearlOffset(type));
			assertArrayEquals(new double[] {0.3125, 0.24, 0.0}, PartRule.focusOffset(type));
			assertEquals(0.06F, PartRule.pearlScale(type));
			assertEquals(0.0F, PartRule.pearlTilt(type));
		}
	}
}
