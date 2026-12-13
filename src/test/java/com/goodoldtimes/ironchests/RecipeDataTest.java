package com.goodoldtimes.ironchests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the recipes and loot tables written by {@code runDatagen} as plain JSON and checks them
 * against the recipe table of Iron Chests (pending-001-014-7). No game class is loaded.
 */
class RecipeDataTest {
	private static final Path GENERATED = Path.of("src/main/generated/data");
	private static final Path RECIPES = GENERATED.resolve("good-old-times/recipe");

	private static final String I = "#c:ingots/iron";
	private static final String O = "#c:ingots/gold";
	private static final String D = "#c:gems/diamond";
	private static final String U = "#c:ingots/copper";
	private static final String R = "#c:ingots/refined_iron";
	private static final String S = "#c:ingots/silver";
	private static final String G = "minecraft:glass";
	private static final String B = "minecraft:obsidian";
	private static final String W = "minecraft:chest";
	private static final String K = "#minecraft:copper_chests";

	private record Expected(String id, List<String> rows, Map<String, String> key, String result) {
	}

	private static Expected recipe(String id, String rows, String result, String... symbolsAndIngredients) {
		Map<String, String> key = new TreeMap<>();
		for (int i = 0; i < symbolsAndIngredients.length; i += 2) {
			key.put(symbolsAndIngredients[i], symbolsAndIngredients[i + 1]);
		}
		return new Expected(id, List.of(rows.split(" / ")), key, "good-old-times:" + result);
	}

	static Stream<Expected> table() {
		return Stream.of(
				recipe("iron_chest", "III / IWI / III", "iron_chest", "I", I, "W", W),
				recipe("iron_chest_from_copper_chest", "IGI / GKG / IGI", "iron_chest", "I", I, "G", G, "K", K),
				recipe("gold_chest", "OOO / OiO / OOO", "gold_chest", "O", O, "i", "good-old-times:iron_chest"),
				recipe("gold_chest_from_silver_chest", "OGO / GsG / OGO", "gold_chest", "O", O, "G", G, "s", "good-old-times:silver_chest"),
				recipe("diamond_chest", "GGG / DoD / GGG", "diamond_chest", "G", G, "D", D, "o", "good-old-times:gold_chest"),
				recipe("diamond_chest_from_silver_chest", "GGG / GsG / DDD", "diamond_chest", "G", G, "s", "good-old-times:silver_chest", "D", D),
				recipe("silver_chest", "SSS / SiS / SSS", "silver_chest", "S", S, "i", "good-old-times:iron_chest"),
				recipe("silver_chest_from_copper_chest", "SGS / GKG / SGS", "silver_chest", "S", S, "G", G, "K", K),
				recipe("crystal_chest", "GGG / GdG / GGG", "crystal_chest", "G", G, "d", "good-old-times:diamond_chest"),
				recipe("iron_to_gold_chest_upgrade", "OOO / OIO / OOO", "iron_to_gold_chest_upgrade", "O", O, "I", I),
				recipe("gold_to_diamond_chest_upgrade", "GGG / DOD / GGG", "gold_to_diamond_chest_upgrade", "G", G, "D", D, "O", O),
				recipe("copper_to_silver_chest_upgrade", "SSS / SUS / SSS", "copper_to_silver_chest_upgrade", "S", S, "U", U),
				recipe("silver_to_gold_chest_upgrade", "OGO / GSG / OGO", "silver_to_gold_chest_upgrade", "O", O, "G", G, "S", S),
				recipe("copper_to_iron_chest_upgrade", "IGI / GUG / IGI", "copper_to_iron_chest_upgrade", "I", I, "G", G, "U", U),
				recipe("diamond_to_crystal_chest_upgrade", "GGG / GBG / GGG", "diamond_to_crystal_chest_upgrade", "G", G, "B", B),
				recipe("iron_chest_from_refined_iron", "RRR / RWR / RRR", "iron_chest", "R", R, "W", W),
				recipe("iron_chest_from_copper_chest_and_refined_iron", "RGR / GKG / RGR", "iron_chest", "R", R, "G", G, "K", K),
				recipe("iron_to_gold_chest_upgrade_from_refined_iron", "OOO / ORO / OOO", "iron_to_gold_chest_upgrade", "O", O, "R", R),
				recipe("copper_to_iron_chest_upgrade_from_refined_iron", "RGR / GUG / RGR", "copper_to_iron_chest_upgrade", "R", R, "G", G, "U", U));
	}

	private static JsonObject read(Path file) throws IOException {
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeMatchesTheTable(Expected expected) throws IOException {
		Path file = RECIPES.resolve(expected.id() + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		JsonObject json = read(file);

		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		JsonArray pattern = json.getAsJsonArray("pattern");
		assertEquals(expected.rows(), pattern.asList().stream().map(JsonElement::getAsString).toList());

		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(expected.key(), key);

		JsonObject result = json.getAsJsonObject("result");
		assertEquals(expected.result(), result.get("id").getAsString());
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, "result count must be 1");
	}

	@Test
	void recipeFolderHoldsEveryRecipeOfTheTable() throws IOException {
		Set<String> expected = new TreeSet<>();
		table().forEach(recipe -> expected.add(recipe.id() + ".json"));
		Set<String> actual = new TreeSet<>();
		try (Stream<Path> files = Files.list(RECIPES)) {
			files.forEach(file -> actual.add(file.getFileName().toString()));
		}
		Set<String> missing = new TreeSet<>(expected);
		missing.removeAll(actual);
		assertEquals(Set.of(), missing, "recipes of the table missing from " + RECIPES);
	}

	@Test
	void noRecipeUnderTheMinecraftNamespace() {
		assertFalse(Files.exists(GENERATED.resolve("minecraft/recipe")));
	}

	@ParameterizedTest
	@EnumSource(ChestVariant.class)
	void lootTableDropsItsOwnBlock(ChestVariant variant) throws IOException {
		Path file = GENERATED.resolve("good-old-times/loot_table/blocks/" + variant.id() + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		JsonObject json = read(file);
		assertEquals("minecraft:block", json.get("type").getAsString());
		JsonArray pools = json.getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonObject pool = pools.get(0).getAsJsonObject();
		assertEquals("minecraft:survives_explosion", pool.getAsJsonObject("condition").get("type").getAsString());
		JsonArray entries = pool.getAsJsonArray("entries");
		assertEquals(1, entries.size());
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("good-old-times:" + variant.id(), entry.get("name").getAsString());
		JsonObject modifier = entry.getAsJsonObject("modifier");
		assertEquals("minecraft:copy_components", modifier.get("type").getAsString());
		assertEquals("block_entity", modifier.get("source").getAsString());
		assertTrue(modifier.getAsJsonArray("include").asList().stream()
				.anyMatch(component -> component.getAsString().equals("minecraft:custom_name")));
	}
}
