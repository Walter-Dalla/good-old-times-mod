package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the construction foam data written by {@code runDatagen}, the lang files and the textures
 * as plain files: models of the foam, the 16 wall colours and the three items; the recipes of the
 * foam, the pellet, the sprayer and the CF pack; the names. No game class is loaded.
 */
class Ic2FoamDataTest {
	private static final Path MOD = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final List<String> COLORS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static JsonObject recipe(String id) throws IOException {
		return read(MOD.resolve("recipe/" + id + ".json"));
	}

	private static List<String> strings(JsonElement array) {
		return array.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList();
	}

	@Test
	void foamIsOneCubeWithItsItem() throws IOException {
		assertEquals("good-old-times:block/construction_foam",
				read(ASSETS.resolve("blockstates/construction_foam.json")).getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString());
		JsonObject model = read(ASSETS.resolve("models/block/construction_foam.json"));
		assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());
		assertEquals("good-old-times:block/construction_foam", model.getAsJsonObject("textures").get("all").getAsString());
		assertEquals("good-old-times:block/construction_foam",
				read(ASSETS.resolve("items/construction_foam.json")).getAsJsonObject("model").get("model").getAsString());
		assertTrue(Files.isRegularFile(TEXTURES.resolve("block/construction_foam.png")));
	}

	@Test
	void wallHasOneCubePerColourAndNoItem() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/construction_foam_wall.json")).getAsJsonObject("variants");
		assertEquals(16, variants.size());
		for (String color : COLORS) {
			String model = "good-old-times:block/construction_foam_wall_" + color;
			assertEquals(model, variants.getAsJsonObject("color=" + color).get("model").getAsString());
			JsonObject cube = read(ASSETS.resolve("models/block/construction_foam_wall_" + color + ".json"));
			assertEquals("minecraft:block/cube_all", cube.get("parent").getAsString());
			assertEquals(model, cube.getAsJsonObject("textures").get("all").getAsString());
			assertTrue(Files.isRegularFile(TEXTURES.resolve("block/construction_foam_wall_" + color + ".png")), color);
		}
		assertFalse(Files.exists(ASSETS.resolve("items/construction_foam_wall.json")));
	}

	@ParameterizedTest
	@ValueSource(strings = {"cf_pellet", "cf_sprayer", "cf_pack"})
	void itemsAreFlatWithTheirTexture(String id) throws IOException {
		assertEquals("good-old-times:item/" + id, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString());
		JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals(id.equals("cf_sprayer") ? "minecraft:item/handheld" : "minecraft:item/generated", model.get("parent").getAsString());
		assertEquals("good-old-times:item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString());
		assertTrue(Files.isRegularFile(TEXTURES.resolve("item/" + id + ".png")), id);
	}

	@Test
	void foamIsMadeWithWaterFromABucketOrACell() throws IOException {
		for (Map.Entry<String, String> water : Map.of("construction_foam", "minecraft:water_bucket",
				"construction_foam_from_water_cell", "good-old-times:water_cell").entrySet()) {
			JsonObject recipe = recipe(water.getKey());
			assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
			assertEquals(List.of("good-old-times:clay_dust", water.getValue(), "minecraft:redstone", "good-old-times:coal_dust"),
					strings(recipe.get("ingredients")));
			assertEquals("good-old-times:construction_foam", recipe.getAsJsonObject("result").get("id").getAsString());
			assertEquals(3, recipe.getAsJsonObject("result").get("count").getAsInt());
		}
	}

	@Test
	void compressorMakesAPelletFromFoam() throws IOException {
		JsonObject recipe = recipe("compressing/construction_foam");
		assertEquals("good-old-times:compressing", recipe.get("type").getAsString());
		assertEquals("good-old-times:construction_foam", recipe.get("ingredient").getAsString());
		assertEquals("good-old-times:cf_pellet", recipe.getAsJsonObject("result").get("id").getAsString());
		assertFalse(recipe.getAsJsonObject("result").has("count"));
	}

	@Test
	void sprayerIsBornEmpty() throws IOException {
		JsonObject recipe = recipe("cf_sprayer");
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(List.of("SS ", "Ss ", "  S"), strings(recipe.get("pattern")));
		assertEquals("minecraft:cobblestone", recipe.getAsJsonObject("key").get("S").getAsString());
		assertEquals("minecraft:stick", recipe.getAsJsonObject("key").get("s").getAsString());
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("good-old-times:cf_sprayer", result.get("id").getAsString());
		assertEquals(1601, result.getAsJsonObject("components").get("minecraft:damage").getAsInt());
	}

	@Test
	void cfPackTakesEmptySprayersAndIsBornHalfFull() throws IOException {
		JsonObject recipe = recipe("cf_pack");
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(List.of("SCS", "FTF", "F F"), strings(recipe.get("pattern")));
		JsonObject key = recipe.getAsJsonObject("key");
		JsonObject sprayer = key.getAsJsonObject("S");
		assertEquals("fabric:components", sprayer.get("fabric:type").getAsString());
		assertEquals("good-old-times:cf_sprayer", sprayer.get("base").getAsString());
		assertEquals(1601, sprayer.getAsJsonObject("components").get("minecraft:damage").getAsInt());
		assertEquals("good-old-times:electronic_circuit", key.get("C").getAsString());
		assertEquals("good-old-times:fuel_can", key.get("F").getAsString());
		assertEquals("#c:ingots/tin", key.get("T").getAsString());
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("good-old-times:cf_pack", result.get("id").getAsString());
		assertEquals(129, result.getAsJsonObject("components").get("minecraft:damage").getAsInt());
	}

	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void everyIdHasANameInBothLangFiles(String lang) throws IOException {
		JsonObject names = read(LANG.resolve(lang + ".json"));
		for (String key : List.of("block.good-old-times.construction_foam", "block.good-old-times.construction_foam_wall",
				"item.good-old-times.cf_pellet", "item.good-old-times.cf_sprayer", "item.good-old-times.cf_pack")) {
			assertTrue(names.has(key) && !names.get(key).getAsString().isBlank(), lang + " lacks " + key);
		}
	}
}
