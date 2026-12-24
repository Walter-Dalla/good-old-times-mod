package com.goodoldtimes.wirelessredstone.ether;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.wirelessredstone.ether.FrequencyRule.Colour;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

/** The steps, the colours and the pages of the frequencies. */
class FrequencyRuleTest {
	@Test
	void aStepOverAnEndLandsOnTheOtherOne() {
		assertEquals(0, FrequencyRule.step(5000, 1));
		assertEquals(0, FrequencyRule.step(4950, 1000), "not 949: what is left of the step is lost");
		assertEquals(5000, FrequencyRule.step(0, -1));
		assertEquals(5000, FrequencyRule.step(50, -100));
		assertEquals(5000, FrequencyRule.step(4000, 1000));
		assertEquals(0, FrequencyRule.step(1000, -1000));
		assertEquals(130, FrequencyRule.step(120, 10));
		assertEquals(List.of(1, 10, 100, 1000), FrequencyRule.STEPS);
	}

	@Test
	void aDeviceIsSetFromZeroTo5000() {
		assertTrue(FrequencyRule.isSettable(0));
		assertTrue(FrequencyRule.isSettable(5000));
		assertFalse(FrequencyRule.isSettable(-1));
		assertFalse(FrequencyRule.isSettable(5001));
		assertEquals(20, Ether.NAME_LENGTH);
	}

	@Test
	void eachColourIsPaidWithItsLumar() {
		assertEquals(Ether.COLOURS, Colour.values().length);
		assertEquals(List.of("red", "green", "brown", "blue", "purple", "cyan", "light_gray", "gray", "pink", "lime", "yellow",
				"light_blue", "magenta", "orange"), Arrays.stream(Colour.values()).map(Colour::lumar).toList());
		for (Colour colour : Colour.values()) {
			assertEquals(OptionalInt.of(colour.ordinal()), FrequencyRule.paidWith(colour.lumar()));
			assertEquals(0xFF, colour.argb() >>> 24);
		}
		assertEquals(0xFFB3312C, Colour.RED.argb());
		assertEquals(0xFFEB8844, Colour.ORANGE.argb());
	}

	@Test
	void whiteLumarTakesTheColourAwayAndBlackPaysNothing() {
		assertEquals(OptionalInt.of(Ether.NO_COLOUR), FrequencyRule.paidWith("white"));
		assertEquals(OptionalInt.empty(), FrequencyRule.paidWith("black"));
	}

	@Test
	void theSnifferHasFivePagesOfAThousand() {
		assertEquals(0, FrequencyRule.pageOf(1));
		assertEquals(0, FrequencyRule.pageOf(1000));
		assertEquals(1, FrequencyRule.pageOf(1001));
		assertEquals(FrequencyRule.PAGES - 1, FrequencyRule.pageOf(5000));
		assertEquals(4001, FrequencyRule.firstOfPage(4));
		assertEquals(Ether.MAX_FREQUENCY, FrequencyRule.PAGES * FrequencyRule.PAGE_SIZE);
	}
}
