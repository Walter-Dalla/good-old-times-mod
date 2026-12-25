package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the data of the interdiction torch written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class Ee2TorchDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");
	private static final String ID = "good-old-times:interdiction_torch";

	@Test
	void bothLanguagesHaveTheName() throws IOException {
		String key = "block.good-old-times.interdiction_torch";
		assertEquals("Interdiction Torch", read(RESOURCES.resolve("lang/en_us.json")).get(key).getAsString());
		assertEquals("Tocha de Interdição", read(RESOURCES.resolve("lang/pt_br.json")).get(key).getAsString());
	}

	/** EEMaps.java:1227-1230. */
	@Test
	void recipeIsTheOriginalOne() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/interdiction_torch.json"));
		assertEquals(JsonParser.parseString("[\"TDT\", \"DPD\", \"GGG\"]"), recipe.get("pattern"));
		assertEquals(JsonParser.parseString("""
				{"T": "minecraft:redstone_torch", "D": "minecraft:diamond", "P": "good-old-times:philosophers_stone",
				"G": "minecraft:glowstone_dust"}"""), recipe.get("key"));
		assertEquals(JsonParser.parseString("{\"id\": \"" + ID + "\", \"count\": 2}"), recipe.get("result"));
	}

	/** The torch on a wall has no loot of its own: its block points to this one. */
	@Test
	void itDropsItself() throws IOException {
		JsonObject loot = read(DATA.resolve("loot_table/blocks/interdiction_torch.json"));
		JsonObject entry = loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
		assertEquals(ID, entry.get("name").getAsString());
		assertFalse(Files.exists(DATA.resolve("loot_table/blocks/interdiction_wall_torch.json")));
	}

	@Test
	void bothFormsHaveTheTorchModelsAndTheItemIsFlat() throws IOException {
		assertEquals("minecraft:block/template_torch", read(ASSETS.resolve("models/block/interdiction_torch.json")).get("parent").getAsString());
		assertEquals("minecraft:block/template_torch_wall", read(ASSETS.resolve("models/block/interdiction_wall_torch.json")).get("parent").getAsString());
		assertEquals(4, read(ASSETS.resolve("blockstates/interdiction_wall_torch.json")).getAsJsonObject("variants").size());
		assertEquals("minecraft:item/generated", read(ASSETS.resolve("models/item/interdiction_torch.json")).get("parent").getAsString());
		assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/block/interdiction_torch.png")));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
