package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the rubber tree generation written by {@code runDatagen} as plain JSON
 * (ic2-machines-18, form of {@code TinGenerationDataTest}): the feature, each placed feature's
 * rarity and weighted count against the table of {@code industrialcraft-2-recursos.md}, and each
 * biome modifier's tag and step. No game class is loaded.
 */
class Ic2RubberTreeGenerationDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");

	private static JsonObject read(String file) throws IOException {
		Path path = DATA.resolve(file);
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void featureIsTheRubberTreeType() throws IOException {
		JsonObject json = read("worldgen/feature/rubber_tree.json");
		assertEquals("good-old-times:rubber_tree", json.get("type").getAsString());
		assertEquals(1, json.size(), "the tree has no settings");
	}

	/** The doc's table: placed feature, rarity, then the weights of each tree count ("n:weight"). */
	@ParameterizedTest
	@CsvSource(delimiter = ';', value = {
		"rubber_tree_taiga; 50; 1:1 2:2",
		"rubber_tree_forest; 10; 0:10 1:1 2:2 3:3 4:4 5:5",
		"rubber_tree_swamp; 5; 0:5 5:5 6:6 7:7 8:8 9:9 10:10 11:11 12:12 13:13 14:14"})
	void placedFeatureHasTheRarityAndCountOfTheTable(String id, int rarity, String weights) throws IOException {
		JsonObject json = read("worldgen/placed_feature/" + id + ".json");
		assertEquals("good-old-times:rubber_tree", json.get("feature").getAsString());
		List<JsonObject> placement = json.getAsJsonArray("placement").asList().stream().map(JsonElement::getAsJsonObject).toList();
		assertEquals(List.of("minecraft:rarity_filter", "minecraft:count", "minecraft:in_square", "minecraft:heightmap", "minecraft:biome"),
				placement.stream().map(modifier -> modifier.get("type").getAsString()).toList());
		assertEquals(rarity, placement.get(0).get("chance").getAsInt());
		JsonObject count = placement.get(1).getAsJsonObject("count");
		assertEquals("minecraft:weighted_list", count.get("type").getAsString());
		Map<Integer, Integer> actual = new TreeMap<>();
		for (JsonElement entry : count.getAsJsonArray("distribution")) {
			JsonObject pair = entry.getAsJsonObject();
			actual.put(pair.get("data").getAsInt(), pair.get("weight").getAsInt());
		}
		Map<Integer, Integer> expected = new TreeMap<>();
		for (String pair : weights.split(" ")) {
			String[] parts = pair.split(":");
			expected.put(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
		}
		assertEquals(expected, actual);
		assertEquals("WORLD_SURFACE", placement.get(3).get("heightmap").getAsString());
	}

	/**
	 * The chance of a chunk trying exactly n trees is 1.2.5's: P(n) x 2n / 100, with n uniform over
	 * the group's range; so the average trees per chunk is the table's.
	 */
	@ParameterizedTest
	@CsvSource({"rubber_tree_taiga, 0, 2", "rubber_tree_forest, 1, 5", "rubber_tree_swamp, 5, 14"})
	void eachTreeCountIsAsLikelyAsIn125(String id, int low, int high) throws IOException {
		List<JsonObject> placement = read("worldgen/placed_feature/" + id + ".json").getAsJsonArray("placement").asList().stream()
				.map(JsonElement::getAsJsonObject).toList();
		int rarity = placement.get(0).get("chance").getAsInt();
		Map<Integer, Integer> weights = new TreeMap<>();
		int total = 0;
		for (JsonElement entry : placement.get(1).getAsJsonObject("count").getAsJsonArray("distribution")) {
			JsonObject pair = entry.getAsJsonObject();
			weights.put(pair.get("data").getAsInt(), pair.get("weight").getAsInt());
			total += pair.get("weight").getAsInt();
		}
		for (int n = 1; n <= high; n++) {
			double original = n < low ? 0.0 : 1.0 / (high - low + 1) * 2 * n / 100.0;
			double here = (double) weights.getOrDefault(n, 0) / total / rarity;
			assertEquals(original, here, 1.0E-12, id + " n=" + n);
		}
	}

	@ParameterizedTest
	@CsvSource({
		"add_rubber_tree_taiga, #minecraft:is_taiga, rubber_tree_taiga",
		"add_rubber_tree_forest, #minecraft:is_forest, rubber_tree_forest",
		"add_rubber_tree_jungle, #minecraft:is_jungle, rubber_tree_forest",
		"add_rubber_tree_swamp, #c:is_swamp, rubber_tree_swamp"})
	void biomeModifierAddsTheGroupAmongTheVegetation(String id, String biomes, String placed) throws IOException {
		JsonObject json = read("fabric/biome_modifier/" + id + ".json");
		assertEquals("fabric:add_features", json.get("type").getAsString());
		assertEquals(biomes, json.get("biomes").getAsString());
		JsonElement features = json.get("features");
		List<String> ids = features.isJsonArray() ? features.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()
				: List.of(features.getAsString());
		assertEquals(List.of("good-old-times:" + placed), ids);
		assertEquals("vegetal_decoration", json.get("step").getAsString());
	}
}
