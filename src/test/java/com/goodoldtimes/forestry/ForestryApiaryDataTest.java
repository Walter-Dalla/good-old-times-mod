package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the data of the apiary written by {@code runDatagen} and the lang files as plain JSON. No game class is loaded. */
class ForestryApiaryDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** A sturdy machine in the middle, glass on its four sides and tin gears in the corners. */
	@Test
	void craftingRecipe() throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/apiary.json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		assertEquals(JsonParser.parseString("[\"X#X\", \"#Y#\", \"X#X\"]"), json.get("pattern"));
		assertEquals(JsonParser.parseString("{\"#\": \"minecraft:glass\", \"X\": \"#c:gears/tin\", \"Y\": \"good-old-times:sturdy_machine\"}"),
				json.get("key"));
		assertEquals(JsonParser.parseString("{\"id\": \"good-old-times:apiary\"}"), json.get("result"));
	}

	/** Made in the carpenter with two buckets of water, no box. */
	@Test
	void beealyzerRecipe() throws IOException {
		assertEquals(JsonParser.parseString("""
				{"type": "good-old-times:forestry_carpenter", "time": 100, "fluid": "minecraft:water", "amount": 2000,
				"pattern": ["X#X", "X#X", "RDR"], "key": {"X": "#c:ingots/tin", "#": "minecraft:glass_pane",
				"R": "minecraft:redstone", "D": "minecraft:diamond"}, "result": {"id": "good-old-times:beealyzer"}}
				"""), ForestryDataTest.read(DATA.resolve("recipe/forestry_carpenter/beealyzer.json")));
	}

	/** Bronze above, below, left and right of a redstone dust. */
	@Test
	void habitatLocatorRecipe() throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/habitat_locator.json"));
		assertEquals(JsonParser.parseString("[\" X \", \"X#X\", \" X \"]"), json.get("pattern"));
		assertEquals(JsonParser.parseString("{\"#\": \"minecraft:redstone\", \"X\": \"#c:ingots/bronze\"}"), json.get("key"));
		assertEquals(JsonParser.parseString("{\"id\": \"good-old-times:habitat_locator\"}"), json.get("result"));
	}

	/** Each of the 32 needles is shown for the directions nearest to it, the first one on both ends of the turn. */
	@Test
	void habitatLocatorShowsTheNearestNeedle() throws IOException {
		JsonObject model = ForestryDataTest.read(ASSETS.resolve("items/habitat_locator.json")).getAsJsonObject("model");
		assertEquals(NS + "habitat_needle", model.get("property").getAsString());
		assertEquals(32, model.get("scale").getAsInt());
		JsonArray entries = model.getAsJsonArray("entries");
		assertEquals(33, entries.size());
		for (int i = 0; i < entries.size(); i++) {
			JsonObject entry = entries.get(i).getAsJsonObject();
			assertEquals(i == 0 ? 0.0 : i - 0.5, entry.get("threshold").getAsDouble());
			String name = String.format(Locale.ROOT, "item/habitat_locator_%02d", i % 32);
			assertEquals(NS + name, entry.getAsJsonObject("model").get("model").getAsString());
			JsonObject textures = ForestryDataTest.read(ASSETS.resolve("models/" + name + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "item/habitat_locator", textures.get("layer0").getAsString());
			assertEquals(NS + name.replace("locator_", "locator_needle_"), textures.get("layer1").getAsString());
			assertTrue(Files.isRegularFile(TEXTURES.resolve(name.replace("locator_", "locator_needle_") + ".png")), name);
		}
	}

	/** One model with no elements for every facing, as the renderer draws the machine; the item shows it whole. */
	@Test
	void modelsUseTheSheetsOfTheApiary() throws IOException {
		JsonObject variants = ForestryDataTest.read(ASSETS.resolve("blockstates/apiary.json")).getAsJsonObject("variants");
		assertEquals(1, variants.size());
		for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
			assertEquals(NS + "block/apiary_particle", variant.getValue().getAsJsonObject().get("model").getAsString());
		}
		assertFalse(ForestryDataTest.read(ASSETS.resolve("models/block/apiary_particle.json")).has("elements"));
		assertEquals(NS + "block/apiary",
				ForestryDataTest.read(ASSETS.resolve("items/apiary.json")).getAsJsonObject("model").get("model").getAsString());
		JsonObject whole = ForestryDataTest.read(ASSETS.resolve("models/block/apiary.json"));
		assertEquals(NS + "block/bio_generator", whole.get("parent").getAsString());
		for (Map.Entry<String, JsonElement> texture : whole.getAsJsonObject("textures").entrySet()) {
			String sheet = texture.getValue().getAsString();
			assertTrue(sheet.startsWith(NS + "block/apiary_"), sheet);
			assertTrue(Files.isRegularFile(TEXTURES.resolve(sheet.substring(NS.length()) + ".png")), sheet);
		}
	}

	@Test
	void dropsItselfToAPickaxe() throws IOException {
		JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/apiary.json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + "apiary", entries.get(0).getAsJsonObject().get("name").getAsString());
		JsonArray mineable = ForestryDataTest.read(Path.of("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json"))
				.getAsJsonArray("values");
		assertEquals(1, mineable.asList().stream().filter(value -> value.getAsString().equals(NS + "apiary")).count());
	}

	@ParameterizedTest
	@CsvSource({"en_us, Apiary", "pt_br, Apiário"})
	void bothLanguagesHaveTheName(String language, String name) throws IOException {
		JsonObject lang = ForestryDataTest.read(LANG.resolve(language + ".json"));
		assertEquals(name, lang.get("block.good-old-times.apiary").getAsString());
		assertEquals(name, lang.get("container.good-old-times.apiary").getAsString());
	}

	@ParameterizedTest
	@CsvSource({"en_us, beealyzer, Beealyzer", "pt_br, beealyzer, Analisador de Abelhas", "en_us, habitat_locator, Habitat Locator",
			"pt_br, habitat_locator, Localizador de Habitat"})
	void bothLanguagesHaveTheNamesOfTheTools(String language, String id, String name) throws IOException {
		assertEquals(name, ForestryDataTest.read(LANG.resolve(language + ".json")).get("item.good-old-times." + id).getAsString());
	}

	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void everyErrorHasItsText(String language) throws IOException {
		JsonObject lang = ForestryDataTest.read(LANG.resolve(language + ".json"));
		for (ForestryError error : ForestryError.values()) {
			String key = error.langKey();
			assertEquals(error == ForestryError.OK, key == null, error.name());
			assertTrue(key == null || lang.has(key) && !lang.get(key).getAsString().isBlank(), language + " " + key);
		}
	}

	/** The places of the icons on the original's error sheet. */
	@ParameterizedTest
	@CsvSource({"IS_RAINING, 3", "NO_FLOWER, 13", "NOT_DAY, 11", "NOT_LUCID, 10", "NO_QUEEN, 14", "NO_DRONE, 15", "NO_SPACE, 17"})
	void theErrorsOfTheApiaryHaveTheirIcons(ForestryError error, int icon) {
		assertEquals(icon, error.icon());
	}
}
