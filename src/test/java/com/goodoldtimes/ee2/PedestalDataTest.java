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

/** Reads the data of the pedestal written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class PedestalDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");
	private static final String ID = "good-old-times:dark_matter_pedestal";

	@Test
	void bothLanguagesHaveTheNames() throws IOException {
		JsonObject english = read(RESOURCES.resolve("lang/en_us.json"));
		JsonObject portuguese = read(RESOURCES.resolve("lang/pt_br.json"));
		assertEquals("DM Pedestal", english.get("block.good-old-times.dark_matter_pedestal").getAsString());
		assertEquals("Pedestal de Matéria Escura", portuguese.get("block.good-old-times.dark_matter_pedestal").getAsString());
		assertEquals("Pedestal", english.get("container.good-old-times.dark_matter_pedestal").getAsString());
		assertEquals("Pedestal", portuguese.get("container.good-old-times.dark_matter_pedestal").getAsString());
	}

	/** EEMaps.java:1076. */
	@Test
	void recipeIsTheOriginalOne() throws IOException {
		JsonObject recipe = read(DATA.resolve("good-old-times/recipe/dark_matter_pedestal.json"));
		assertEquals(JsonParser.parseString("[\"RDR\", \"RDR\", \"DDD\"]"), recipe.get("pattern"));
		assertEquals(JsonParser.parseString("{\"R\": \"good-old-times:red_matter\", \"D\": \"good-old-times:dark_matter_block\"}"), recipe.get("key"));
		assertEquals(JsonParser.parseString("{\"id\": \"" + ID + "\"}"), recipe.get("result"));
	}

	@Test
	void itDropsItselfToAPickaxe() throws IOException {
		JsonObject loot = read(DATA.resolve("good-old-times/loot_table/blocks/dark_matter_pedestal.json"));
		JsonObject entry = loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
		assertEquals(ID, entry.get("name").getAsString());
		assertTrue(read(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json")).getAsJsonArray("values").contains(new JsonPrimitive(ID)));
	}

	/** mod_EE.java:542-580 and 587-601: three boxes in the world, two in a slot. */
	@Test
	void theItemHasOneBoxLessThanTheBlock() throws IOException {
		assertEquals(3, read(ASSETS.resolve("models/block/dark_matter_pedestal.json")).getAsJsonArray("elements").size());
		assertEquals(2, read(ASSETS.resolve("models/block/dark_matter_pedestal_item.json")).getAsJsonArray("elements").size());
		assertEquals(JsonParser.parseString("{\"type\": \"minecraft:model\", \"model\": \"good-old-times:block/dark_matter_pedestal_item\"}"),
				read(ASSETS.resolve("items/dark_matter_pedestal.json")).get("model"));
		assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/block/dark_matter_pedestal_side.png")));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
