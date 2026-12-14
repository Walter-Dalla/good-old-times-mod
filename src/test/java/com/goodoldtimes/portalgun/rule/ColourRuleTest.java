package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Colours of the portal gun; the derived values were stepped in jshell from the original statements. */
class ColourRuleTest {
	@Test
	void theVocabulary() {
		assertEquals("def", PortalChannel.DEF.serialName());
		assertEquals("coop_a", PortalChannel.COOP_A.serialName());
		assertEquals("coop_b", PortalChannel.COOP_B.serialName());
		assertEquals("self", PortalChannel.SELF.serialName());
		assertTrue(PortalChannel.SELF.perPlayer());
		assertFalse(PortalChannel.DEF.perPlayer());
		assertEquals("blue", PortalColour.BLUE.serialName());
		assertEquals("orange", PortalColour.ORANGE.serialName());
		assertEquals(1, PortalColour.BLUE.bit());
		assertEquals(2, PortalColour.ORANGE.bit());
		assertEquals(PortalColour.ORANGE, PortalColour.BLUE.other());
		assertEquals(PortalColour.BLUE, PortalColour.ORANGE.other());
		assertEquals(0, PortalPlane.CEILING);
		assertEquals(1, PortalPlane.FLOOR);
		assertEquals(2, PortalPlane.WALL);
	}

	@ParameterizedTest
	@CsvSource({
		"DEF, BLUE, 0x0582FF",
		"DEF, ORANGE, 0xFFB006",
		"COOP_A, BLUE, 0x53A6D0",
		"COOP_A, ORANGE, 0x3E03D1",
		"COOP_B, BLUE, 0xF9D660",
		"COOP_B, ORANGE, 0x801614",
	})
	void theFixedTable(PortalChannel channel, PortalColour colour, String hex) {
		assertEquals(Integer.decode(hex), ColourRule.rgb(channel, colour, "Steve"));
		assertEquals(Integer.decode(hex), ColourRule.rgb(channel, colour, "Bob"), "the name matters only for SELF");
	}

	/** Steve's hash has seven hex digits, Bob's five (padded with zeros), P0's second colour has bytes below 0x10. */
	@ParameterizedTest
	@CsvSource({
		"Steve, 0xB381C4, 0x4C7E3B",
		"Bob, 0xEFA6AF, 0x105950",
		"P0, 0x61FFFF, 0x9E00",
	})
	void theSelfColoursComeFromTheName(String name, String blue, String orange) {
		assertEquals(Integer.decode(blue), ColourRule.rgb(PortalChannel.SELF, PortalColour.BLUE, name));
		assertEquals(Integer.decode(orange), ColourRule.rgb(PortalChannel.SELF, PortalColour.ORANGE, name));
	}

	@Test
	void theCrosshairIndicators() {
		assertEquals(0x65B7FF, ColourRule.hudRgb(PortalChannel.DEF, GunRule.Single.NONE, false, "Steve"));
		assertEquals(0xF9BB54, ColourRule.hudRgb(PortalChannel.DEF, GunRule.Single.NONE, true, "Steve"));
		assertEquals(0xF9BB54, ColourRule.hudRgb(PortalChannel.DEF, GunRule.Single.ORANGE, false, "Steve"));
		assertEquals(0xF9BB54, ColourRule.hudRgb(PortalChannel.DEF, GunRule.Single.ORANGE, true, "Steve"));
		assertEquals(0x65B7FF, ColourRule.hudRgb(PortalChannel.DEF, GunRule.Single.BLUE, false, "Steve"));
		assertEquals(0x65B7FF, ColourRule.hudRgb(PortalChannel.DEF, GunRule.Single.BLUE, true, "Steve"));
		assertEquals(0x53A6D0, ColourRule.hudRgb(PortalChannel.COOP_A, GunRule.Single.NONE, false, "Steve"));
		assertEquals(0x3E03D1, ColourRule.hudRgb(PortalChannel.COOP_A, GunRule.Single.NONE, true, "Steve"));
		assertEquals(0xB381C4, ColourRule.hudRgb(PortalChannel.SELF, GunRule.Single.NONE, false, "Steve"));
		assertEquals(0x4C7E3B, ColourRule.hudRgb(PortalChannel.SELF, GunRule.Single.NONE, true, "Steve"));
	}

	@ParameterizedTest
	@CsvSource({
		"0x0582FF, 1.7, 0x046ED8",
		"0x0582FF, 1.8, 0x0475E5",
		"0xFFB006, 1.7, 0xD89505",
		"0xFFB006, 1.8, 0xE59E05",
		"0x65B7FF, 1.8, 0x5AA4E5",
		"0xF9BB54, 1.8, 0xE0A84B",
		"0xFFFFFF, 1.7, 0xD8D8D8",
		"0x000000, 1.8, 0x000000",
	})
	void theTint(String rgb, float gain, String expected) {
		assertEquals(Integer.decode(expected), ColourRule.tint(Integer.decode(rgb), gain));
	}

	@Test
	void theTintIsCappedAt255() {
		assertEquals(0xFFFFFF, ColourRule.tint(0xFFFFFF, 3.0F));
		assertEquals(0xFF0000, ColourRule.tint(0xFF0000, 2.5F));
	}
}
