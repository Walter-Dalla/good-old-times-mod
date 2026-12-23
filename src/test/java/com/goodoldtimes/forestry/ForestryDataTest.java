package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;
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
 * Reads the Forestry base data written by {@code runDatagen} and the lang files as plain JSON: loot,
 * models, tags, recipes and names of the resources, parts and fluid buckets. No game class is loaded.
 */
class ForestryDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LOOT = DATA.resolve("good-old-times/loot_table/blocks");
	private static final Path RECIPES = DATA.resolve("good-old-times/recipe");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	static List<String> tagValues(Path file) throws IOException {
		List<String> values = new ArrayList<>();
		for (JsonElement value : read(file).getAsJsonArray("values")) {
			values.add(value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString());
		}
		return values;
	}

	/** The condition terms of a bog earth pool, the explosion term left out. */
	private static List<JsonObject> stateTerms(JsonObject pool) {
		List<JsonObject> terms = new ArrayList<>();
		for (JsonElement term : pool.getAsJsonObject("condition").getAsJsonArray("terms")) {
			JsonObject object = term.getAsJsonObject();
			if (!object.get("type").getAsString().equals("minecraft:survives_explosion")) {
				terms.add(object);
			}
		}
		return terms;
	}

	private static String onlyItem(JsonObject pool) {
		JsonArray entries = pool.getAsJsonArray("entries");
		assertEquals(1, entries.size());
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("minecraft:item", entry.get("type").getAsString());
		assertFalse(entry.has("functions"), "one item, no count function");
		return entry.get("name").getAsString();
	}

	/** True when the term matches bog earth at maturity 3, false when it is the inverted match. */
	private static boolean matchesMature(JsonObject term) {
		boolean inverted = term.get("type").getAsString().equals("minecraft:inverted");
		JsonObject match = inverted ? term.getAsJsonObject("term") : term;
		assertEquals("minecraft:match_block", match.get("type").getAsString());
		assertEquals(NS + "bog_earth", match.get("blocks").getAsString());
		assertEquals("3", match.getAsJsonObject("state").get("maturity").getAsString());
		return !inverted;
	}

	private static List<JsonObject> bogEarthPools() throws IOException {
		List<JsonObject> pools = new ArrayList<>();
		read(LOOT.resolve("bog_earth.json")).getAsJsonArray("pools").forEach(pool -> pools.add(pool.getAsJsonObject()));
		return pools;
	}

	@Test
	void apatiteOreDropsOneApatite() throws IOException {
		JsonArray pools = read(LOOT.resolve("apatite_ore.json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray children = pools.get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().getAsJsonArray("children");
		assertEquals(2, children.size());
		JsonObject silk = children.get(0).getAsJsonObject();
		assertEquals("minecraft:tool/can_silk_touch", silk.get("condition").getAsString());
		assertEquals(NS + "apatite_ore", silk.get("name").getAsString());
		JsonObject drop = children.get(1).getAsJsonObject();
		assertEquals(NS + "apatite", drop.get("name").getAsString());
		assertFalse(drop.has("functions"), "one apatite, no Fortune bonus and no count");
	}

	@Test
	void matureBogEarthDropsPeatAndDirt() throws IOException {
		List<String> mature = new ArrayList<>();
		for (JsonObject pool : bogEarthPools()) {
			List<JsonObject> terms = stateTerms(pool);
			assertEquals(1, terms.size());
			if (matchesMature(terms.get(0))) {
				mature.add(onlyItem(pool));
			}
		}
		assertEquals(List.of(NS + "peat", "minecraft:dirt"), mature);
	}

	@Test
	void freshBogEarthDropsOneBogEarth() throws IOException {
		List<String> fresh = new ArrayList<>();
		for (JsonObject pool : bogEarthPools()) {
			if (!matchesMature(stateTerms(pool).get(0))) {
				fresh.add(onlyItem(pool));
			}
		}
		assertEquals(List.of(NS + "bog_earth"), fresh);
	}

	@Test
	void bogEarthLooksLikePeatOnlyWhenMature() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/bog_earth.json")).getAsJsonObject("variants");
		for (int maturity = 0; maturity <= 3; maturity++) {
			String expected = maturity == 3 ? NS + "block/bog_earth_mature" : NS + "block/bog_earth";
			assertEquals(expected, variants.getAsJsonObject("maturity=" + maturity).get("model").getAsString(), "maturity " + maturity);
		}
		assertEquals(4, variants.size());
		assertEquals(NS + "block/bog_earth_mature",
				read(ASSETS.resolve("models/block/bog_earth_mature.json")).getAsJsonObject("textures").get("all").getAsString());
		assertEquals(NS + "block/bog_earth", read(ASSETS.resolve("models/block/bog_earth.json")).getAsJsonObject("textures").get("all").getAsString());
	}

	@Test
	void apatiteOreNeedsAStonePickaxe() throws IOException {
		assertTrue(tagValues(DATA.resolve("minecraft/tags/block/needs_stone_tool.json")).contains(NS + "apatite_ore"));
		assertTrue(tagValues(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json")).contains(NS + "apatite_ore"));
	}

	@Test
	void bogEarthIsMinedWithAShovel() throws IOException {
		assertTrue(tagValues(DATA.resolve("minecraft/tags/block/mineable/shovel.json")).contains(NS + "bog_earth"));
	}

	static Stream<String> resourceItems() {
		return Stream.of("apatite", "peat", "bituminous_peat", "ash", "forestry_fertilizer", "compost");
	}

	@ParameterizedTest
	@MethodSource("resourceItems")
	void resourceItemIsFlat(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString());
		assertEquals(NS + "item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString());
	}

	private static void assertFlat(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString(), id);
		assertEquals(NS + "item/" + id, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	private static List<String> conventionalTag(String kind, String path) throws IOException {
		return tagValues(DATA.resolve("c/tags/" + kind + "/" + path + ".json"));
	}

	@Test
	void gearsAndPartsHaveModelsAndTags() throws IOException {
		for (String id : List.of("bronze_gear", "copper_gear", "tin_gear", "sturdy_machine", "forestry_wrench")) {
			assertFlat(id);
		}
		assertEquals(List.of(NS + "bronze_gear"), conventionalTag("item", "gears/bronze"));
		assertEquals(List.of(NS + "copper_gear"), conventionalTag("item", "gears/copper"));
		assertEquals(List.of(NS + "tin_gear"), conventionalTag("item", "gears/tin"));
	}

	@Test
	void apatiteAndAshHaveTheirTags() throws IOException {
		assertEquals(List.of(NS + "apatite"), conventionalTag("item", "gems/apatite"));
		assertEquals(List.of(NS + "ash"), conventionalTag("item", "dusts/ash"));
		assertEquals(List.of(NS + "apatite_ore"), conventionalTag("item", "ores/apatite"));
		assertEquals(List.of(NS + "apatite_ore"), conventionalTag("block", "ores/apatite"));
	}

	@Test
	void fluidBucketsHaveModels() throws IOException {
		assertFlat("biomass_bucket");
		assertFlat("biofuel_bucket");
	}

	/** One shaped recipe: file under {@code recipe/}, pattern rows, key as symbol and ingredient pairs, result and count. */
	private record Shaped(String file, List<String> pattern, Map<String, String> key, String result, int count) {
	}

	private static Shaped shaped(String file, String rows, String result, int count, String... key) {
		Map<String, String> map = new TreeMap<>();
		for (int i = 0; i < key.length; i += 2) {
			map.put(key[i], key[i + 1]);
		}
		return new Shaped(file, List.of(rows.split("/")), map, result, count);
	}

	private static final String BRONZE = "#c:ingots/bronze";

	static Stream<Shaped> baseRecipes() {
		return Stream.of(
				shaped("bog_earth", "DSD/SWS/DSD", NS + "bog_earth", 6, "D", "minecraft:dirt", "S", "minecraft:sand", "W", "minecraft:water_bucket"),
				shaped("forestry_fertilizer", " S / A / S ", NS + "forestry_fertilizer", 8, "S", "minecraft:sand", "A", NS + "apatite"),
				shaped("forestry_fertilizer_from_ash", "AAA/ASA/AAA", NS + "forestry_fertilizer", 2, "A", NS + "ash", "S", "minecraft:sand"),
				shaped("compost", " W /WDW/ W ", NS + "compost", 4, "W", "minecraft:wheat", "D", "minecraft:dirt"),
				shaped("compost_from_ash", " A /ADA/ A ", NS + "compost", 1, "A", NS + "ash", "D", "minecraft:dirt"),
				shaped("sturdy_machine", "BBB/B B/BBB", NS + "sturdy_machine", 1, "B", BRONZE),
				shaped("bronze_gear", " I /IGI/ I ", NS + "bronze_gear", 1, "I", BRONZE, "G", NS + "stone_gear"),
				shaped("copper_gear", " I /IGI/ I ", NS + "copper_gear", 1, "I", "#c:ingots/copper", "G", NS + "stone_gear"),
				shaped("tin_gear", " I /IGI/ I ", NS + "tin_gear", 1, "I", "#c:ingots/tin", "G", NS + "stone_gear"),
				shaped("forestry_wrench", "B B/ B / B ", NS + "forestry_wrench", 1, "B", BRONZE));
	}

	@Test
	void recipesOfTheBase() throws IOException {
		for (Shaped expected : baseRecipes().toList()) {
			JsonObject json = read(RECIPES.resolve(expected.file() + ".json"));
			Map<String, String> key = new TreeMap<>();
			json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
			JsonObject result = json.getAsJsonObject("result");
			Shaped written = new Shaped(expected.file(),
					json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), key,
					result.get("id").getAsString(), result.has("count") ? result.get("count").getAsInt() : 1);
			assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), expected.file());
			assertEquals(expected, written);
		}
	}

	@Test
	void peatSmeltsToAshInTheFurnaceOnly() throws IOException {
		JsonObject json = read(RECIPES.resolve("ash_from_smelting_peat.json"));
		assertEquals("minecraft:smelting", json.get("type").getAsString());
		assertEquals(NS + "peat", json.get("ingredient").getAsString());
		assertEquals(NS + "ash", json.getAsJsonObject("result").get("id").getAsString());
		assertFalse(json.getAsJsonObject("result").has("count"), "one ash");
		assertEquals(200, json.get("cookingtime").getAsInt());
		assertEquals(0.0, json.has("experience") ? json.get("experience").getAsDouble() : 0.0);
		assertEquals(List.of("ash_from_smelting_peat"), recipesMaking(NS + "ash", type -> !type.startsWith("minecraft:crafting_")));
	}

	@Test
	void noBronzeIngotRecipeFromForestry() throws IOException {
		for (String file : recipesMaking(NS + "bronze_ingot", type -> true)) {
			String text = Files.readString(RECIPES.resolve(file + ".json"));
			assertFalse(text.contains("copper") || text.contains("tin_ingot") || text.contains("ingots/tin"), file + " makes bronze from copper and tin");
		}
	}

	@Test
	void bituminousPeatIsMadeOnTheBenchOnly() throws IOException {
		assertEquals(List.of("bituminous_peat"), recipesMaking(NS + "bituminous_peat", type -> true));
	}

	/** The files under this mod's {@code recipe/} whose result is {@code id} and whose type passes {@code type}. */
	private static List<String> recipesMaking(String id, Predicate<String> type) throws IOException {
		List<String> files = new ArrayList<>();
		try (Stream<Path> all = Files.list(RECIPES)) {
			for (Path file : all.filter(path -> path.toString().endsWith(".json")).sorted().toList()) {
				JsonObject json = read(file);
				JsonObject result = json.getAsJsonObject("result");
				if (result != null && result.has("id") && id.equals(result.get("id").getAsString()) && type.test(json.get("type").getAsString())) {
					String name = file.getFileName().toString();
					files.add(name.substring(0, name.length() - ".json".length()));
				}
			}
		}
		return files;
	}

	@Test
	void apatiteGeneratesEightVeinsBetween16And91() throws IOException {
		JsonObject feature = read(DATA.resolve("good-old-times/worldgen/feature/ore_apatite.json"));
		assertEquals("minecraft:ore", feature.get("type").getAsString());
		assertEquals(8, feature.get("size").getAsInt());
		assertEquals(0.0, feature.get("discard_chance_on_air_exposure").getAsDouble());
		JsonArray targets = feature.getAsJsonArray("targets");
		assertEquals(1, targets.size());
		JsonObject target = targets.get(0).getAsJsonObject();
		assertEquals(NS + "apatite_ore", target.get("state").getAsString());
		assertEquals("minecraft:tag_match", target.getAsJsonObject("target").get("predicate_type").getAsString());
		assertEquals("minecraft:stone_ore_replaceables", target.getAsJsonObject("target").get("tag").getAsString());

		JsonObject placed = read(DATA.resolve("good-old-times/worldgen/placed_feature/ore_apatite.json"));
		assertEquals(NS + "ore_apatite", placed.get("feature").getAsString());
		JsonArray placement = placed.getAsJsonArray("placement");
		assertEquals(List.of("minecraft:count", "minecraft:in_square", "minecraft:height_range", "minecraft:biome"),
				placement.asList().stream().map(step -> step.getAsJsonObject().get("type").getAsString()).toList());
		assertEquals(8, placement.get(0).getAsJsonObject().get("count").getAsInt());
		JsonObject height = placement.get(2).getAsJsonObject().getAsJsonObject("height");
		assertEquals("minecraft:uniform", height.get("type").getAsString());
		assertEquals(16, height.getAsJsonObject("min_inclusive").get("absolute").getAsInt());
		assertEquals(91, height.getAsJsonObject("max_inclusive").get("absolute").getAsInt());

		JsonObject modifier = read(DATA.resolve("good-old-times/fabric/biome_modifier/add_apatite_ore.json"));
		assertEquals("fabric:add_features", modifier.get("type").getAsString());
		assertEquals("#minecraft:is_overworld", modifier.get("biomes").getAsString());
		assertEquals(NS + "ore_apatite", modifier.get("features").getAsString());
		assertEquals("underground_ores", modifier.get("step").getAsString());
	}

	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.bronze_gear", "Bronze Gear", "Engrenagem de Bronze"),
				Arguments.of("item.good-old-times.copper_gear", "Copper Gear", "Engrenagem de Cobre"),
				Arguments.of("item.good-old-times.tin_gear", "Tin Gear", "Engrenagem de Estanho"),
				Arguments.of("item.good-old-times.sturdy_machine", "Sturdy Machine", "Máquina Robusta"),
				Arguments.of("item.good-old-times.forestry_wrench", "Wrench", "Chave Inglesa"),
				Arguments.of("item.good-old-times.biomass_bucket", "Biomass Bucket", "Balde de Biomassa"),
				Arguments.of("item.good-old-times.biofuel_bucket", "Biofuel Bucket", "Balde de Biocombustível"),
				Arguments.of("fluid.good-old-times.biomass", "Biomass", "Biomassa"),
				Arguments.of("fluid.good-old-times.biofuel", "Biofuel", "Biocombustível"),
				Arguments.of("block.good-old-times.apatite_ore", "Apatite Ore", "Minério de Apatita"),
				Arguments.of("block.good-old-times.bog_earth", "Bog Earth", "Solo de Pântano"),
				Arguments.of("item.good-old-times.apatite", "Apatite", "Apatita"),
				Arguments.of("item.good-old-times.peat", "Peat", "Turfa"),
				Arguments.of("item.good-old-times.bituminous_peat", "Bituminous Peat", "Turfa Betuminosa"),
				Arguments.of("item.good-old-times.ash", "Ash", "Cinzas"),
				Arguments.of("item.good-old-times.forestry_fertilizer", "Fertilizer", "Fertilizante"),
				Arguments.of("item.good-old-times.compost", "Compost", "Composto"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}
}
