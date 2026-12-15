package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Which pipes join, against the "Conexões" section of the behaviour doc. */
class PipeConnectionsTest {
	@Test
	void everyPairIsSymmetric() {
		for (PipeKind a : PipeKind.values()) {
			for (PipeKind b : PipeKind.values()) {
				assertEquals(PipeConnections.joins(a, b), PipeConnections.joins(b, a), a + " / " + b);
			}
		}
	}

	@Test
	void differentTransportsNeverJoin() {
		for (PipeKind a : PipeKind.values()) {
			for (PipeKind b : PipeKind.values()) {
				if (a.transport() != b.transport()) {
					assertFalse(PipeConnections.joins(a, b), a + " / " + b);
				}
			}
		}
	}

	@ParameterizedTest
	@CsvSource({
		"WOODEN_TRANSPORT_PIPE, WOODEN_TRANSPORT_PIPE",
		"WOODEN_WATERPROOF_PIPE, WOODEN_WATERPROOF_PIPE",
		"WOODEN_CONDUCTIVE_PIPE, WOODEN_CONDUCTIVE_PIPE",
		"STONE_TRANSPORT_PIPE, COBBLESTONE_TRANSPORT_PIPE",
		"STONE_WATERPROOF_PIPE, COBBLESTONE_WATERPROOF_PIPE",
		"OBSIDIAN_TRANSPORT_PIPE, OBSIDIAN_TRANSPORT_PIPE",
		"OBSIDIAN_TRANSPORT_PIPE, STRIPES_TRANSPORT_PIPE",
		"STRIPES_TRANSPORT_PIPE, STRIPES_TRANSPORT_PIPE",
		"GOLDEN_TRANSPORT_PIPE, GOLDEN_TRANSPORT_PIPE"})
	void refusals(PipeKind a, PipeKind b) {
		assertFalse(PipeConnections.joins(a, b));
	}

	@ParameterizedTest
	@CsvSource({
		"WOODEN_TRANSPORT_PIPE, COBBLESTONE_TRANSPORT_PIPE",
		"STONE_TRANSPORT_PIPE, STONE_TRANSPORT_PIPE",
		"COBBLESTONE_TRANSPORT_PIPE, COBBLESTONE_TRANSPORT_PIPE",
		"GOLDEN_TRANSPORT_PIPE, IRON_TRANSPORT_PIPE",
		"DIAMOND_TRANSPORT_PIPE, OBSIDIAN_TRANSPORT_PIPE",
		"WOODEN_WATERPROOF_PIPE, IRON_WATERPROOF_PIPE",
		"GOLDEN_WATERPROOF_PIPE, GOLDEN_WATERPROOF_PIPE",
		"WOODEN_CONDUCTIVE_PIPE, STONE_CONDUCTIVE_PIPE",
		"GOLDEN_CONDUCTIVE_PIPE, GOLDEN_CONDUCTIVE_PIPE",
		"COBBLESTONE_STRUCTURE_PIPE, COBBLESTONE_STRUCTURE_PIPE"})
	void acceptedPairs(PipeKind a, PipeKind b) {
		assertTrue(PipeConnections.joins(a, b));
	}

	@ParameterizedTest
	@CsvSource({
		"WOODEN_TRANSPORT_PIPE, true",
		"COBBLESTONE_TRANSPORT_PIPE, true",
		"STONE_TRANSPORT_PIPE, true",
		"IRON_TRANSPORT_PIPE, true",
		"GOLDEN_TRANSPORT_PIPE, true",
		"DIAMOND_TRANSPORT_PIPE, true",
		"OBSIDIAN_TRANSPORT_PIPE, true",
		"STRIPES_TRANSPORT_PIPE, true",
		"WOODEN_WATERPROOF_PIPE, false",
		"COBBLESTONE_WATERPROOF_PIPE, false",
		"STONE_WATERPROOF_PIPE, false",
		"IRON_WATERPROOF_PIPE, false",
		"GOLDEN_WATERPROOF_PIPE, false",
		"WOODEN_CONDUCTIVE_PIPE, false",
		"STONE_CONDUCTIVE_PIPE, false",
		"GOLDEN_CONDUCTIVE_PIPE, false",
		"COBBLESTONE_STRUCTURE_PIPE, false",
		"LOGISTICS_PIPE, true"})
	void logisticsPipeJoinsEveryItemPipeAndNoOther(PipeKind other, boolean joined) {
		assertEquals(joined, PipeConnections.joins(PipeKind.LOGISTICS_PIPE, other));
		assertEquals(joined, PipeConnections.joins(other, PipeKind.LOGISTICS_PIPE));
	}
}
