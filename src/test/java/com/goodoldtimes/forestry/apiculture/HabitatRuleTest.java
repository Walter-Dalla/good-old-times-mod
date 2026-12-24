package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.forestry.apiculture.HabitatRule.Icon;
import com.goodoldtimes.forestry.apiculture.HabitatRule.Place;

class HabitatRuleTest {
	private static final Place ORIGIN = new Place(100, -50);

	/** A search with every chunk loaded and nothing skipped. */
	private static Optional<Place> find(List<Place> accepted) {
		return HabitatRule.search(ORIGIN, accepted::contains, place -> false, place -> true);
	}

	/** The origin, then the eight directions ten blocks away in the original's order, then twenty blocks away. */
	@Test
	void visitsStepByStepInTheOriginalOrder() {
		List<Place> visited = new ArrayList<>();
		assertEquals(Optional.empty(), HabitatRule.search(ORIGIN, place -> {
			visited.add(place);
			return false;
		}, place -> false, place -> true));
		assertEquals(800, visited.size());
		assertTrue(visited.subList(0, 8).stream().allMatch(ORIGIN::equals));
		assertEquals(List.of(new Place(110, -50), new Place(110, -40), new Place(110, -60), new Place(90, -50), new Place(90, -40),
				new Place(90, -60), new Place(100, -40), new Place(100, -60), new Place(120, -50)), visited.subList(8, 17));
		assertEquals(new Place(100, -50 - 990), visited.getLast());
	}

	@Test
	void theNearestStepWins() {
		assertEquals(Optional.of(new Place(100, -60)), find(List.of(new Place(120, -50), new Place(100, -60))));
		assertEquals(Optional.of(ORIGIN), find(List.of(new Place(110, -50), ORIGIN)));
	}

	@Test
	void endsAtTheHundredthStep() {
		assertEquals(Optional.of(new Place(100 + 990, -50)), find(List.of(new Place(100 + 990, -50))));
		assertEquals(Optional.empty(), find(List.of(new Place(100 + 1000, -50))));
	}

	@Test
	void aSkippedPlaceIsPassedOver() {
		assertEquals(Optional.of(new Place(90, -50)),
				HabitatRule.search(ORIGIN, place -> !place.equals(ORIGIN), place -> place.x() > 100, place -> true));
	}

	/** Up to 240 blocks a place counts even in a chunk not loaded; from 250 on it does not. */
	@ParameterizedTest
	@CsvSource({"240, false, true", "250, false, false", "250, true, true"})
	void farPlacesCountOnlyWhenLoaded(int distance, boolean loaded, boolean found) {
		Place place = new Place(100 + distance, -50);
		assertEquals(found ? Optional.of(place) : Optional.empty(), HabitatRule.search(ORIGIN, place::equals, other -> false, other -> loaded));
	}

	@ParameterizedTest
	@CsvSource({"0, 18, 32, 0", "5, 118, 32, 80", "6, 18, 50, 96", "11, 118, 50, 176"})
	void iconsAreInTwoRows(int icon, int x, int y, int u) {
		assertEquals(new Icon(x, y, u, 0), HabitatRule.iconAt(icon));
	}

	@ParameterizedTest
	@CsvSource({"minecraft:ocean, 0", "minecraft:plains, 1", "minecraft:desert, 2", "minecraft:river, 3", "minecraft:jungle, 4", "minecraft:taiga, 5", "minecraft:windswept_hills, 6", "minecraft:swamp, 7", "minecraft:frozen_ocean, 8",
			"minecraft:mushroom_fields, 9", "minecraft:nether_wastes, 10", "minecraft:the_end, 11", "minecraft:deep_dark, -1", "minecraft:unheard_of, -1", "other:plains, -1", "plains, -1"})
	void biomesHaveTheIconOfTheOriginal(String biome, int icon) {
		assertEquals(icon, HabitatRule.icon(biome));
	}
}
