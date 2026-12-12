package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The voltage label of a packet, on both sides of each transformer range. */
class VoltageTierTest {
	@ParameterizedTest
	@CsvSource({
		"1, LOW", "32, LOW",
		"33, MEDIUM", "128, MEDIUM",
		"129, HIGH", "512, HIGH",
		"513, EXTREME", "2048, EXTREME"})
	void boundaryPackets(int packet, VoltageTier expected) {
		assertEquals(expected, VoltageTier.of(packet));
	}

	@ParameterizedTest
	@CsvSource({"LOW, low, 32", "MEDIUM, medium, 128", "HIGH, high, 512", "EXTREME, extreme, 2147483647"})
	void idsAndMaxPackets(VoltageTier tier, String id, int maxPacket) {
		assertEquals(id, tier.id());
		assertEquals(maxPacket, tier.maxPacket());
	}
}
