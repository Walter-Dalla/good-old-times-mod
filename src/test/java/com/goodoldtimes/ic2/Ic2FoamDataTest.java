package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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
 * foam, the pellet, the sprayer and the CF pack; the painters and the painted and foamed cables;
 * the names. No game class is loaded.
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

	/** The 16 painters in 1.2.5's colour order, with the dye each one is made from. */
	private static final Map<String, String> PAINTERS = painters();

	private static Map<String, String> painters() {
		Map<String, String> painters = new LinkedHashMap<>();
		painters.put("black_painter", "minecraft:black_dye");
		painters.put("red_painter", "minecraft:red_dye");
		painters.put("green_painter", "minecraft:green_dye");
		painters.put("brown_painter", "minecraft:brown_dye");
		painters.put("blue_painter", "#c:dyes/blue");
		painters.put("purple_painter", "minecraft:purple_dye");
		painters.put("cyan_painter", "minecraft:cyan_dye");
		painters.put("light_grey_painter", "minecraft:light_gray_dye");
		painters.put("dark_grey_painter", "minecraft:gray_dye");
		painters.put("pink_painter", "minecraft:pink_dye");
		painters.put("lime_painter", "minecraft:lime_dye");
		painters.put("yellow_painter", "minecraft:yellow_dye");
		painters.put("cloud_painter", "minecraft:light_blue_dye");
		painters.put("magenta_painter", "minecraft:magenta_dye");
		painters.put("orange_painter", "minecraft:orange_dye");
		painters.put("white_painter", "minecraft:white_dye");
		return painters;
	}

	/**
	 * The blank painter and the 16 painters are flat tools with their textures; the blank one comes
	 * from wool and iron and each painter from it and its dye; a cable's block state has the painted
	 * looks, the soft foam cube and the 16 foam walls; the painters and the refill messages have
	 * names in both lang files.
	 */
	@Test
	void paintersAndCableVariantsAreWritten() throws IOException {
		List<String> ids = new ArrayList<>(PAINTERS.keySet());
		ids.add(0, "painter");
		assertEquals(17, ids.size());
		for (String id : ids) {
			assertEquals("good-old-times:item/" + id, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString());
			JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
			assertEquals("minecraft:item/handheld", model.get("parent").getAsString(), id);
			assertEquals("good-old-times:item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString());
			assertTrue(Files.isRegularFile(TEXTURES.resolve("item/" + id + ".png")), id);
		}

		JsonObject blank = recipe("painter");
		assertEquals("minecraft:crafting_shaped", blank.get("type").getAsString());
		assertEquals(List.of(" CC", " IC", "I  "), strings(blank.get("pattern")));
		assertEquals("#minecraft:wool", blank.getAsJsonObject("key").get("C").getAsString());
		assertEquals("minecraft:iron_ingot", blank.getAsJsonObject("key").get("I").getAsString());
		assertEquals("good-old-times:painter", blank.getAsJsonObject("result").get("id").getAsString());
		for (Map.Entry<String, String> painter : PAINTERS.entrySet()) {
			JsonObject recipe = recipe(painter.getKey());
			assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
			assertEquals(List.of("good-old-times:painter", painter.getValue()), strings(recipe.get("ingredients")));
			assertEquals("good-old-times:" + painter.getKey(), recipe.getAsJsonObject("result").get("id").getAsString());
		}

		List<String> parts = new ArrayList<>();
		for (JsonElement part : read(ASSETS.resolve("blockstates/copper_cable.json")).getAsJsonArray("multipart")) {
			JsonObject when = part.getAsJsonObject().getAsJsonObject("when");
			String model = part.getAsJsonObject().getAsJsonObject("apply").get("model").getAsString();
			parts.add((when == null ? "" : when.get("foam").getAsString() + "/" + (when.has("color") ? when.get("color").getAsString() : "")) + " " + model);
		}
		assertTrue(parts.contains("none/black|none good-old-times:block/copper_cable_centre"), parts.toString());
		assertTrue(parts.contains("none/red good-old-times:block/copper_cable_centre_red"), parts.toString());
		assertTrue(parts.contains("soft/ good-old-times:block/construction_foam"), parts.toString());
		for (String color : COLORS) {
			String names = color.equals("light_gray") ? "light_gray|none" : color;
			assertTrue(parts.contains("hard/" + names + " good-old-times:block/construction_foam_wall_" + color), color);
			if (!color.equals("black")) {
				JsonObject centre = read(ASSETS.resolve("models/block/copper_cable_centre_" + color + ".json"));
				assertEquals("good-old-times:block/copper_cable_" + color, centre.getAsJsonObject("textures").get("cable").getAsString());
				assertTrue(Files.isRegularFile(TEXTURES.resolve("block/copper_cable_" + color + ".png")), color);
			}
		}

		for (String lang : List.of("en_us", "pt_br")) {
			JsonObject names = read(LANG.resolve(lang + ".json"));
			for (String id : ids) {
				String key = "item.good-old-times." + id;
				assertTrue(names.has(key) && !names.get(key).getAsString().isBlank(), lang + " lacks " + key);
			}
			for (String key : List.of("message.good-old-times.painter_refill_on", "message.good-old-times.painter_refill_off")) {
				assertTrue(names.has(key), lang + " lacks " + key);
			}
		}
		JsonObject english = read(LANG.resolve("en_us.json"));
		assertEquals("The painter now refills itself from dyes", english.get("message.good-old-times.painter_refill_on").getAsString());
		assertEquals("The painter no longer refills itself", english.get("message.good-old-times.painter_refill_off").getAsString());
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
