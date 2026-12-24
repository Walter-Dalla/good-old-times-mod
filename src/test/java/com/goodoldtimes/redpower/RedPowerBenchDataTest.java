package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the project table's files written by {@code runDatagen} as plain files, against
 * {@code docs/modpack/redpower-2-bancada.md}. No game class is loaded.
 */
class RedPowerBenchDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String TABLE = "good-old-times:project_table";

	@Test
	void theRecipeIsStoneOverACraftingTableAndAChestBetweenPlanks() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/project_table.json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(List.of("SSS", "WTW", "WCW"), recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		JsonObject key = recipe.getAsJsonObject("key");
		assertEquals(Set.of("S", "W", "T", "C"), key.keySet());
		assertEquals("minecraft:stone", key.get("S").getAsString());
		assertEquals("#minecraft:planks", key.get("W").getAsString());
		assertEquals("minecraft:crafting_table", key.get("T").getAsString());
		assertEquals("minecraft:chest", key.get("C").getAsString());
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(TABLE, result.get("id").getAsString());
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, "one table");
	}

	@Test
	void theBlockDropsItself() throws IOException {
		JsonObject loot = read(DATA.resolve("loot_table/blocks/project_table.json"));
		assertEquals(1, loot.getAsJsonArray("pools").size());
		JsonObject entry = loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
		assertEquals(TABLE, entry.get("name").getAsString());
	}

	@Test
	void everyFaceHasItsTextureAndTheStateTurnsTheFront() throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/project_table.json")).getAsJsonObject("textures");
		for (String face : List.of("top", "bottom", "front", "side")) {
			assertEquals("good-old-times:block/project_table_" + face, textures.get(face).getAsString());
			assertTrue(Files.exists(Path.of("src/main/resources/assets/good-old-times/textures/block/project_table_" + face + ".png")), face);
		}
		JsonObject variants = read(ASSETS.resolve("blockstates/project_table.json")).getAsJsonObject("variants");
		assertEquals(Set.of("facing=north", "facing=east", "facing=south", "facing=west"), variants.keySet());
	}

	@Test
	void theBlockAndTheScreenHaveNamesInBothLanguages() throws IOException {
		for (String key : List.of("block.good-old-times.project_table", "container.good-old-times.project_table")) {
			assertEquals("Project Table", read(LANG.resolve("en_us.json")).get(key).getAsString());
			assertEquals("Mesa de Projeto", read(LANG.resolve("pt_br.json")).get(key).getAsString());
		}
	}

	@Test
	void theAdvancementHangsFromTheRootAndIsEarnedByHavingTheTable() throws IOException {
		JsonObject advancement = read(DATA.resolve("advancement/redpower/project_table.json"));
		assertEquals("good-old-times:redpower/root", advancement.get("parent").getAsString());
		assertTrue(Files.exists(DATA.resolve("advancement/redpower/root.json")), "the root exists");
		JsonObject display = advancement.getAsJsonObject("display");
		assertEquals(TABLE, display.getAsJsonObject("icon").get("id").getAsString());
		assertEquals(Set.of("has"), advancement.getAsJsonObject("criteria").keySet());
		JsonObject has = advancement.getAsJsonObject("criteria").getAsJsonObject("has");
		assertEquals("minecraft:inventory_changed", has.get("trigger").getAsString());
		assertEquals(TABLE, has.getAsJsonObject("conditions").getAsJsonArray("items").get(0).getAsJsonObject().get("items").getAsString());
		assertText(display, "title", "Organised Workbench", "Bancada Organizada");
		assertText(display, "description", "Build a project table", "Construa uma mesa de projeto");
	}

	private static void assertText(JsonObject display, String part, String english, String portuguese) throws IOException {
		String key = "advancements.good-old-times.redpower.project_table." + part;
		assertEquals(key, display.getAsJsonObject(part).get("translate").getAsString());
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString());
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString());
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.exists(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
