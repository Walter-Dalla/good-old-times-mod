package com.goodoldtimes.client.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Box;
import com.goodoldtimes.client.wirelessredstone.SnifferGeometry.Lights;
import com.goodoldtimes.client.wirelessredstone.SnifferGeometry.Tip;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule.Colour;

/** The screen of the sniffers: the places, the square of each frequency, the pages and the glow. */
class SnifferGeometryTest {
	/** In a 427 x 240 window: centre 213, 120. */
	@Test
	void theBackgroundAndTheButtonsAreAroundTheCentre() {
		assertEquals(new Box(85, 20, 256, 200), SnifferGeometry.PANEL.in(427, 240));
		assertEquals(new Box(253, 195, 50, 20), SnifferGeometry.NEXT.in(427, 240));
		assertEquals(new Box(123, 195, 50, 20), SnifferGeometry.PREVIOUS.in(427, 240));
	}

	@ParameterizedTest
	@CsvSource({"1, 8, 24", "2, 14, 24", "40, 242, 24", "41, 8, 30", "1000, 242, 168", "1001, 8, 24", "5000, 242, 168"})
	void eachFrequencyHasItsSquare(int frequency, int x, int y) {
		assertEquals(new Box(x, y, 5, 5), SnifferGeometry.square(frequency));
	}

	/** Every pixel of every square of every page is of the frequency drawn there. */
	@Test
	void thePointerFindsTheSquareDrawnUnderIt() {
		for (int frequency = 1; frequency <= Ether.MAX_FREQUENCY; frequency++) {
			int page = FrequencyRule.pageOf(frequency);
			Box square = SnifferGeometry.square(frequency);
			for (int y = square.y(); y < square.bottom(); y++) {
				for (int x = square.x(); x < square.right(); x++) {
					assertEquals(frequency, SnifferGeometry.frequencyAt(page, x, y));
				}
			}
		}
	}

	/** The gap is of the square before it, and the 5 pixels before the first column and row are of these. */
	@ParameterizedTest
	@CsvSource({"13, 29, 1", "14, 24, 2", "3, 19, 1", "2, 24, 0", "8, 18, 0", "247, 173, 1000", "248, 173, 0", "247, 174, 0"})
	void theEdgesOfTheSquares(int x, int y, int frequency) {
		assertEquals(frequency, SnifferGeometry.frequencyAt(0, x, y));
	}

	@ParameterizedTest
	@CsvSource({"0, 1, 1", "4, 1, 0", "0, -1, 4", "3, -1, 2"})
	void thePagesGoRound(int page, int change, int turned) {
		assertEquals(turned, SnifferGeometry.turn(page, change));
	}

	/** Nine tenths a tick, rounded down: (byte) (brightness * 0.9) in the original. */
	@Test
	void whatGoesOffFadesAndWhatIsOnIsBrightest() {
		int[] expected = {57, 51, 45, 40, 36, 32, 28, 25, 22, 19, 17, 15, 13, 11, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0, 0};
		int brightness = SnifferGeometry.glow(0, true);
		assertEquals(64, brightness);
		for (int next : expected) {
			brightness = SnifferGeometry.glow(brightness, false);
			assertEquals(next, brightness);
		}
	}

	/** Half way, red goes from 0x70 to 0x70 + 143 / 2 in the centre and from 0x50 to 0x50 + 158 / 2 in the border. */
	@ParameterizedTest
	@CsvSource({"0, 0xFF700000, 0xFF500000", "32, 0xFFB70000, 0xFF9F0000", "64, 0xFFFF0000, 0xFFEE0000"})
	void theSquareGoesFromTheOffColourToTheOnColour(int brightness, String centre, String border) {
		assertEquals(Long.decode(centre).intValue(), SnifferGeometry.centre(brightness, false));
		assertEquals(Long.decode(border).intValue(), SnifferGeometry.border(Ether.NO_COLOUR, brightness, false));
	}

	@Test
	void aColourOfItsOwnIsTheBorderWhateverTheGlow() {
		assertEquals(Colour.BLUE.argb(), SnifferGeometry.border(Colour.BLUE.ordinal(), 0, false));
		assertEquals(Colour.BLUE.argb(), SnifferGeometry.border(Colour.BLUE.ordinal(), 64, false));
	}

	/** The private sniffer never tells the name; only it says that the player is jammed. */
	@ParameterizedTest
	@CsvSource({
			"false, false, '', NUMBER", "false, false, door, NUMBER_AND_NAME", "false, true, '', NUMBER", "false, true, door, NUMBER_AND_NAME",
			"true, false, '', NUMBER", "true, false, door, NUMBER", "true, true, '', JAMMED", "true, true, door, JAMMED"})
	void eachSnifferHasItsTip(boolean isPrivate, boolean jammed, String name, Tip tip) {
		assertEquals(tip, SnifferGeometry.tip(isPrivate, jammed, name));
	}

	/** On and off between two ticks still shows, and fades. */
	@Test
	void aPulseIsBrightAtOnce() {
		Lights lights = new Lights();
		lights.set(7, true);
		assertEquals(64, lights.brightness(7));
		lights.set(7, false);
		assertEquals(64, lights.brightness(7));
		lights.tick();
		assertEquals(57, lights.brightness(7));
		assertEquals(0, lights.brightness(8));
	}

	/** What was on before the jam and is off after it does not fade; what is on after it glows. */
	@Test
	void aJamDarkensEverythingUntilTheNextState() {
		Lights lights = new Lights();
		lights.set(1, true);
		lights.set(5000, true);
		lights.jam();
		assertTrue(lights.isJammed());
		assertEquals(0, lights.brightness(1));
		lights.tick();
		assertEquals(0, lights.brightness(1), "it was still taken to be on");
		lights.setAll(frequency -> frequency == 5000);
		assertFalse(lights.isJammed());
		lights.tick();
		assertEquals(0, lights.brightness(1));
		assertEquals(64, lights.brightness(5000));
	}

	@Test
	void aJamHidesTheGlowAndTheColour() {
		assertEquals(0xFF707070, SnifferGeometry.centre(64, true));
		assertEquals(0xFF505050, SnifferGeometry.border(Colour.BLUE.ordinal(), 64, true));
	}
}
