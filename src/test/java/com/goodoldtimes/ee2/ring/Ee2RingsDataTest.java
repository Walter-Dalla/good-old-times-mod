package com.goodoldtimes.ee2.ring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Equivalent Exchange 2 rings written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2RingsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.harvest_goddess_band", "Harvest Goddess Band", "Aliança da Deusa da Colheita"),
				Arguments.of("item.good-old-times.archangels_smite", "Archangel's Smite", "Golpe do Arcanjo"),
				Arguments.of("item.good-old-times.ring_of_arcana", "Ring of Arcana", "Anel dos Arcanos"),
				Arguments.of("entity.good-old-times.grim_arrow", "Archangel's Arrow", "Flecha do Arcanjo"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("harvest_goddess_band", "{\"result\": {\"id\": \"good-old-times:harvest_goddess_band\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SYS\", \"DBD\", \"SRS\"], \"key\": {\"S\": \"#minecraft:saplings\", \"Y\": \"minecraft:dandelion\", \"R\": \"minecraft:poppy\", \"D\": \"good-old-times:dark_matter\", \"B\": \"good-old-times:iron_band\"}}"),
				Arguments.of("harvest_goddess_band_turned", "{\"result\": {\"id\": \"good-old-times:harvest_goddess_band\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SRS\", \"DBD\", \"SYS\"], \"key\": {\"S\": \"#minecraft:saplings\", \"Y\": \"minecraft:dandelion\", \"R\": \"minecraft:poppy\", \"D\": \"good-old-times:dark_matter\", \"B\": \"good-old-times:iron_band\"}}"),
				Arguments.of("archangels_smite", "{\"result\": {\"id\": \"good-old-times:archangels_smite\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"#F#\", \"DRD\", \"#F#\"], \"key\": {\"#\": \"minecraft:bow\", \"F\": \"minecraft:feather\", \"D\": \"good-old-times:dark_matter\", \"R\": \"good-old-times:iron_band\"}}"),
				Arguments.of("harvest_goddess_band/grass_block", "{\"result\": {\"id\": \"minecraft:grass_block\"}, \"type\": \"minecraft:crafting_shapeless\", \"category\": \"building\", \"ingredients\": [\"good-old-times:harvest_goddess_band\", \"minecraft:dirt\"]}"),
				Arguments.of("ring_of_arcana", "{\"result\": {\"id\": \"good-old-times:ring_of_arcana\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:ring_of_ignition\", \"good-old-times:zero_ring\", \"good-old-times:swiftwolfs_rending_gale\", \"good-old-times:harvest_goddess_band\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\"]}"),
				Arguments.of("ring_of_arcana/ice", "{\"result\": {\"id\": \"minecraft:ice\"}, \"type\": \"minecraft:crafting_shapeless\", \"category\": \"building\", \"ingredients\": [\"good-old-times:ring_of_arcana\", \"minecraft:water_bucket\"]}"),
				Arguments.of("ring_of_arcana/grass_block", "{\"result\": {\"id\": \"minecraft:grass_block\"}, \"type\": \"minecraft:crafting_shapeless\", \"category\": \"building\", \"ingredients\": [\"good-old-times:ring_of_arcana\", \"minecraft:dirt\"]}"));
	}

	@Test
	void theBandShowsItsSecondTextureWhileItIsActive() throws IOException {
		JsonObject model = read(ASSETS.resolve("items/harvest_goddess_band.json")).getAsJsonObject("model");
		assertEquals("good-old-times:ee2_active", model.get("component").getAsString());
		assertTexture("harvest_goddess_band_active", model.getAsJsonArray("cases").get(0).getAsJsonObject().getAsJsonObject("model"));
		assertTexture("harvest_goddess_band", model.getAsJsonObject("fallback"));
	}

	@Test
	void theSmiteHasOneTexture() throws IOException {
		assertTexture("archangels_smite", read(ASSETS.resolve("items/archangels_smite.json")).getAsJsonObject("model"));
	}

	/** Two textures for each element: off, then on. */
	@Test
	void theRingOfArcanaShowsItsElementAndWhetherItIsActive() throws IOException {
		JsonObject model = read(ASSETS.resolve("items/ring_of_arcana.json")).getAsJsonObject("model");
		assertEquals("good-old-times:ee2_arcane_mode", model.get("component").getAsString());
		assertElement(model.getAsJsonObject("fallback"), "", "_active");
		String[] modes = {"fire", "wind", "earth"};
		for (int i = 0; i < modes.length; i++) {
			JsonObject shown = model.getAsJsonArray("cases").get(i).getAsJsonObject();
			assertEquals(modes[i], shown.get("when").getAsString());
			assertElement(shown.getAsJsonObject("model"), "_active_" + (2 * i + 2), "_active_" + (2 * i + 3));
		}
	}

	private static void assertElement(JsonObject model, String off, String on) throws IOException {
		assertEquals("good-old-times:ee2_active", model.get("component").getAsString());
		assertTexture("ring_of_arcana" + off, model.getAsJsonObject("fallback"));
		assertTexture("ring_of_arcana" + on, model.getAsJsonArray("cases").get(0).getAsJsonObject().getAsJsonObject("model"));
	}

	private static void assertTexture(String texture, JsonObject shown) throws IOException {
		assertEquals(NS + "item/" + texture, shown.get("model").getAsString());
		assertEquals(NS + "item/" + texture, read(ASSETS.resolve("models/item/" + texture + ".json"))
				.getAsJsonObject("textures").get("layer0").getAsString());
		assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/good-old-times/textures/item/" + texture + ".png")), texture);
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
