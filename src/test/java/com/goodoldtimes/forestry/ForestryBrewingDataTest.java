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
 * Reads the data of Forestry's fermenter, still and squeezer written by {@code runDatagen} and the
 * lang files as plain JSON: the recipes of the machines and those they run, the models, the loot,
 * the tool and the names. No game class is loaded.
 */
class ForestryBrewingDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	private static JsonObject recipe(String id) throws IOException {
		return ForestryDataTest.read(DATA.resolve("recipe/" + id + ".json"));
	}

	/** Glass in the top and bottom centre and a sturdy machine in the middle; the rest is each machine's own. */
	@ParameterizedTest
	@CsvSource({"fermenter, #Y#, #c:gears/bronze", "still, #Y#, minecraft:redstone", "squeezer, XYX, #c:ingots/tin"})
	void machineIsCrafted(String id, String middle, String corner) throws IOException {
		assertEquals(JsonParser.parseString("""
				{"type":"minecraft:crafting_shaped","pattern":["X#X","%s","X#X"],
				"key":{"#":"minecraft:glass","X":"%s","Y":"good-old-times:sturdy_machine"},
				"result":{"id":"good-old-times:%s"}}""".formatted(middle, corner, id)), recipe(id));
	}

	/** How many recipes of each type the mod ships, whatever their folder. */
	@Test
	void machineRecipeCounts() throws IOException {
		Map<String, Integer> counts = new TreeMap<>();
		try (Stream<Path> files = Files.walk(DATA.resolve("recipe"))) {
			for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
				counts.merge(ForestryDataTest.read(file).get("type").getAsString(), 1, Integer::sum);
			}
		}
		assertEquals(25, counts.get(NS + "forestry_fermenter"));
		assertEquals(1, counts.get(NS + "forestry_still"));
		assertEquals(36, counts.get(NS + "forestry_squeezer"));
	}

	/** Every resource with every liquid: its value, and the liquid's modifier. */
	@ParameterizedTest
	@CsvSource({
			"saplings, #minecraft:saplings, 800",
			"cactus, minecraft:cactus, 200",
			"wheat, minecraft:wheat, 100",
			"sugar_cane, minecraft:sugar_cane, 200",
			"brown_mushroom, minecraft:brown_mushroom, 200",
			"red_mushroom, minecraft:red_mushroom, 200",
			"plantball, good-old-times:plantball, 400",
			"compressed_plants, good-old-times:compressed_plants, 500"})
	void fermenterRecipes(String name, String ingredient, int value) throws IOException {
		Map<String, String> liquids = Map.of("minecraft:water", "1.0", NS + "apple_juice", "1.5", NS + "honey", "1.5");
		for (Map.Entry<String, String> liquid : liquids.entrySet()) {
			String fluid = liquid.getKey();
			assertEquals(JsonParser.parseString("""
					{"type":"good-old-times:forestry_fermenter","ingredient":"%s","value":%d,"fluid":"%s","modifier":%s,
					"result":"good-old-times:biomass"}""".formatted(ingredient, value, fluid, liquid.getValue())),
					recipe("forestry_fermenter/" + name + "_with_" + fluid.substring(fluid.indexOf(':') + 1)));
		}
	}

	@Test
	void stillRecipe() throws IOException {
		assertEquals(JsonParser.parseString("""
				{"type":"good-old-times:forestry_still","time":100,"input":{"fluid":"good-old-times:biomass","amount":10},
				"output":{"fluid":"good-old-times:biofuel","amount":3}}"""), recipe("forestry_still/biofuel"));
	}

	/** File, ingredient, liquid, units, remnant (empty for none) and its chance. */
	@ParameterizedTest
	@CsvSource({
			"apple, minecraft:apple, good-old-times:apple_juice, 200, good-old-times:mulch, 40",
			"seeds, #c:seeds, good-old-times:seed_oil, 100, , 0",
			"cactus, minecraft:cactus, minecraft:water, 500, , 0",
			"forestry_can_water, good-old-times:forestry_can_water, minecraft:water, 1000, good-old-times:tin_ingot, 5",
			"forestry_can_biomass, good-old-times:forestry_can_biomass, good-old-times:biomass, 1000, good-old-times:tin_ingot, 5",
			"forestry_can_biofuel, good-old-times:forestry_can_biofuel, good-old-times:biofuel, 1000, good-old-times:tin_ingot, 5",
			"forestry_can_oil, good-old-times:forestry_can_oil, good-old-times:oil, 1000, good-old-times:tin_ingot, 5",
			"forestry_can_fuel, good-old-times:forestry_can_fuel, good-old-times:fuel, 1000, good-old-times:tin_ingot, 5",
			"forestry_can_lava, good-old-times:forestry_can_lava, minecraft:lava, 1000, good-old-times:tin_ingot, 5",
			"forestry_can_seed_oil, good-old-times:forestry_can_seed_oil, good-old-times:seed_oil, 1000, good-old-times:tin_ingot, 5",
			"forestry_can_honey, good-old-times:forestry_can_honey, good-old-times:honey, 1000, good-old-times:tin_ingot, 5",
			"forestry_can_juice, good-old-times:forestry_can_juice, good-old-times:apple_juice, 1000, good-old-times:tin_ingot, 5",
			"water_cell, good-old-times:water_cell, minecraft:water, 1000, good-old-times:tin_ingot, 5",
			"lava_cell, good-old-times:lava_cell, minecraft:lava, 1000, good-old-times:tin_ingot, 5"})
	void squeezerRecipes(String name, String ingredient, String fluid, int amount, String remnant, int chance) throws IOException {
		String left = remnant == null ? "" : ",\"remnant\":{\"id\":\"" + remnant + "\"},\"chance\":" + chance;
		assertEquals(JsonParser.parseString("""
				{"type":"good-old-times:forestry_squeezer","ingredients":[{"ingredient":"%s"}],"time":10,"fluid":"%s","amount":%d%s}"""
				.formatted(ingredient, fluid, amount, left)), recipe("forestry_squeezer/" + name));
	}

	/**
	 * The block uses one model with no elements (its renderer draws the machine) for every facing;
	 * the item shows the bio generator's boxes with the machine's own sheets, which exist.
	 */
	@ParameterizedTest
	@ValueSource(strings = {"fermenter", "still", "squeezer"})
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
		String sheet = NS + "block/" + id;
		JsonObject textures = whole.getAsJsonObject("textures");
		assertEquals(JsonParser.parseString("""
				{"particle":"%1$s_base","base":"%1$s_base","resource":"%1$s_tank_resource_empty","product":"%1$s_tank_product_empty"}"""
				.formatted(sheet)), textures);
		for (String name : List.of("base", "resource", "product")) {
			Path file = TEXTURES.resolve(textures.get(name).getAsString().substring(NS.length()) + ".png");
			assertTrue(Files.isRegularFile(file), file.toString());
		}
	}

	/** The machine drops itself, one item, and a pickaxe is its tool. */
	@ParameterizedTest
	@ValueSource(strings = {"fermenter", "still", "squeezer"})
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

	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("fermenter", "Fermenter", "Fermentador"),
				Arguments.of("still", "Still", "Alambique"),
				Arguments.of("squeezer", "Squeezer", "Espremedor"));
	}

	/** The block and its screen have the same name. */
	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String id, String english, String portuguese) throws IOException {
		for (String kind : List.of("block", "container")) {
			String key = kind + ".good-old-times." + id;
			assertEquals(english, ForestryDataTest.read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
			assertEquals(portuguese, ForestryDataTest.read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
		}
	}
}
