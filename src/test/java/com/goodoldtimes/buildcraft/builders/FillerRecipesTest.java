package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/** The grid reading the filler and its screen share: each slot classified, then the recipes. */
class FillerRecipesTest {
	/** Slots as characters: space empty, b brick block, g glass, anything else another item. */
	private static Optional<FillerPattern> select(String rows) {
		List<Character> slots = new ArrayList<>();
		for (char c : rows.toCharArray()) {
			slots.add(c);
		}
		return FillerRecipes.select(slots, c -> c == ' ', c -> c == 'b', c -> c == 'g');
	}

	@Test
	void eachRecipeGridSelectsItsPattern() {
		assertEquals(Optional.of(FillerPattern.FILL), select("bbbbbbbbb"));
		assertEquals(Optional.of(FillerPattern.FLATTEN), select("   gggbbb"));
		assertEquals(Optional.of(FillerPattern.REMOVE), select("ggggggggg"));
		assertEquals(Optional.of(FillerPattern.WALLS), select("bbbb bbbb"));
		assertEquals(Optional.of(FillerPattern.PYRAMID), select("    b bbb"));
		assertEquals(Optional.of(FillerPattern.STAIRS), select("  b bbbbb"));
	}

	@Test
	void aMirroredGridSelectsTheSamePattern() {
		assertEquals(Optional.of(FillerPattern.STAIRS), select("b  bb bbb"));
	}

	@Test
	void anyOtherItemSpoilsTheGrid() {
		assertEquals(Optional.empty(), select("bbbbxbbbb"));
		assertEquals(Optional.empty(), select("         "));
	}

	@Test
	void emptyIsTestedBeforeBricksAndBricksBeforeGlass() {
		List<Integer> slots = List.of(0, 0, 0, 0, 0, 0, 0, 0, 0);
		// Every slot passes all three tests: the first in order wins, so the grid reads empty.
		assertEquals(Optional.empty(), FillerRecipes.select(slots, s -> true, s -> true, s -> true));
		// Not empty, both brick and glass: brick wins, the fill grid.
		assertEquals(Optional.of(FillerPattern.FILL), FillerRecipes.select(slots, s -> false, s -> true, s -> true));
	}
}
