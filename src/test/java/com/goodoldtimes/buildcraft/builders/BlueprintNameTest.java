package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The name rule of the architect table: control characters out, trimmed, cut at 88 characters. */
class BlueprintNameTest {
	@Test
	void keepsAPlainName() {
		assertEquals("casa 2", BlueprintName.clean("casa 2"));
	}

	@Test
	void removesControlCharacters() {
		assertEquals("abc", BlueprintName.clean("a\u0000b\nc\u007f"));
		assertEquals("ab", BlueprintName.clean("a\tb"));
	}

	@Test
	void removesTheFormattingSign() {
		assertEquals("cred", BlueprintName.clean("§cred"));
		assertEquals("ab", BlueprintName.clean("a§§b"));
		assertEquals("", BlueprintName.clean(" § "));
	}

	@Test
	void trimsBothEnds() {
		assertEquals("torre", BlueprintName.clean("  torre \t"));
	}

	@Test
	void emptyAndBlankStayEmpty() {
		assertEquals("", BlueprintName.clean(""));
		assertEquals("", BlueprintName.clean("   "));
		assertEquals("", BlueprintName.clean("\n\r"));
		assertEquals("", BlueprintName.clean(null));
	}

	@Test
	void cutsAt88Characters() {
		String long100 = "x".repeat(100);
		assertEquals("x".repeat(88), BlueprintName.clean(long100));
		assertEquals("y".repeat(88), BlueprintName.clean("y".repeat(88)));
	}

	@Test
	void cutCountsCharactersNotCodeUnits() {
		String emoji = "😀";
		String name = emoji.repeat(90);
		String cleaned = BlueprintName.clean(name);
		assertEquals(88, cleaned.codePointCount(0, cleaned.length()));
		assertEquals(emoji.repeat(88), cleaned);
	}

	@Test
	void cutOnASpaceIsTrimmed() {
		String name = "a".repeat(87) + " b";
		assertEquals("a".repeat(87), BlueprintName.clean(name));
	}

	@Test
	void controlCharactersDoNotCountTowardTheCut() {
		String name = "\u0001".repeat(20) + "z".repeat(88);
		assertEquals("z".repeat(88), BlueprintName.clean(name));
	}
}
