package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.redpower.control.MonitorKeys.Key;

/** The table of keys of docs/modpack/redpower-2-computador.md. */
class MonitorKeysTest {
	private static final int NOTHING = MonitorKeys.NOTHING;

	private final MonitorKeys keys = new MonitorKeys();

	private int press(Key key, int character, boolean control) {
		return keys.pressed(key, character, control, false);
	}

	@ParameterizedTest
	@CsvSource({"ENTER, 13, false, 13", "ENTER, 13, true, 13", "BACKSPACE, 8, false, 8", "BACKSPACE, 8, true, 127", "TAB, 9, false, 9",
			"TAB, 9, true, 9", "SPACE, 32, true, 32"})
	void aKeyThatTypesNothingHasItsByte(Key key, int character, boolean control, int sent) {
		assertEquals(sent, press(key, character, control));
	}

	@Test
	void controlAndALetterGiveItsPlaceInTheAlphabet() {
		for (int letter = 'a'; letter <= 'z'; letter++) {
			assertEquals(letter - 'a' + 1, press(Key.OTHER, letter, true), "Ctrl+" + (char) letter);
			assertEquals(NOTHING, press(Key.OTHER, letter, false), "the press of " + (char) letter);
		}
		assertEquals(27, press(Key.OTHER, '[', true));
		assertEquals(28, press(Key.OTHER, '\\', true));
		assertEquals(29, press(Key.OTHER, ']', true));
	}

	/** Delete, F1, the arrows, and the characters beside the ranges of the control codes. */
	@ParameterizedTest
	@CsvSource({"127", "0x4000003A", "0x4000004F", "0x40000052", "50", "90", "94", "96", "123"})
	void otherKeysSendNothing(String character) {
		int code = Integer.decode(character);
		assertEquals(NOTHING, press(Key.OTHER, code, false));
		assertEquals(NOTHING, press(Key.OTHER, code, true));
	}

	@ParameterizedTest
	@CsvSource({"65, 65", "32, 32", "126, 126", "0xE7, 0xE7", "0x20AC, 0xAC", "0x100, 0"})
	void aCharacterSendsItsLowByte(String character, String sent) {
		assertEquals(NOTHING, press(Key.OTHER, 'a', false));
		assertEquals(Integer.decode(sent), keys.typed(Integer.decode(character)));
	}

	@ParameterizedTest
	@CsvSource({"3", "8", "13", "27", "127", "0x9F"})
	void aControlCharacterIsNeverTyped(String character) {
		assertEquals(NOTHING, keys.typed(Integer.decode(character)));
	}

	@Test
	void aHeldKeySendsOneByte() {
		assertEquals(NOTHING, press(Key.OTHER, 'a', false));
		assertEquals('a', keys.typed('a'));
		assertEquals(8, press(Key.BACKSPACE, 8, false));
		for (int i = 0; i < 3; i++) {
			assertEquals(NOTHING, keys.pressed(Key.OTHER, 'a', false, true));
			assertEquals(NOTHING, keys.typed('a'));
			assertEquals(NOTHING, keys.pressed(Key.BACKSPACE, 8, false, true));
		}
	}

	/** The platform may give a character for a key that has sent its byte already. */
	@Test
	void aPressWithAByteOfItsOwnSendsNoCharacter() {
		assertEquals(' ', press(Key.SPACE, ' ', true));
		assertEquals(NOTHING, keys.typed(' '));
		assertEquals(3, press(Key.OTHER, 'c', true));
		assertEquals(NOTHING, keys.typed('c'));
	}

	/** An apostrophe that waits for a letter and gets a t: the layout gives both characters at the press of the t. */
	@Test
	void anAccentWithNoLetterForItLosesNothing() {
		assertEquals(NOTHING, press(Key.OTHER, 't', false));
		assertEquals('\'', keys.typed('\''));
		assertEquals('t', keys.typed('t'));
	}

	@Test
	void theNextPressSendsAgain() {
		keys.pressed(Key.OTHER, 'a', false, true);
		assertEquals(NOTHING, press(Key.OTHER, 'b', false));
		assertEquals('b', keys.typed('b'));
		assertEquals(NOTHING, press(Key.OTHER, 'b', false));
		assertEquals('b', keys.typed('b'));
		keys.released();
		assertEquals('c', keys.typed('c'), "a character with no press, as an on-screen keyboard gives");
	}
}
