package com.goodoldtimes.portalgun;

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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the recipes of the pedestal and the fall boots written by {@code runDatagen} as plain JSON. No game class is loaded. */
class PortalGunGearDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");

	private static JsonObject read(String name) throws IOException {
		Path file = RECIPES.resolve(name + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static void assertShaped(String name, List<String> pattern, Map<String, String> ingredients) throws IOException {
		JsonObject recipe = read(name);
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(pattern, recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		Map<String, String> key = new TreeMap<>();
		recipe.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(ingredients, key);
		assertGives("good-old-times:" + name, 1, recipe);
	}

	private static void assertGives(String item, int count, JsonObject recipe) {
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(item, result.get("id").getAsString());
		assertEquals(count, result.has("count") ? result.get("count").getAsInt() : 1, item + ": result count");
	}

	@Test
	void pedestalRecipe() throws IOException {
		assertShaped("portal_gun_pedestal", List.of(" X ", " # ", "#R#"),
				Map.of("#", "minecraft:iron_ingot", "R", "minecraft:redstone", "X", "minecraft:obsidian"));
	}

	@Test
	void bootRecipes() throws IOException {
		assertShaped("fall_boot", List.of("# #", "#O#", "#O#"), Map.of("#", "minecraft:iron_ingot", "O", "minecraft:obsidian"));
		assertShapeless("fall_boots", List.of("good-old-times:fall_boot", "good-old-times:fall_boot"), "good-old-times:fall_boots", 1);
		assertShapeless("fall_boot_from_fall_boots", List.of("good-old-times:fall_boots"), "good-old-times:fall_boot", 2);
	}

	private static void assertShapeless(String name, List<String> ingredients, String item, int count) throws IOException {
		JsonObject recipe = read(name);
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString(), name);
		assertEquals(ingredients, recipe.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsString).toList(), name);
		assertGives(item, count, recipe);
	}
}
