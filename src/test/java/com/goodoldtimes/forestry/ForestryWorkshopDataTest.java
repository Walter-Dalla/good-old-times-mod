package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Forestry's carpenter, moistener and centrifuge written by {@code runDatagen} and
 * the lang files as plain JSON: the recipes, the models, the loot, the tool and the names. No game
 * class is loaded.
 */
class ForestryWorkshopDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** One shaped recipe as written: pattern rows, key symbol to ingredient, result and count. */
	private record Shaped(List<String> pattern, Map<String, String> key, String result, int count) {
	}

	private static Shaped shaped(JsonObject json) {
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(pair -> key.put(pair.getKey(), pair.getValue().getAsString()));
		JsonObject result = json.getAsJsonObject("result");
		return new Shaped(json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), key,
				result.get("id").getAsString(), result.has("count") ? result.get("count").getAsInt() : 1);
	}

	/** Glass at the top and bottom centre, a sturdy machine in the middle and the machine's ingots around. */
	@ParameterizedTest
	@CsvSource({"carpenter, #c:ingots/bronze", "forestry_centrifuge, #c:ingots/copper"})
	void machineCraftingRecipe(String id, String ingots) throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		assertEquals(new Shaped(List.of("X#X", "XYX", "X#X"),
				new TreeMap<>(Map.of("#", "minecraft:glass", "X", ingots, "Y", NS + "sturdy_machine")), NS + id, 1), shaped(json));
	}

	/** A fermenter in the middle, glass on its four sides and copper gears in the corners. */
	@Test
	void moistenerRecipe() throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/moistener.json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		assertEquals(new Shaped(List.of("X#X", "#Y#", "X#X"),
				new TreeMap<>(Map.of("#", "minecraft:glass", "X", "#c:gears/copper", "Y", NS + "fermenter")), NS + "moistener", 1), shaped(json));
	}

	/** 133 recipes of the carpenter (115 of them make or open crates), three of the moistener and seventeen of the centrifuge, wherever they are. */
	@Test
	void machineRecipeCounts() throws IOException {
		Map<String, Integer> counts = new TreeMap<>(Map.of("carpenter", 0, "moistener", 0, "centrifuge", 0));
		for (Path root : List.of(DATA.resolve("recipe"), Path.of("src/main/resources/data"))) {
			if (!Files.isDirectory(root)) {
				continue;
			}
			try (Stream<Path> files = Files.walk(root)) {
				for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
					JsonElement json = JsonParser.parseString(Files.readString(file));
					if (json.isJsonObject() && json.getAsJsonObject().get("type") instanceof JsonElement type && type.isJsonPrimitive()) {
						counts.computeIfPresent(type.getAsString().replace(NS + "forestry_", ""), (machine, count) -> count + 1);
					}
				}
			}
		}
		assertEquals(Map.of("carpenter", 133, "moistener", 3, "centrifuge", 17), counts);
	}

	/** The whole file of the impregnated sticks: two logs of any wood, one over the other. */
	@Test
	void impregnatedStickRecipe() throws IOException {
		assertEquals(JsonParser.parseString("""
				{"type": "good-old-times:forestry_carpenter", "time": 10, "fluid": "minecraft:water", "amount": 250,
				"pattern": ["#", "#"], "key": {"#": "#minecraft:logs"},
				"result": {"id": "good-old-times:impregnated_stick", "count": 2}}
				"""), ForestryDataTest.read(DATA.resolve("recipe/forestry_carpenter/impregnated_stick.json")));
	}

	static Stream<Arguments> carpenterRecipes() {
		return Stream.of(
				Arguments.of("wood_pulp", 5, 250, new Shaped(List.of("#"), Map.of("#", "#minecraft:logs"), NS + "wood_pulp", 4)),
				Arguments.of("paper", 5, 250, new Shaped(List.of("#", "#"), Map.of("#", NS + "wood_pulp"), "minecraft:paper", 1)),
				Arguments.of("bog_earth", 5, 1000, new Shaped(List.of("#X#", "XYX", "#X#"),
						Map.of("#", "minecraft:dirt", "X", "minecraft:sand", "Y", NS + "mulch"), NS + "bog_earth", 8)),
				Arguments.of("hardened_machine", 75, 5000, new Shaped(List.of("# #", " Y ", "# #"),
						Map.of("#", "minecraft:diamond", "Y", NS + "sturdy_machine"), NS + "hardened_machine", 1)));
	}

	@ParameterizedTest
	@MethodSource("carpenterRecipes")
	void carpenterRecipe(String id, int time, int water, Shaped recipe) throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/forestry_carpenter/" + id + ".json"));
		assertEquals(time, json.get("time").getAsInt());
		assertEquals("minecraft:water", json.get("fluid").getAsString());
		assertEquals(water, json.get("amount").getAsInt());
		assertFalse(json.has("box"));
		assertEquals(recipe, shaped(json));
	}

	@ParameterizedTest
	@CsvSource({"wheat_seeds, mycelium, 5000", "cobblestone, mossy_cobblestone, 20000", "stone_bricks, mossy_stone_bricks, 20000"})
	void moistenerRecipes(String resource, String product, int time) throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/forestry_moistener/" + product + ".json"));
		assertEquals("minecraft:" + resource, json.get("ingredient").getAsString());
		assertEquals(JsonParser.parseString("{\"id\": \"minecraft:" + product + "\"}"), json.get("result"));
		assertEquals(time, json.get("time").getAsInt());
	}

	/**
	 * The block uses one model with no elements (its renderer draws the machine) for every facing;
	 * the item shows the bio generator's boxes with the machine's own sheets, which exist.
	 */
	@ParameterizedTest
	@ValueSource(strings = {"carpenter", "moistener", "forestry_centrifuge"})
	void machineModels(String id) throws IOException {
		JsonObject variants = ForestryDataTest.read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(1, variants.size());
		for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
			assertEquals(NS + "block/" + id + "_particle", variant.getValue().getAsJsonObject().get("model").getAsString());
		}
		JsonObject particle = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + "_particle.json"));
		assertEquals(NS + "block/" + id + "_base", particle.getAsJsonObject("textures").get("particle").getAsString());
		assertFalse(particle.has("elements"));

		JsonObject item = ForestryDataTest.read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString());
		JsonObject whole = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + ".json"));
		assertEquals(NS + "block/bio_generator", whole.get("parent").getAsString());
		for (Map.Entry<String, JsonElement> texture : whole.getAsJsonObject("textures").entrySet()) {
			String sheet = texture.getValue().getAsString();
			assertTrue(sheet.startsWith(NS + "block/" + id + "_"), sheet);
			Path file = TEXTURES.resolve(sheet.substring(NS.length()) + ".png");
			assertTrue(Files.isRegularFile(file), file.toString());
		}
	}

	/** The machine drops itself, one item, and a pickaxe is its tool. */
	@ParameterizedTest
	@ValueSource(strings = {"carpenter", "moistener", "forestry_centrifuge"})
	void machineDropsItselfToAPickaxe(String id) throws IOException {
		JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + id, entries.get(0).getAsJsonObject().get("name").getAsString());
		JsonArray mineable = ForestryDataTest.read(Path.of("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json"))
				.getAsJsonArray("values");
		assertEquals(1, mineable.asList().stream().filter(value -> value.getAsString().equals(NS + id)).count());
	}

	@ParameterizedTest
	@CsvSource({"carpenter, Carpenter, Carpinteira", "moistener, Moistener, Umidificador", "forestry_centrifuge, Centrifuge, Centrífuga"})
	void namesAreInBothLangFiles(String id, String english, String portuguese) throws IOException {
		for (String kind : List.of("block", "container")) {
			String key = kind + ".good-old-times." + id;
			assertEquals(english, ForestryDataTest.read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
			assertEquals(portuguese, ForestryDataTest.read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
		}
	}
}
