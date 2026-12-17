package com.goodoldtimes.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the recipes of the Portal Gun fixtures written by {@code runDatagen} as plain JSON. No game class is loaded. */
class PortalGunFixturesDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");

	private static JsonObject read(String name) throws IOException {
		return JsonParser.parseString(Files.readString(RECIPES.resolve(name + ".json"))).getAsJsonObject();
	}

	private static void checkResult(JsonObject recipe, String id, int count) {
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("good-old-times:" + id, result.get("id").getAsString());
		assertEquals(count, result.has("count") ? result.get("count").getAsInt() : 1);
	}

	/** The shaped recipe as its rows, each letter replaced by the ingredient's path; {@code -} for an empty cell. */
	private static List<String> grid(JsonObject recipe) {
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		JsonObject key = recipe.getAsJsonObject("key");
		return StreamSupport.stream(recipe.getAsJsonArray("pattern").spliterator(), false)
				.map(row -> row.getAsString().chars()
						.mapToObj(letter -> letter == ' ' ? "-" : key.get(String.valueOf((char) letter)).getAsString().replace("minecraft:", ""))
						.collect(Collectors.joining(" ")))
				.toList();
	}

	@Test
	void indicatorRecipe() throws IOException {
		JsonObject recipe = read("signal_indicator");
		assertEquals(List.of("iron_ingot redstone glass"), grid(recipe));
		checkResult(recipe, "signal_indicator", 1);
	}

	@Test
	void plateRecipe() throws IOException {
		JsonObject recipe = read("launch_plate");
		assertEquals(List.of("obsidian glass obsidian", "- redstone iron_ingot", "- iron_ingot iron_ingot"), grid(recipe));
		checkResult(recipe, "launch_plate", 1);
	}

	@Test
	void fieldRecipe() throws IOException {
		JsonObject recipe = read("dissolving_field_emitter");
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
		List<String> ingredients = StreamSupport.stream(recipe.getAsJsonArray("ingredients").spliterator(), false)
				.map(JsonElement::getAsString).sorted().toList();
		assertEquals(List.of("minecraft:ender_pearl", "minecraft:glass", "minecraft:iron_ingot"), ingredients);
		checkResult(recipe, "dissolving_field_emitter", 2);
	}
}
