package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/** Reads the data of the alchemical chest written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class Ee2ChestDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");
	private static final String ID = "good-old-times:alchemical_chest";

	@Test
	void bothLanguagesHaveTheName() throws IOException {
		String key = "block.good-old-times.alchemical_chest";
		assertEquals("Alchemical Chest", read(RESOURCES.resolve("lang/en_us.json")).get(key).getAsString());
		assertEquals("Baú Alquímico", read(RESOURCES.resolve("lang/pt_br.json")).get(key).getAsString());
	}

	/** EEMaps.java:1190-1212. */
	@Test
	void recipeIsTheOriginalOne() throws IOException {
		JsonObject recipe = read(DATA.resolve("good-old-times/recipe/alchemical_chest.json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(JsonParser.parseString("[\"LMH\", \"SDS\", \"ICI\"]"), recipe.get("pattern"));
		assertEquals(JsonParser.parseString("""
				{"L": "good-old-times:low_covalence_dust", "M": "good-old-times:medium_covalence_dust", "H": "good-old-times:high_covalence_dust",
				"S": "minecraft:stone", "D": "minecraft:diamond", "I": "minecraft:iron_ingot", "C": "minecraft:chest"}"""), recipe.get("key"));
		assertEquals(JsonParser.parseString("{\"id\": \"" + ID + "\"}"), recipe.get("result"));
	}

	@Test
	void itDropsItselfToAPickaxe() throws IOException {
		JsonObject loot = read(DATA.resolve("good-old-times/loot_table/blocks/alchemical_chest.json"));
		JsonObject entry = loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
		assertEquals(ID, entry.get("name").getAsString());
		assertTrue(read(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json")).getAsJsonArray("values").contains(new JsonPrimitive(ID)));
	}

	@Test
	void theBlockModelHasAParticleThatExists() throws IOException {
		assertTrue(Files.isRegularFile(ASSETS.resolve("blockstates/alchemical_chest.json")));
		assertTrue(Files.isRegularFile(ASSETS.resolve("items/alchemical_chest.json")));
		String particle = read(ASSETS.resolve("models/block/alchemical_chest.json")).getAsJsonObject("textures").get("particle").getAsString();
		assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/" + particle.substring(particle.indexOf(':') + 1) + ".png")), particle);
	}

	/** One model for every state: shining changes only the light. */
	@Test
	void theBlockStateDoesNotAskHowItIs() throws IOException {
		assertEquals(JsonParser.parseString("{\"\": {\"model\": \"good-old-times:block/alchemical_chest\"}}"),
				read(ASSETS.resolve("blockstates/alchemical_chest.json")).get("variants"));
	}

	/** The full cube of mod_EE.java:510-542, with the faces of TileAlchChest.java:812-818; the game's parent puts "side" on the other three. */
	@Test
	void theItemIsACubeWithTheSideUnderneath() throws IOException {
		assertEquals(JsonParser.parseString("{\"type\": \"minecraft:model\", \"model\": \"good-old-times:block/alchemical_chest_item\"}"),
				read(ASSETS.resolve("items/alchemical_chest.json")).get("model"));
		JsonObject model = read(ASSETS.resolve("models/block/alchemical_chest_item.json"));
		assertEquals("minecraft:block/orientable_with_bottom", model.get("parent").getAsString());
		assertEquals(JsonParser.parseString("""
				{"front": "good-old-times:block/alchemical_chest_front", "top": "good-old-times:block/alchemical_chest_top",
				"side": "good-old-times:block/alchemical_chest_side", "bottom": "good-old-times:block/alchemical_chest_side"}"""), model.get("textures"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
