package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.apiculture.BeeTables.Allele;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Block;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Requirement;
import com.goodoldtimes.forestry.apiculture.BeeTables.Effect;
import com.goodoldtimes.forestry.apiculture.BeeTables.HiveDrop;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class BeeTablesTest {
	private static final List<String> GENES = List.of("speed", "lifespan", "fertility", "temperature_tolerance", "nocturnal",
			"humidity_tolerance", "tolerant_flyer", "cave_dwelling", "flower_provider", "flowering", "territory", "effect");

	private static final Set<String> ITEMS = Set.of("good-old-times:honey_comb", "good-old-times:cocoa_comb",
			"good-old-times:simmering_comb", "good-old-times:stringy_comb", "good-old-times:frozen_comb", "good-old-times:dripping_comb",
			"good-old-times:silky_comb", "good-old-times:parched_comb", "good-old-times:mysterious_comb", "good-old-times:irradiated_comb",
			"good-old-times:powdery_comb", "good-old-times:reddened_comb", "good-old-times:darkened_comb", "good-old-times:omega_comb",
			"good-old-times:wheaten_comb", "good-old-times:ash", "good-old-times:pollen", "good-old-times:royal_jelly", "minecraft:egg",
			"minecraft:glowstone_dust", "minecraft:sugar");

	private static Set<String> species(Predicate<Species> filter) {
		return BeeTables.SPECIES.values().stream().filter(filter).map(Species::id).collect(Collectors.toSet());
	}

	private static Set<String> mutations(Predicate<Mutation> filter) {
		return BeeTables.MUTATIONS.stream().filter(filter).map(Mutation::id).collect(Collectors.toSet());
	}

	@Test
	void everySpeciesWithItsMarks() {
		assertEquals(32, BeeTables.SPECIES.size());
		assertEquals(Set.of("forest", "meadows", "common", "cultivated", "majestic", "unweary", "valiant", "fiendish", "frugal", "exotic"),
				species(Species::dominant));
		assertEquals(Set.of("forest", "meadows", "modest", "tropical", "wintry"), species(species -> !species.secret()));
		assertEquals(27, species(Species::secret).size());
		assertEquals(25, species(Species::counted).size());
		assertEquals(Set.of("vindictive", "vengeful", "avenging", "darkened", "reddened", "omega", "leporine"),
				species(species -> !species.counted()));
		assertEquals(Set.of("imperial", "industrious", "steadfast", "heroic", "demonic", "austere", "edenic", "ended", "avenging", "leporine"),
				species(Species::glint));
	}

	@Test
	void theIdOfARowIsItsKey() {
		BeeTables.SPECIES.forEach((id, species) -> assertEquals(id, species.id()));
		BeeTables.ALLELES.forEach((id, allele) -> assertEquals(id, allele.id()));
		assertEquals(45, mutations(mutation -> true).size());
	}

	@Test
	void everyAlleleWithItsDominance() {
		assertEquals(66, BeeTables.ALLELES.size());
		Set<String> dominant = BeeTables.ALLELES.values().stream().filter(Allele::dominant).map(Allele::id).collect(Collectors.toSet());
		assertEquals(24, dominant.size());
		assertEquals(Set.of("speed_slowest", "speed_slower", "speed_slow", "speed_fast", "lifespan_shorter", "lifespan_short",
				"lifespan_shortened", "lifespan_elongated", "fertility_low", "fertility_normal", "tolerance_both_1", "tolerance_up_1",
				"tolerance_down_1", "flowers_vanilla", "flowers_snow", "flowers_wheat", "flowering_slowest", "flowering_maximum",
				"effect_none", "effect_aggressive", "effect_misanthrope", "effect_radioactive", "effect_creeper", "effect_festive_easter"),
				dominant);
	}

	@Test
	void bothBooleansAreRecessive() {
		assertEquals(new Allele("bool_true", false, true), BeeTables.ALLELES.get("bool_true"));
		assertEquals(new Allele("bool_false", false, false), BeeTables.ALLELES.get("bool_false"));
	}

	@Test
	void anAlleleOfEachKind() {
		assertEquals(0.3F, BeeTables.ALLELES.get("speed_slowest").value());
		assertEquals(35, BeeTables.ALLELES.get("lifespan_shortened").value());
		assertEquals(4, BeeTables.ALLELES.get("fertility_maximum").value());
		assertEquals(99, BeeTables.ALLELES.get("flowering_maximum").value());
		assertEquals(new BeeTables.Tolerance(BeeTables.Direction.DOWN, 2), BeeTables.ALLELES.get("tolerance_down_2").value());
		assertEquals(new BeeTables.Tolerance(BeeTables.Direction.NONE, 0), BeeTables.ALLELES.get("tolerance_none").value());
		assertEquals(new BeeTables.Territory(15, 9, 15), BeeTables.ALLELES.get("territory_largest").value());
		assertEquals("netherwart", BeeTables.ALLELES.get("flowers_nether").value());
	}

	@Test
	void everyEffectWithItsIntervalAndPairing() {
		Map<String, Object> effects = BeeTables.ALLELES.values().stream().filter(allele -> allele.id().startsWith("effect_"))
				.collect(Collectors.toMap(Allele::id, Allele::value));
		assertEquals(Map.ofEntries(
				Map.entry("effect_none", new Effect("none", 0, false)),
				Map.entry("effect_aggressive", new Effect("aggressive", 40, false)),
				Map.entry("effect_heroic", new Effect("heroic", 40, false)),
				Map.entry("effect_beatific", new Effect("beatific", 200, false)),
				Map.entry("effect_miasmic", new Effect("miasmic", 50, false)),
				Map.entry("effect_misanthrope", new Effect("misanthrope", 20, false)),
				Map.entry("effect_glacial", new Effect("glacial", 200, false)),
				Map.entry("effect_radioactive", new Effect("radioactive", 40, true)),
				Map.entry("effect_creeper", new Effect("creeper", 20, true)),
				Map.entry("effect_ignition", new Effect("ignition", 20, true)),
				Map.entry("effect_exploration", new Effect("exploration", 40, false)),
				Map.entry("effect_festive_easter", new Effect("none", 0, false))), effects);
	}

	@Test
	void fortyFiveMutationsOfWhichThirtySevenCanHappen() {
		assertEquals(45, BeeTables.MUTATIONS.size());
		assertEquals(37, mutations(Mutation::registered).size());
		assertEquals(Set.of("vindictive_a", "vindictive_b", "vindictive_c", "vindictive_d", "vindictive_e", "darkened_a", "reddened_a", "omega_a"),
				mutations(mutation -> !mutation.registered()));
		assertEquals(Set.of("leporine_a", "vengeful_a", "vindictive_a", "vindictive_b", "vindictive_c", "vindictive_d", "vindictive_e"),
				mutations(Mutation::secret));
	}

	@Test
	void theMutationsOfOneBiome() {
		Map<String, List<String>> biomes = BeeTables.MUTATIONS.stream().filter(mutation -> !mutation.biomes().isEmpty())
				.collect(Collectors.toMap(Mutation::id, Mutation::biomes));
		List<String> hell = List.of("hell");
		List<String> desert = List.of("desert", "desert_hills");
		Map<String, List<String>> expected = new HashMap<>(Map.of("heroic_a", List.of("forest", "forest_hills"),
				"rural_a", List.of("plains"), "omega_a", List.of("hell", "desert"),
				"frugal_a", desert, "frugal_b", desert, "austere_a", desert));
		for (String id : List.of("sinister_a", "sinister_b", "fiendish_a", "fiendish_b", "fiendish_c", "demonic_a")) {
			expected.put(id, hell);
		}
		assertEquals(12, biomes.size());
		assertEquals(expected, biomes);
		biomes.values().forEach(names -> assertTrue(BeeTables.CLIMATE.keySet().containsAll(names), names.toString()));
	}

	@Test
	void onlyTheLeporineHasADate() {
		assertEquals(Set.of("leporine_a"), mutations(mutation -> mutation.fromToDayMonth().length > 0));
		Mutation leporine = BeeTables.MUTATIONS.stream().filter(mutation -> mutation.id().equals("leporine_a")).findFirst().orElseThrow();
		assertArrayEquals(new int[] {6, 4, 15, 4}, leporine.fromToDayMonth());
		assertTrue(leporine.registered());
	}

	@Test
	void whatTheThreeBeesOfEquivalentExchangeAskFor() {
		Ee2Block dark = new Ee2Block("ee_stone", 8);
		Ee2Block red = new Ee2Block("ee_stone", 9);
		assertEquals(Map.of("darkened_a", new Ee2Requirement(139264, dark, 2, 11141120),
				"reddened_a", new Ee2Requirement(466944, red, 3, 37355520),
				"omega_a", new Ee2Requirement(933888, red, 3, 74711040)),
				BeeTables.MUTATIONS.stream().filter(mutation -> mutation.ee2() != null).collect(Collectors.toMap(Mutation::id, Mutation::ee2)));
		assertEquals(Map.of("darkened", dark, "reddened", red, "omega", red),
				BeeTables.SPECIES.values().stream().filter(species -> species.jubilanceBlock() != null)
						.collect(Collectors.toMap(Species::id, Species::jubilanceBlock)));
		assertEquals(Set.of("darkened", "reddened", "omega"), species(species -> species.jubilance().equals("block_below")));
		assertEquals(29, species(species -> species.jubilance().equals("default")).size());
	}

	@Test
	void fourPairsOfParentsHaveTwoResults() {
		Map<Set<String>, Map<String, Integer>> results = new HashMap<>();
		for (Mutation mutation : BeeTables.MUTATIONS) {
			if (mutation.registered() || mutation.ee2() != null) {
				results.computeIfAbsent(Set.of(mutation.a(), mutation.b()), pair -> new TreeMap<>()).put(mutation.result(), mutation.chance());
			}
		}
		results.values().removeIf(result -> result.size() < 2);
		assertEquals(Map.of(Set.of("forest", "meadows"), Map.of("common", 15, "leporine", 10),
				Set.of("modest", "wintry"), Map.of("common", 15, "darkened", 100),
				Set.of("common", "cultivated"), Map.of("noble", 8, "diligent", 8),
				Set.of("modest", "sinister"), Map.of("fiendish", 25, "frugal", 8)), results);
	}

	@Test
	void sixHives() {
		HiveDrop valiant = new HiveDrop("valiant", 4, Map.of());
		assertEquals(Map.of(
				"forest", List.of(new HiveDrop("forest", 80, Map.of()), new HiveDrop("forest", 8, Map.of("tolerant_flyer", "bool_true")), valiant),
				"meadows", List.of(new HiveDrop("meadows", 80, Map.of()), valiant),
				"desert", List.of(new HiveDrop("modest", 80, Map.of()), valiant),
				"jungle", List.of(new HiveDrop("tropical", 80, Map.of()), valiant),
				"end", List.of(new HiveDrop("ended", 90, Map.of())),
				"snow", List.of(new HiveDrop("wintry", 80, Map.of()), valiant)), BeeTables.HIVES);
	}

	@Test
	void theTwentyThreeBiomes() {
		assertEquals(23, BeeTables.CLIMATE.size());
		Map<String, Set<String>> byClimate = new HashMap<>();
		BeeTables.CLIMATE.forEach((biome, climate) -> byClimate
				.computeIfAbsent(climate.temperature() + " " + climate.humidity(), key -> new HashSet<>()).add(biome));
		assertEquals(Map.of("icy normal", Set.of("ice_plains", "ice_mountains", "frozen_river", "frozen_ocean"),
				"cold normal", Set.of("taiga", "taiga_hills", "the_end"),
				"normal normal", Set.of("plains", "ocean", "beach", "extreme_hills", "extreme_hills_edge", "forest", "forest_hills", "swampland",
						"river", "mushroom_island", "mushroom_island_shore"),
				"warm damp", Set.of("jungle", "jungle_hills"),
				"hot arid", Set.of("desert", "desert_hills"),
				"hellish arid", Set.of("hell")), byClimate);
	}

	@Test
	void everyNameResolves() {
		for (Species species : BeeTables.SPECIES.values()) {
			assertEquals(GENES, List.copyOf(species.template().keySet()), species.id());
			assertTrue(BeeTables.ALLELES.keySet().containsAll(species.template().values()), species.id());
			for (Product product : species.products()) {
				assertTrue(ITEMS.contains(product.item()), product.item());
			}
			for (Product product : species.specialties()) {
				assertTrue(ITEMS.contains(product.item()), product.item());
			}
		}
		for (Mutation mutation : BeeTables.MUTATIONS) {
			assertTrue(BeeTables.SPECIES.keySet().containsAll(Arrays.asList(mutation.a(), mutation.b(), mutation.result())), mutation.id());
		}
	}

	/** What breeding reaches from the bees of the hives and the steadfast one of the dungeons. */
	private static Set<String> reachable(Predicate<Mutation> usable) {
		Set<String> reached = new HashSet<>(Set.of("steadfast"));
		BeeTables.HIVES.values().forEach(drops -> drops.forEach(drop -> reached.add(drop.species())));
		boolean grew = true;
		while (grew) {
			grew = false;
			for (Mutation mutation : BeeTables.MUTATIONS) {
				if (usable.test(mutation) && reached.contains(mutation.a()) && reached.contains(mutation.b())) {
					grew |= reached.add(mutation.result());
				}
			}
		}
		return reached;
	}

	@Test
	void twentyFiveSpeciesAreReachableOnAnyDay() {
		assertEquals(species(Species::counted), reachable(mutation -> mutation.registered() && mutation.fromToDayMonth().length == 0));
	}

	@Test
	void twentySixSpeciesAreReachableWithTheDateOfTheLeporine() {
		Set<String> expected = species(Species::counted);
		expected.add("leporine");
		assertEquals(26, expected.size());
		assertEquals(expected, reachable(Mutation::registered));
	}

	@Test
	void twentyNineSpeciesWereReachableInTheOriginalWithTheDateAndEquivalentExchange() {
		Set<String> expected = new HashSet<>(BeeTables.SPECIES.keySet());
		expected.removeAll(Set.of("vindictive", "vengeful", "avenging"));
		assertEquals(29, expected.size());
		assertEquals(expected, reachable(mutation -> mutation.registered() || mutation.ee2() != null));
	}
}
