package com.goodoldtimes.enderstorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the EnderStorage data written by {@code runDatagen} and the lang files as plain files: the
 * chest's loot table keeps its frequency, and its names. No game class is loaded.
 */
class EnderStorageDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String CHEST_KEY = "block.good-old-times.ender_chest";
	private static final String POUCH_KEY = "item.good-old-times.ender_pouch";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** One pool, one entry: the chest itself, with a {@code copy_components} that includes the frequency. */
	@Test
	void chestDropsItselfWithItsFrequency() throws IOException {
		JsonObject table = read(DATA.resolve("loot_table/blocks/ender_chest.json"));
		assertEquals("minecraft:block", table.get("type").getAsString());
		JsonArray pools = table.getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("good-old-times:ender_chest", entry.get("name").getAsString());
		JsonObject copy = modifier(entry, "minecraft:copy_components");
		assertEquals("block_entity", copy.get("source").getAsString());
		boolean frequency = false;
		for (JsonElement id : copy.getAsJsonArray("include")) {
			frequency |= id.getAsString().equals("good-old-times:ender_frequency");
		}
		assertTrue(frequency, "the frequency is not copied: " + copy);
	}

	@Test
	void chestNames() throws IOException {
		assertEquals("Ender Chest", read(LANG.resolve("en_us.json")).get(CHEST_KEY).getAsString());
		assertEquals("Baú do Ender", read(LANG.resolve("pt_br.json")).get(CHEST_KEY).getAsString());
	}

	@Test
	void pouchNames() throws IOException {
		assertEquals("Ender Pouch", read(LANG.resolve("en_us.json")).get(POUCH_KEY).getAsString());
		assertEquals("Bolsa do Ender", read(LANG.resolve("pt_br.json")).get(POUCH_KEY).getAsString());
	}

	/** The entry's modifier of {@code type}, whether the entry has one modifier or a list. */
	private static JsonObject modifier(JsonObject entry, String type) {
		JsonElement modifiers = entry.get("modifier");
		assertTrue(modifiers != null, "no modifier: " + entry);
		JsonArray list = modifiers.isJsonArray() ? modifiers.getAsJsonArray() : new JsonArray();
		if (!modifiers.isJsonArray()) {
			list.add(modifiers);
		}
		for (JsonElement modifier : list) {
			if (modifier.getAsJsonObject().get("type").getAsString().equals(type)) {
				return modifier.getAsJsonObject();
			}
		}
		throw new AssertionError("no " + type + " in " + entry);
	}
}
