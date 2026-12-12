package com.goodoldtimes.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads what {@code runDatagen} wrote as plain JSON: the oil generation, the placed feature and the
 * biome modifier (bc-energy-7); the recipes of the gears and the wrench (bc-energy-8). No game
 * class is loaded.
 */
class BuildCraftDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");

	private static JsonObject read(String file) throws IOException {
		Path path = DATA.resolve(file);
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void oilDepositFeatureIsTheModsOwnType() throws IOException {
		assertEquals("good-old-times:oil_deposit", read("worldgen/feature/oil_deposit.json").get("type").getAsString());
	}

	/** No placement modifier: every chunk tries once at its corner, the feature rolls the chances. */
	@Test
	void oilDepositPlacedFeatureHasAnEmptyPlacement() throws IOException {
		JsonObject json = read("worldgen/placed_feature/oil_deposit.json");
		assertEquals("good-old-times:oil_deposit", json.get("feature").getAsString());
		assertTrue(json.getAsJsonArray("placement").isEmpty(), "placement: " + json.get("placement"));
	}

	@Test
	void oilDepositBiomeModifierAddsItToTheOverworldLast() throws IOException {
		JsonObject json = read("fabric/biome_modifier/add_oil_deposit.json");
		assertEquals("fabric:add_features", json.get("type").getAsString());
		assertEquals("#minecraft:is_overworld", json.get("biomes").getAsString());
		// a single placed feature is written as a plain string, several as a list
		JsonElement listed = json.get("features");
		List<String> features = listed.isJsonArray()
				? listed.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()
				: List.of(listed.getAsString());
		assertEquals(List.of("good-old-times:oil_deposit"), features);
		assertEquals("top_layer_modification", json.get("step").getAsString());
	}

	/** A shaped recipe's pattern rows and its key, item ids by symbol. */
	private static void assertShaped(String id, List<String> pattern, Map<String, String> key, String result) throws IOException {
		JsonObject json = read("recipe/" + id + ".json");
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), id);
		assertEquals(pattern, json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), id);
		JsonObject keys = json.getAsJsonObject("key");
		assertEquals(key.keySet(), keys.keySet(), id);
		key.forEach((symbol, item) -> assertEquals(item, keys.get(symbol).getAsString(), id + " key " + symbol));
		assertEquals(result, json.getAsJsonObject("result").get("id").getAsString(), id);
	}

	/** Each gear is made from the one before: sticks, then cobblestone, iron, gold and diamond around it. */
	@Test
	void gearRecipesChainFromSticksToDiamond() throws IOException {
		assertShaped("wooden_gear", List.of(" S ", "S S", " S "), Map.of("S", "minecraft:stick"), "good-old-times:wooden_gear");
		List<String> around = List.of(" I ", "IGI", " I ");
		assertShaped("stone_gear", around, Map.of("I", "minecraft:cobblestone", "G", "good-old-times:wooden_gear"),
				"good-old-times:stone_gear");
		assertShaped("iron_gear", around, Map.of("I", "minecraft:iron_ingot", "G", "good-old-times:stone_gear"),
				"good-old-times:iron_gear");
		assertShaped("gold_gear", around, Map.of("I", "minecraft:gold_ingot", "G", "good-old-times:iron_gear"),
				"good-old-times:gold_gear");
		assertShaped("diamond_gear", around, Map.of("I", "minecraft:diamond", "G", "good-old-times:gold_gear"),
				"good-old-times:diamond_gear");
	}

	@Test
	void wrenchRecipe() throws IOException {
		assertShaped("buildcraft_wrench", List.of("I I", " G ", " I "),
				Map.of("I", "minecraft:iron_ingot", "G", "good-old-times:stone_gear"), "good-old-times:buildcraft_wrench");
	}

	/** The engines: their material on top, glass in the middle, a piston between two gears below. */
	@Test
	void engineRecipes() throws IOException {
		List<String> pattern = List.of("www", " g ", "GpG");
		assertShaped("redstone_engine", pattern, Map.of("w", "#minecraft:planks", "g", "minecraft:glass", "p", "minecraft:piston",
				"G", "good-old-times:wooden_gear"), "good-old-times:redstone_engine");
		assertShaped("steam_engine", pattern, Map.of("w", "minecraft:cobblestone", "g", "minecraft:glass", "p", "minecraft:piston",
				"G", "good-old-times:stone_gear"), "good-old-times:steam_engine");
		assertShaped("combustion_engine", pattern, Map.of("w", "minecraft:iron_ingot", "g", "minecraft:glass", "p", "minecraft:piston",
				"G", "good-old-times:iron_gear"), "good-old-times:combustion_engine");
	}

	/** Each engine drops itself, with no tool condition. */
	@Test
	void engineLootDropsItself() throws IOException {
		for (String engine : List.of("redstone_engine", "steam_engine", "combustion_engine")) {
			JsonObject json = read("loot_table/blocks/" + engine + ".json");
			assertEquals("minecraft:block", json.get("type").getAsString(), engine);
			assertEquals(1, json.getAsJsonArray("pools").size(), engine);
			JsonObject pool = json.getAsJsonArray("pools").get(0).getAsJsonObject();
			assertEquals(1, pool.getAsJsonArray("entries").size(), engine);
			assertEquals("good-old-times:" + engine, pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString(), engine);
			assertEquals("minecraft:survives_explosion", pool.getAsJsonObject("condition").get("type").getAsString(), engine);
		}
	}
}
