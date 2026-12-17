package com.goodoldtimes.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

/** Reads the recipes written by {@code runDatagen} and the hand-written songs as plain JSON. No game class is loaded. */
class PortalGunCubesDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static JsonObject recipe(String name) throws IOException {
		return read(RECIPES.resolve(name + ".json"));
	}

	private static void assertGivesOne(String item, JsonObject recipe) {
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("good-old-times:" + item, result.get("id").getAsString());
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, item + ": result count");
	}

	/** The shaped recipe {@code item} gives one of it from {@code pattern}. */
	private static void assertShaped(String item, List<String> pattern, Map<String, String> key) throws IOException {
		JsonObject recipe = recipe(item);
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), item);
		assertEquals(pattern, recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), item);
		Map<String, String> found = new TreeMap<>();
		recipe.getAsJsonObject("key").entrySet().forEach(entry -> found.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(new TreeMap<>(key), found, item);
		assertGivesOne(item, recipe);
	}

	@Test
	void cubeRecipes() throws IOException {
		assertShaped("weight_cube", List.of("ISI", "S S", "ISI"), Map.of("I", "minecraft:iron_ingot", "S", "minecraft:stone"));
		assertShaped("prism_cube", List.of("IGI", "G D", "IGI"),
				Map.of("I", "minecraft:iron_ingot", "G", "minecraft:glass", "D", "minecraft:diamond"));
		assertFalse(Files.exists(RECIPES.resolve("friendly_cube.json")), "the friendly cube has a recipe");
	}

	@Test
	void ventRecipes() throws IOException {
		for (String cube : List.of("weight_cube", "friendly_cube", "prism_cube")) {
			assertShaped(cube + "_vent", List.of("IRI", "PCP", "III"), Map.of("I", "minecraft:iron_ingot", "R", "minecraft:redstone",
					"P", "minecraft:glass_pane", "C", "good-old-times:" + cube));
		}
	}
}
