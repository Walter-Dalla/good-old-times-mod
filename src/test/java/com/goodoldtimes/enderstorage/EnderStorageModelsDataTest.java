package com.goodoldtimes.enderstorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the EnderStorage item models written by {@code runDatagen} as plain files: the chest item
 * is drawn by its special model renderer. No game class is loaded.
 */
class EnderStorageModelsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path ITEMS = ASSETS.resolve("items");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** A special model whose renderer is {@code good-old-times:ender_chest}, over a base model that exists. */
	@Test
	void chestItemIsDrawnAsTheChest() throws IOException {
		JsonObject model = read(ITEMS.resolve("ender_chest.json")).getAsJsonObject("model");
		assertEquals("minecraft:special", model.get("type").getAsString());
		assertEquals("good-old-times:ender_chest", model.getAsJsonObject("model").get("type").getAsString());
		String base = model.get("base").getAsString();
		assertTrue(base.startsWith("good-old-times:"), base);
		assertTrue(Files.isRegularFile(ASSETS.resolve("models/" + base.substring("good-old-times:".length()) + ".json")), base);
	}
}
