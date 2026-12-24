package com.goodoldtimes.ee2.stone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ee2.stone.StoneAreaRule.Face;

/** The areas of the Philosopher's Stone, counted and written out by hand from the original's loops. */
class StoneAreaRuleTest {
	static Stream<Arguments> everyUse() {
		return Stream.of(Face.values()).flatMap(face -> Stream.of(0, 1, 2).flatMap(mode -> Stream.of(0, 1, 2, 3, 4)
				.map(charge -> Arguments.of(face, mode, charge))));
	}

	@ParameterizedTest
	@MethodSource("everyUse")
	void theCountIsTheFormulaOfTheMode(Face face, int mode, int charge) {
		int wide = 2 * charge + 1;
		int expected = switch (mode) {
			case StoneAreaRule.CUBE -> wide * wide * wide;
			case StoneAreaRule.LINE -> 9 * (charge * charge + 1);
			default -> wide * wide;
		};
		List<String> blocks = blocks(face, mode, charge);
		assertEquals(expected, blocks.size());
		assertEquals(expected, new HashSet<>(blocks).size(), "an offset repeats");
		assertTrue(blocks.contains("0 0 0"), "the clicked block is left out");
	}

	@Test
	void aCubeFromAboveGoesDown() {
		assertEquals(List.of(
				"-1 -2 -1", "-1 -2 0", "-1 -2 1", "-1 -1 -1", "-1 -1 0", "-1 -1 1", "-1 0 -1", "-1 0 0", "-1 0 1",
				"0 -2 -1", "0 -2 0", "0 -2 1", "0 -1 -1", "0 -1 0", "0 -1 1", "0 0 -1", "0 0 0", "0 0 1",
				"1 -2 -1", "1 -2 0", "1 -2 1", "1 -1 -1", "1 -1 0", "1 -1 1", "1 0 -1", "1 0 0", "1 0 1"),
				blocks(Face.UP, StoneAreaRule.CUBE, 1));
	}

	@Test
	void aLineFromTheNorthGoesSouth() {
		assertEquals(List.of(
				"-1 -1 0", "-1 -1 1", "-1 -1 2", "-1 -1 3", "-1 -1 4",
				"-1 0 0", "-1 0 1", "-1 0 2", "-1 0 3", "-1 0 4",
				"-1 1 0", "-1 1 1", "-1 1 2", "-1 1 3", "-1 1 4",
				"0 -1 0", "0 -1 1", "0 -1 2", "0 -1 3", "0 -1 4",
				"0 0 0", "0 0 1", "0 0 2", "0 0 3", "0 0 4",
				"0 1 0", "0 1 1", "0 1 2", "0 1 3", "0 1 4",
				"1 -1 0", "1 -1 1", "1 -1 2", "1 -1 3", "1 -1 4",
				"1 0 0", "1 0 1", "1 0 2", "1 0 3", "1 0 4",
				"1 1 0", "1 1 1", "1 1 2", "1 1 3", "1 1 4"),
				blocks(Face.NORTH, StoneAreaRule.LINE, 2));
	}

	@Test
	void aPanelLiesInTheClickedFace() {
		assertEquals(List.of("0 -1 -1", "0 -1 0", "0 -1 1", "0 0 -1", "0 0 0", "0 0 1", "0 1 -1", "0 1 0", "0 1 1"),
				blocks(Face.EAST, StoneAreaRule.PANEL, 1));
	}

	@Test
	void onlyTheTopOfASnowLayerCountsForTheBlockBelow() {
		for (Face face : Face.values()) {
			assertEquals(face == Face.UP, StoneAreaRule.clicksBelow("minecraft:snow", face), face.name());
			assertFalse(StoneAreaRule.clicksBelow("minecraft:snow_block", face), face.name());
		}
	}

	@Test
	void theToggleGoesRoundTheThreeModes() {
		assertEquals(StoneAreaRule.LINE, StoneAreaRule.nextMode(StoneAreaRule.CUBE));
		assertEquals(StoneAreaRule.PANEL, StoneAreaRule.nextMode(StoneAreaRule.LINE));
		assertEquals(StoneAreaRule.CUBE, StoneAreaRule.nextMode(StoneAreaRule.PANEL));
	}

	@Test
	void anUnknownModeIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> StoneAreaRule.offsets(Face.UP, 3, 0));
	}

	private static List<String> blocks(Face face, int mode, int charge) {
		return StoneAreaRule.offsets(face, mode, charge).stream()
				.map(offset -> String.join(" ", Arrays.stream(offset).mapToObj(Integer::toString).toList())).toList();
	}
}
