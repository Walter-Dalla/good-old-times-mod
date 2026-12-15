package com.goodoldtimes.enderstorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class EnderFrequencyTest {
	@Test
	void roundTripOfEveryFrequency() {
		for (int f = 0; f <= EnderFrequency.MAX; f++) {
			int c0 = EnderFrequency.colour(f, 0);
			int c1 = EnderFrequency.colour(f, 1);
			int c2 = EnderFrequency.colour(f, 2);
			assertEquals(f, EnderFrequency.of(c0, c1, c2), "frequency " + f);
		}
	}

	@Test
	void packsButtonZeroInTheHighBits() {
		assertEquals(0xF03, EnderFrequency.of(15, 0, 3));
		assertEquals(15, EnderFrequency.colour(0xF03, 0));
		assertEquals(0, EnderFrequency.colour(0xF03, 1));
		assertEquals(3, EnderFrequency.colour(0xF03, 2));
	}

	@Test
	void masksEachColourAndTheValue() {
		assertEquals(EnderFrequency.of(1, 2, 3), EnderFrequency.of(17, 18, 19));
		assertEquals(0x234, EnderFrequency.masked(0x1234));
		assertEquals(EnderFrequency.MAX, EnderFrequency.masked(-1));
	}

	@Test
	void otherButtonGivesWhite() {
		assertEquals(0, EnderFrequency.colour(EnderFrequency.MAX, 3));
		assertEquals(0, EnderFrequency.colour(EnderFrequency.MAX, -1));
	}

	@Test
	void withColourChangesOnlyThatButton() {
		assertEquals(0x503, EnderFrequency.withColour(0xF03, 0, 5));
		assertEquals(0xFA3, EnderFrequency.withColour(0xF03, 1, 10));
		assertEquals(0xF0E, EnderFrequency.withColour(0xF03, 2, 14));
		assertEquals(0xF03, EnderFrequency.withColour(0xF03, 0, 15));
		assertEquals(0xF13, EnderFrequency.withColour(0xF03, 1, 17));
		assertThrows(IllegalArgumentException.class, () -> EnderFrequency.withColour(0, 3, 1));
	}

	@Test
	void colourNamesInWoolOrder() {
		List<String> expected = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
		assertEquals(EnderFrequency.COLOURS, expected.size());
		for (int i = 0; i < EnderFrequency.COLOURS; i++) {
			assertEquals(expected.get(i), EnderFrequency.colourName(i));
		}
		assertThrows(IllegalArgumentException.class, () -> EnderFrequency.colourName(16));
	}
}
