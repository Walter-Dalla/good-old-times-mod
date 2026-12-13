package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the mining data written by {@code runDatagen} and the lang files as plain JSON: what the
 * pump drops (a machine casing, as {@code docs/modpack/industrialcraft-2-mineracao.md} and the
 * other machines), its block state and models, and both names. No game class is loaded.
 */
class Ic2MiningDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";
	private static final String PUMP = "ic2_pump";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	@Test
	void pumpDropsAMachineCasing() throws IOException {
		JsonArray pools = read(DATA.resolve("loot_table/blocks/" + PUMP + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + "machine_block", entries.get(0).getAsJsonObject().get("name").getAsString());
	}

	@Test
	void pumpHasFacingModelsAndNames() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + PUMP + ".json")).getAsJsonObject("variants");
		assertEquals(8, variants.size(), "variants");
		assertEquals(NS + "block/" + PUMP, variants.getAsJsonObject("active=false,facing=north").get("model").getAsString());
		assertEquals(NS + "block/" + PUMP + "_active", variants.getAsJsonObject("active=true,facing=south").get("model").getAsString());
		assertEquals(180, variants.getAsJsonObject("active=true,facing=south").get("y").getAsInt());
		for (String look : List.of("", "_active")) {
			JsonObject textures = read(ASSETS.resolve("models/block/" + PUMP + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "block/" + PUMP + "_front" + look, textures.get("north").getAsString(), look);
			assertEquals(NS + "block/" + PUMP + "_side" + look, textures.get("east").getAsString(), look);
		}
		JsonObject item = read(ASSETS.resolve("items/" + PUMP + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + PUMP, item.get("model").getAsString());
		assertEquals("Pump", name("block.good-old-times." + PUMP, "en_us"));
		assertEquals("Bomba", name("block.good-old-times." + PUMP, "pt_br"));
	}
}
