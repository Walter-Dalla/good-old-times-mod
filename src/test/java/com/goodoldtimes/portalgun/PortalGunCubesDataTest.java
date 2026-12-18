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
import java.util.Set;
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

	/** A bouncy cube is tinted through its item: every face takes tint 0, from the stack's custom model data, white without it. */
	@Test
	void cubeItemsTakeTheirTintFromTheStack() throws IOException {
		Path assets = Path.of("src/main/generated/assets/good-old-times");
		for (String cube : List.of("weight_cube", "friendly_cube", "prism_cube")) {
			JsonObject model = read(assets.resolve("items/" + cube + ".json")).getAsJsonObject("model");
			JsonObject tint = model.getAsJsonArray("tints").get(0).getAsJsonObject();
			assertEquals("minecraft:custom_model_data", tint.get("type").getAsString(), cube);
			assertEquals(-1, tint.get("default").getAsInt(), cube);
			JsonObject faces = read(assets.resolve("models/item/" + cube + ".json")).getAsJsonArray("elements").get(0).getAsJsonObject()
					.getAsJsonObject("faces");
			assertEquals(6, faces.size(), cube);
			for (String face : faces.keySet()) {
				assertEquals(0, faces.getAsJsonObject(face).get("tintindex").getAsInt(), cube + " " + face);
			}
		}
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

	@Test
	void discRecipes() throws IOException {
		assertSmelting("music_disc_closing_song", "friendly_cube");
		assertSmelting("music_disc_radio_tune", "music_disc_closing_song");
		JsonObject second = recipe("music_disc_second_closing_song");
		assertEquals("minecraft:crafting_shapeless", second.get("type").getAsString());
		String disc = "good-old-times:music_disc_closing_song";
		assertEquals(List.of(disc, disc), second.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsString).toList());
		assertGivesOne("music_disc_second_closing_song", second);
	}

	/** The furnace's usual time and no experience. */
	private static void assertSmelting(String item, String from) throws IOException {
		JsonObject smelting = recipe(item);
		assertEquals("minecraft:smelting", smelting.get("type").getAsString(), item);
		assertEquals("good-old-times:" + from, smelting.get("ingredient").getAsString(), item);
		assertEquals(200, smelting.get("cookingtime").getAsInt(), item);
		assertTrue(!smelting.has("experience") || smelting.get("experience").getAsFloat() == 0.0F, item + ": experience");
		assertGivesOne(item, smelting);
	}

	@Test
	void radioRecipe() throws IOException {
		assertShaped("test_radio", List.of("III", "IDI"),
				Map.of("I", "minecraft:iron_ingot", "D", "good-old-times:music_disc_radio_tune"));
	}

	@Test
	void songsHaveTheirLengthAndEvent() throws IOException {
		assertSong("closing_song", 176.48, 1);
		assertSong("radio_tune", 22.0, 2);
		assertSong("second_closing_song", 141.51, 3);
	}

	private static void assertSong(String name, double seconds, int comparator) throws IOException {
		JsonObject song = read(Path.of("src/main/resources/data/good-old-times/jukebox_song", name + ".json"));
		assertEquals(Set.of("comparator_output", "description", "length_in_seconds", "sound_event"), song.keySet(), name);
		assertEquals("good-old-times:portalgun.disc_" + name, song.get("sound_event").getAsString());
		assertEquals("jukebox_song.good-old-times." + name, song.getAsJsonObject("description").get("translate").getAsString());
		assertEquals(seconds, song.get("length_in_seconds").getAsDouble(), name);
		assertEquals(comparator, song.get("comparator_output").getAsInt(), name);
	}
}
