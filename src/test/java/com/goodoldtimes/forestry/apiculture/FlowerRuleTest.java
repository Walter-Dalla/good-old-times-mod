package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.goodoldtimes.forestry.apiculture.BreedingRuleTest.ScriptedRolls;
import com.goodoldtimes.forestry.apiculture.FlowerRule.Growth;
import com.goodoldtimes.forestry.apiculture.FlowerRule.Provider;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FlowerRuleTest {
	private static List<List<Integer>> scan(int... territory) {
		List<List<Integer>> spots = new ArrayList<>();
		for (int[] spot : FlowerRule.scan(territory)) {
			spots.add(List.of(spot[0], spot[1], spot[2]));
		}
		return spots;
	}

	@Test
	void theScanOfASmallArea() {
		List<List<Integer>> spots = scan(3, 2, 3);
		assertEquals(3 * 2 * 3 - 1, spots.size());
		// z first, then x, then y
		assertEquals(List.of(List.of(-1, -1, 0), List.of(-1, -1, 1), List.of(0, -1, -1)), spots.subList(0, 3));
		assertEquals(List.of(-1, 0, -1), spots.get(8));
		assertEquals(List.of(1, 0, 1), spots.getLast());
		assertFalse(spots.contains(List.of(-1, -1, -1)), "the corner it starts from");
	}

	@Test
	void theScanOfTheDefaultTerritory() {
		List<List<Integer>> spots = scan(Genome.template("forest").territory());
		assertEquals(9 * 3 * 9 - 1, spots.size());
		assertEquals(spots.size(), Set.copyOf(spots).size());
		assertEquals(List.of(-4, -1, -3), spots.getFirst());
		assertEquals(List.of(4, 1, 4), spots.getLast());
		assertFalse(spots.contains(List.of(-4, -1, -4)), "the corner it starts from");
	}

	@Test
	void aRandomSpotIsAnywhereInTheAreaTheCornerIncluded() {
		int[] territory = {9, 3, 9};
		ScriptedRolls rolls = new ScriptedRolls().numbers(0, 0, 0);
		assertArrayEquals(new int[] {-4, -1, -4}, FlowerRule.randomSpot(territory, rolls));
		// out of script: the highest numbers
		assertArrayEquals(new int[] {4, 1, 4}, FlowerRule.randomSpot(territory, rolls));
		assertEquals(List.of(9, 3, 9, 9, 3, 9), rolls.bounds());
	}

	@Test
	void theAgesOfWartAndWheat() {
		assertEquals(List.of(2, 2, 3, -1), IntStream.rangeClosed(0, 3).mapToObj(FlowerRule::grownWart).toList());
		assertEquals(List.of(2, 3, 4, 5, 6, 7, 7, -1), IntStream.rangeClosed(0, 7).mapToObj(FlowerRule::grownWheat).toList());
	}

	@Test
	void eachFlowerAlleleHasItsProvider() {
		Set<String> alleles = BeeTables.ALLELES.keySet().stream().filter(id -> id.startsWith("flowers_")).collect(Collectors.toSet());
		assertEquals(alleles, FlowerRule.PROVIDERS.keySet());
		assertEquals(8, alleles.size());
		Set<String> tags = new HashSet<>();
		FlowerRule.PROVIDERS.forEach((id, provider) -> {
			assertEquals(id, provider.id());
			tags.add(provider.acceptTag());
		});
		assertEquals(8, tags.size());
		assertEquals(new Provider("flowers_snow", "good-old-times:bee_flowers/snow", Growth.PLANT_FLOWER), FlowerRule.PROVIDERS.get("flowers_snow"));
	}

	/** The kind of an allele, as the tables have it, tells how its flowers grow. */
	@Test
	void theGrowthOfEachKind() {
		for (Provider provider : FlowerRule.PROVIDERS.values()) {
			Growth expected = switch ((String) BeeTables.ALLELES.get(provider.id()).value()) {
				case "vanilla" -> Growth.PLANT_FLOWER;
				case "netherwart" -> Growth.ADVANCE_NETHER_WART;
				case "wheat" -> Growth.ADVANCE_WHEAT;
				default -> Growth.NOTHING;
			};
			assertEquals(expected, provider.growth(), provider.id());
		}
	}
}
