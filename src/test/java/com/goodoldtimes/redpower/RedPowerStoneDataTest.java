package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of RedPower 2's stones, blocks and world generation, written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerStoneDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.marble", "Marble", "Mármore"),
				Arguments.of("block.good-old-times.basalt", "Basalt", "Basalto"),
				Arguments.of("block.good-old-times.marble_brick", "Marble Brick", "Tijolo de Mármore"),
				Arguments.of("block.good-old-times.basalt_cobblestone", "Basalt Cobblestone", "Pedregulho de Basalto"),
				Arguments.of("block.good-old-times.basalt_brick", "Basalt Brick", "Tijolo de Basalto"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Id, folder of its model, texture slot, parent. */
	static Stream<Arguments> models() {
		return Stream.of(
				Arguments.of("marble", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("basalt", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("marble_brick", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("basalt_cobblestone", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("basalt_brick", "block", "all", "minecraft:block/cube_all"));
	}

	@ParameterizedTest
	@MethodSource("models")
	void modelShowsItsOwnTexture(String id, String folder, String slot, String parent) throws IOException {
		String path = NS + folder + "/" + id;
		JsonObject model = read(ASSETS.resolve("models/" + folder + "/" + id + ".json"));
		assertEquals(parent, model.get("parent").getAsString(), id);
		assertEquals(path, model.getAsJsonObject("textures").get(slot).getAsString(), id);
		assertEquals(path, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	/** Id, items its loot table names (the block first when Silk Touch matters), mining tool, lowest tier. */
	static Stream<Arguments> blocks() {
		return Stream.of(
				Arguments.of("marble", List.of(NS + "marble"), "pickaxe", "any"),
				Arguments.of("basalt", List.of(NS + "basalt", NS + "basalt_cobblestone"), "pickaxe", "any"),
				Arguments.of("marble_brick", List.of(NS + "marble_brick"), "pickaxe", "any"),
				Arguments.of("basalt_cobblestone", List.of(NS + "basalt_cobblestone"), "pickaxe", "any"),
				Arguments.of("basalt_brick", List.of(NS + "basalt_brick"), "pickaxe", "any"));
	}

	@ParameterizedTest
	@MethodSource("blocks")
	void blockDropsAndIsMinedAsTheTableSays(String id, List<String> drops, String tool, String tier) throws IOException {
		List<String> named = new ArrayList<>();
		itemNames(read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json")), named);
		assertEquals(drops, named, id + " loot");
		for (String one : List.of("pickaxe", "axe", "shovel", "hoe")) {
			assertEquals(one.equals(tool), tagged("minecraft/tags/block/mineable/" + one, id), id + " mineable/" + one);
		}
		for (String one : List.of("stone", "iron", "diamond")) {
			assertEquals(one.equals(tier), tagged("minecraft/tags/block/needs_" + one + "_tool", id), id + " needs_" + one);
		}
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("basalt_from_smelting_basalt_cobblestone", "{\"result\": {\"id\": \"good-old-times:basalt\"}, \"type\": \"minecraft:smelting\", \"cookingtime\": 200, \"ingredient\": \"good-old-times:basalt_cobblestone\", \"experience\": 0.1}"),
				Arguments.of("marble_brick", "{\"result\": {\"id\": \"good-old-times:marble_brick\", \"count\": 4}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MM\", \"MM\"], \"key\": {\"M\": \"good-old-times:marble\"}}"),
				Arguments.of("basalt_brick", "{\"result\": {\"id\": \"good-old-times:basalt_brick\", \"count\": 4}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BB\", \"BB\"], \"key\": {\"B\": \"good-old-times:basalt\"}}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	@Test
	void marbleTriesFourTimesPerChunkFrom32To63() throws IOException {
		assertEquals(NS + "marble", worldgen("feature/marble").get("type").getAsString());
		JsonArray placement = placement("marble");
		assertEquals(4, placement.get(0).getAsJsonObject().get("count").getAsInt());
		assertHeight(placement, 32, 63);
	}

	@Test
	void volcanoTriesOneFourOrNineTimesPerChunkAtTheBottomOfTheWorld() throws IOException {
		assertEquals(NS + "volcano", worldgen("feature/volcano").get("type").getAsString());
		JsonArray placement = placement("volcano");
		JsonObject count = placement.get(0).getAsJsonObject().getAsJsonObject("count");
		assertEquals("minecraft:weighted_list", count.get("type").getAsString());
		assertEquals(JsonParser.parseString("[{\"data\": 1, \"weight\": 8}, {\"data\": 4, \"weight\": 1}, {\"data\": 9, \"weight\": 1}]"),
				count.get("distribution"));
		assertHeight(placement, -64, -33);
	}

	@Test
	void biomeModifierAddsTheStonesToTheOverworld() throws IOException {
		JsonObject json = read(DATA.resolve("good-old-times/fabric/biome_modifier/add_redpower_stone.json"));
		assertEquals("fabric:add_features", json.get("type").getAsString());
		assertEquals("#minecraft:is_overworld", json.get("biomes").getAsString());
		assertEquals("underground_ores", json.get("step").getAsString());
		assertEquals(JsonParser.parseString("[\"good-old-times:marble\", \"good-old-times:volcano\"]"), json.get("features"));
	}

	private static JsonObject worldgen(String path) throws IOException {
		return read(DATA.resolve("good-old-times/worldgen/" + path + ".json"));
	}

	/** The placement list of a placed feature of the same name: count, in_square, height_range, biome, in this order. */
	private static JsonArray placement(String id) throws IOException {
		JsonObject json = worldgen("placed_feature/" + id);
		assertEquals(NS + id, json.get("feature").getAsString());
		JsonArray placement = json.getAsJsonArray("placement");
		assertEquals(List.of("minecraft:count", "minecraft:in_square", "minecraft:height_range", "minecraft:biome"),
				placement.asList().stream().map(one -> one.getAsJsonObject().get("type").getAsString()).toList());
		return placement;
	}

	private static void assertHeight(JsonArray placement, int min, int max) {
		JsonObject height = placement.get(2).getAsJsonObject().getAsJsonObject("height");
		assertEquals("minecraft:uniform", height.get("type").getAsString());
		assertEquals(min, height.getAsJsonObject("min_inclusive").get("absolute").getAsInt());
		assertEquals(max, height.getAsJsonObject("max_inclusive").get("absolute").getAsInt());
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	/** Whether the generated tag holds the id; a tag with no file holds nothing. */
	private static boolean tagged(String tag, String id) throws IOException {
		Path file = DATA.resolve(tag + ".json");
		return Files.isRegularFile(file) && read(file).getAsJsonArray("values").contains(new JsonPrimitive(NS + id));
	}

	/** Every {@code name} under {@code json}, in file order. */
	private static void itemNames(JsonElement json, List<String> into) {
		if (json.isJsonArray()) {
			json.getAsJsonArray().forEach(one -> itemNames(one, into));
		} else if (json.isJsonObject()) {
			json.getAsJsonObject().entrySet().forEach(entry -> {
				if (entry.getKey().equals("name")) {
					into.add(entry.getValue().getAsString());
				} else {
					itemNames(entry.getValue(), into);
				}
			});
		}
	}
}
