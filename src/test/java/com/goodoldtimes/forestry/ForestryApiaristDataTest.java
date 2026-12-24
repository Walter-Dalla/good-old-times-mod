package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/** Reads the data of the apiarist's things written by {@code runDatagen} and the lang files as plain JSON. No game class is loaded. */
class ForestryApiaristDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	private static JsonObject recipe(String id) throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), id);
		assertEquals(JsonParser.parseString("{\"id\": \"" + NS + id + "\"}"), json.get("result"), id);
		return json;
	}

	@Test
	void chestRecipe() throws IOException {
		JsonObject json = recipe("apiarist_chest");
		assertEquals(JsonParser.parseString("[\" # \", \"XYX\", \"XXX\"]"), json.get("pattern"));
		assertEquals(JsonParser.parseString("{\"#\": \"minecraft:glass\", \"X\": \"good-old-times:honey_comb\", \"Y\": \"minecraft:chest\"}"),
				json.get("key"));
	}

	@Test
	void bagRecipe() throws IOException {
		JsonObject json = recipe("apiarist_bag");
		assertEquals(JsonParser.parseString("[\"SWS\", \"KCK\", \"SWS\"]"), json.get("pattern"));
		assertEquals(JsonParser.parseString("""
				{"S": "minecraft:string", "W": "#minecraft:wool", "K": "minecraft:stick", "C": "good-old-times:apiarist_chest"}"""), json.get("key"));
	}

	@Test
	void theBagTradesWithTheChest() throws IOException {
		assertEquals(JsonParser.parseString("[\"good-old-times:apiarist_chest\"]"),
				ForestryDataTest.read(DATA.resolve("tags/block/apiarist_bag_targets.json")).get("values"));
	}

	@ParameterizedTest
	@CsvSource({"helmet, XXX/X X, head", "chestplate, X X/XXX/XXX, chest", "leggings, XXX/X X/X X, leg", "boots, X X/X X, foot"})
	void armour(String piece, String rows, String part) throws IOException {
		JsonObject json = recipe("apiarist_" + piece);
		assertEquals(rows, String.join("/", json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList()));
		assertEquals(JsonParser.parseString("{\"X\": \"good-old-times:woven_silk\"}"), json.get("key"));
		JsonElement id = new JsonPrimitive(NS + "apiarist_" + piece);
		assertTrue(ForestryDataTest.read(DATA.resolve("tags/item/apiarist_armor.json")).getAsJsonArray("values").contains(id));
		assertTrue(ForestryDataTest.read(Path.of("src/main/generated/data/minecraft/tags/item/" + part + "_armor.json")).getAsJsonArray("values")
				.contains(id));
	}

	@Test
	void armourLooks() throws IOException {
		assertEquals(4, ForestryDataTest.read(DATA.resolve("tags/item/apiarist_armor.json")).getAsJsonArray("values").size());
		assertEquals(JsonParser.parseString("""
				{"humanoid": [{"texture": "good-old-times:apiarist"}], "humanoid_leggings": [{"texture": "good-old-times:apiarist"}]}"""),
				ForestryDataTest.read(ASSETS.resolve("equipment/apiarist.json")).get("layers"));
	}

	/** Seven files; the scoop is the root and the parent of the others, and both languages name them all. */
	@Test
	void sevenBeeAdvancements() throws IOException {
		Map<String, String> speciesOfIcon = Map.of("first_bee", "forest", "tropical_bee", "tropical", "wintry_bee", "wintry", "modest_bee", "modest",
				"ended_bee", "ended", "valiant_bee", "valiant");
		Path folder = DATA.resolve("advancement/forestry/bees");
		Set<String> names;
		try (Stream<Path> files = Files.list(folder)) {
			names = files.map(file -> file.getFileName().toString().replace(".json", "")).collect(Collectors.toSet());
		}
		Set<String> expected = new HashSet<>(speciesOfIcon.keySet());
		expected.add("craft_scoop");
		assertEquals(expected, names);
		for (String name : names) {
			JsonObject json = ForestryDataTest.read(folder.resolve(name + ".json"));
			JsonObject display = json.getAsJsonObject("display");
			for (String part : List.of("title", "description")) {
				String key = "advancements.good-old-times.forestry.bees." + name + "." + part;
				assertEquals(key, display.getAsJsonObject(part).get("translate").getAsString());
				for (String lang : List.of("en_us", "pt_br")) {
					assertTrue(ForestryDataTest.read(LANG.resolve(lang + ".json")).has(key), lang + " " + key);
				}
			}
			assertEquals(name.equals("ended_bee"), display.has("frame") && display.get("frame").getAsString().equals("challenge"), name);
			if (name.equals("craft_scoop")) {
				assertFalse(json.has("parent"));
				JsonObject crafted = json.getAsJsonObject("criteria").getAsJsonObject("crafted");
				assertEquals("minecraft:recipe_crafted", crafted.get("trigger").getAsString());
				assertTrue(crafted.get("conditions").toString().contains("\"good-old-times:scoop\""), crafted.toString());
				assertTrue(Files.isRegularFile(DATA.resolve("recipe/scoop.json")));
			} else {
				assertEquals(NS + "forestry/bees/craft_scoop", json.get("parent").getAsString());
				assertEquals("minecraft:impossible", json.getAsJsonObject("criteria").getAsJsonObject("done").get("trigger").getAsString());
				assertEquals(NS + "bee_queen", display.getAsJsonObject("icon").get("id").getAsString());
				assertTrue(display.getAsJsonObject("icon").toString().contains(speciesOfIcon.get(name)), name);
			}
		}
	}

	/** In the world only the renderer draws the chest; the item is one box over the chest's sheet. */
	@Test
	void chestModels() throws IOException {
		assertFalse(ForestryDataTest.read(ASSETS.resolve("models/block/apiarist_chest_particle.json")).has("elements"));
		JsonObject whole = ForestryDataTest.read(ASSETS.resolve("models/block/apiarist_chest.json"));
		assertEquals(NS + "block/apiarist_chest_base", whole.getAsJsonObject("textures").get("base").getAsString());
		assertEquals(1, whole.getAsJsonArray("elements").size());
		assertEquals(6, whole.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces").size());
	}

	@Test
	void chestDropsItselfToAPickaxe() throws IOException {
		JsonObject pool = ForestryDataTest.read(DATA.resolve("loot_table/blocks/apiarist_chest.json")).getAsJsonArray("pools").get(0).getAsJsonObject();
		assertEquals(NS + "apiarist_chest", pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
		assertEquals(1, ForestryDataTest.read(Path.of("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json")).getAsJsonArray("values")
				.asList().stream().filter(value -> value.getAsString().equals(NS + "apiarist_chest")).count());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '"', value = {
			"block.good-old-times.apiarist_chest | Apiarist's Chest | Baú do Apicultor",
			"container.good-old-times.apiarist_chest | Apiarist's Chest | Baú do Apicultor",
			"item.good-old-times.apiarist_helmet | Apiarist's Helmet | Capacete do Apicultor",
			"item.good-old-times.apiarist_chestplate | Apiarist's Chestplate | Peitoral do Apicultor",
			"item.good-old-times.apiarist_leggings | Apiarist's Leggings | Calças do Apicultor",
			"item.good-old-times.apiarist_boots | Apiarist's Boots | Botas do Apicultor"})
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, ForestryDataTest.read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, ForestryDataTest.read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}
}
