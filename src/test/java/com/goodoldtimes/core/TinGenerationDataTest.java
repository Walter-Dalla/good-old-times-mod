package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the tin generation written by {@code runDatagen} as plain JSON (core-foundation-5): the
 * two ore features, their placement and the biome modifier. No game class is loaded.
 */
class TinGenerationDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");

	private static JsonObject read(String file) throws IOException {
		Path path = DATA.resolve(file);
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@ParameterizedTest
	@CsvSource({"ore_tin, 6", "ore_tin_large, 8"})
	void featureIsATinVeinInStoneOnly(String id, int size) throws IOException {
		JsonObject json = read("worldgen/feature/" + id + ".json");
		assertEquals("minecraft:ore", json.get("type").getAsString());
		assertEquals(size, json.get("size").getAsInt());
		assertEquals(0.0F, json.get("discard_chance_on_air_exposure").getAsFloat());
		JsonArray targets = json.getAsJsonArray("targets");
		assertEquals(1, targets.size());
		JsonObject target = targets.get(0).getAsJsonObject();
		assertEquals("good-old-times:tin_ore", target.get("state").getAsString());
		JsonObject rule = target.getAsJsonObject("target");
		assertEquals("minecraft:tag_match", rule.get("predicate_type").getAsString());
		assertEquals("minecraft:stone_ore_replaceables", rule.get("tag").getAsString());
	}

	@Test
	void industrialCraftPassIsANormalCountBelowForty() throws IOException {
		List<JsonObject> placement = placement("ore_tin");
		JsonObject count = placement.get(0).getAsJsonObject("count");
		assertEquals("minecraft:clamped_normal", count.get("type").getAsString());
		assertEquals(25.5F, count.get("mean").getAsFloat());
		assertEquals(5.0F, count.get("deviation").getAsFloat());
		assertEquals(0, count.get("min_inclusive").getAsInt());
		assertEquals(256, count.get("max_inclusive").getAsInt());
		assertHeight(placement.get(2), 0, 39);
	}

	@Test
	void redPowerPassIsTenVeinsFromFourToFiftyOne() throws IOException {
		List<JsonObject> placement = placement("ore_tin_large");
		assertEquals(10, placement.get(0).get("count").getAsInt());
		assertHeight(placement.get(2), 4, 51);
	}

	@Test
	void biomeModifierAddsBothPassesToTheOverworld() throws IOException {
		JsonObject json = read("fabric/biome_modifier/add_tin_ore.json");
		assertEquals("fabric:add_features", json.get("type").getAsString());
		assertEquals("#minecraft:is_overworld", json.get("biomes").getAsString());
		List<String> features = json.getAsJsonArray("features").asList().stream().map(JsonElement::getAsString).sorted().toList();
		assertEquals(List.of("good-old-times:ore_tin", "good-old-times:ore_tin_large"), features);
		assertEquals("underground_ores", json.get("step").getAsString());
	}

	/** The placement list: count, in_square, height_range, biome, in this order. */
	private static List<JsonObject> placement(String id) throws IOException {
		JsonObject json = read("worldgen/placed_feature/" + id + ".json");
		assertEquals("good-old-times:" + id, json.get("feature").getAsString());
		List<JsonObject> placement = json.getAsJsonArray("placement").asList().stream().map(JsonElement::getAsJsonObject).toList();
		assertEquals(List.of("minecraft:count", "minecraft:in_square", "minecraft:height_range", "minecraft:biome"),
				placement.stream().map(modifier -> modifier.get("type").getAsString()).toList());
		return placement;
	}

	private static void assertHeight(JsonObject heightRange, int min, int max) {
		JsonObject height = heightRange.getAsJsonObject("height");
		assertEquals("minecraft:uniform", height.get("type").getAsString());
		assertEquals(min, height.getAsJsonObject("min_inclusive").get("absolute").getAsInt());
		assertEquals(max, height.getAsJsonObject("max_inclusive").get("absolute").getAsInt());
	}
}
