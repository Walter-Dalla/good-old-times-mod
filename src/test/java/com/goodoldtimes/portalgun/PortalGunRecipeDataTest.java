package com.goodoldtimes.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the eleven recipes of the gun and the portal spawner written by {@code runDatagen} as plain
 * JSON: the shaped gun, the six dyed variants, the merge of two single guns and the two smeltings,
 * each with the gun components its inputs ask and its result carries, and the shaped spawner. No
 * game class is loaded.
 */
class PortalGunRecipeDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final String GUN = "good-old-times:portal_gun";
	private static final String CHANNEL = "good-old-times:portal_gun_channel";
	private static final String SINGLE = "good-old-times:portal_gun_single";
	private static final String LAST = "good-old-times:portal_gun_last";

	private static JsonObject read(String name) throws IOException {
		Path file = RECIPES.resolve(name + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** The components of a gun ingredient, as names; fails when the ingredient is not a gun with components. */
	private static Map<String, String> gunIngredient(JsonElement ingredient, String where) {
		JsonObject object = ingredient.getAsJsonObject();
		assertEquals("fabric:components", object.get("fabric:type").getAsString(), where);
		assertEquals(GUN, object.get("base").getAsString(), where);
		return names(object.getAsJsonObject("components"));
	}

	/** The components of the result, which must be a single gun. */
	private static Map<String, String> gunResult(JsonObject recipe, String where) {
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(GUN, result.get("id").getAsString(), where);
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, where + ": result count");
		return names(result.getAsJsonObject("components"));
	}

	private static Map<String, String> names(JsonObject components) {
		Map<String, String> names = new TreeMap<>();
		components.entrySet().forEach(entry -> names.put(entry.getKey(), entry.getValue().getAsString()));
		return names;
	}

	private static Map<String, String> gun(String channel, String single, String last) {
		return new TreeMap<>(Map.of(CHANNEL, channel, SINGLE, single, LAST, last));
	}

	@Test
	void theTenRecipesAreWritten() throws IOException {
		Set<String> written = new TreeSet<>();
		try (Stream<Path> files = Files.list(RECIPES)) {
			files.map(file -> file.getFileName().toString()).filter(name -> name.startsWith("portal_gun")).forEach(written::add);
		}
		// The gun pedestal's, checked by PortalGunGearDataTest.pedestalRecipe.
		written.remove("portal_gun_pedestal.json");
		assertEquals(new TreeSet<>(List.of("portal_gun.json", "portal_gun_coop_a_blue.json", "portal_gun_coop_a_orange.json",
				"portal_gun_coop_b_blue.json", "portal_gun_coop_b_orange.json", "portal_gun_self_blue.json", "portal_gun_self_orange.json",
				"portal_gun_merged.json", "portal_gun_single_blue.json", "portal_gun_single_orange.json")), written);
	}

	@Test
	void theGunIsShapedFromIronObsidianDiamondAndPearl() throws IOException {
		JsonObject recipe = read("portal_gun");
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		JsonArray pattern = recipe.getAsJsonArray("pattern");
		assertEquals(List.of("X##", "DC#", "#X#"), pattern.asList().stream().map(JsonElement::getAsString).toList());
		Map<String, String> key = new TreeMap<>();
		recipe.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(Map.of("#", "minecraft:iron_ingot", "X", "minecraft:obsidian", "D", "minecraft:diamond", "C", "minecraft:ender_pearl"), key);
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(GUN, result.get("id").getAsString());
		assertTrue(!result.has("components"), "the shaped gun is a plain gun: its item defaults");
	}

	@Test
	void spawnerRecipe() throws IOException {
		JsonObject recipe = read("portal_spawner");
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		List<String> pattern = recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList();
		JsonObject key = recipe.getAsJsonObject("key");
		List<String> grid = new ArrayList<>();
		for (String row : pattern) {
			for (char cell : row.toCharArray()) {
				grid.add(cell == ' ' ? "" : key.get(String.valueOf(cell)).getAsString());
			}
		}
		String iron = "minecraft:iron_ingot";
		String diamond = "minecraft:diamond";
		assertEquals(List.of(iron, "", iron, diamond, "minecraft:ender_pearl", diamond, iron, "", iron), grid);
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("good-old-times:portal_spawner", result.get("id").getAsString());
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, "one spawner a craft");
	}

	static Stream<Arguments> variants() {
		return Stream.of(
				Arguments.of("coop_a", "minecraft:light_blue_dye", "blue"),
				Arguments.of("coop_a", "minecraft:light_blue_dye", "orange"),
				Arguments.of("coop_b", "minecraft:yellow_dye", "blue"),
				Arguments.of("coop_b", "minecraft:yellow_dye", "orange"),
				Arguments.of("self", "minecraft:porkchop", "blue"),
				Arguments.of("self", "minecraft:porkchop", "orange"));
	}

	@ParameterizedTest
	@MethodSource("variants")
	void aPlainGunAndTheExtraGiveTheChannelKeepingTheLastColour(String channel, String extra, String last) throws IOException {
		String name = "portal_gun_" + channel + "_" + last;
		JsonObject recipe = read(name);
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString(), name);
		JsonArray ingredients = recipe.getAsJsonArray("ingredients");
		assertEquals(2, ingredients.size(), name);
		assertEquals(gun("def", "none", last), gunIngredient(ingredients.get(0), name));
		assertEquals(extra, ingredients.get(1).getAsString(), name);
		assertEquals(gun(channel, "none", last), gunResult(recipe, name));
	}

	@Test
	void aSingleBlueAndASingleOrangeMergeIntoAPlainGun() throws IOException {
		JsonObject recipe = read("portal_gun_merged");
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
		JsonArray ingredients = recipe.getAsJsonArray("ingredients");
		assertEquals(2, ingredients.size());
		assertEquals(Map.of(SINGLE, "blue"), gunIngredient(ingredients.get(0), "merged"));
		assertEquals(Map.of(SINGLE, "orange"), gunIngredient(ingredients.get(1), "merged"));
		assertEquals(gun("def", "none", "blue"), gunResult(recipe, "merged"));
	}

	@ParameterizedTest
	@MethodSource("colours")
	void theFurnaceMakesTheSingleGunOfTheLastColour(String colour) throws IOException {
		String name = "portal_gun_single_" + colour;
		JsonObject recipe = read(name);
		assertEquals("minecraft:smelting", recipe.get("type").getAsString(), name);
		assertEquals(200, recipe.get("cookingtime").getAsInt(), name);
		assertTrue(!recipe.has("experience") || recipe.get("experience").getAsFloat() == 0.0F, name + ": experience");
		assertEquals(gun("def", "none", colour), gunIngredient(recipe.get("ingredient"), name));
		assertEquals(gun("def", colour, colour), gunResult(recipe, name));
	}

	static Stream<String> colours() {
		return Stream.of("blue", "orange");
	}
}
