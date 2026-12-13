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

	private static JsonObject json(String text) {
		return JsonParser.parseString(text).getAsJsonObject();
	}

	@Test
	void miningPipeRecipeAndModelsAreWritten() throws IOException {
		assertEquals(json("""
				{"type": "minecraft:crafting_shaped",
				 "key": {"I": "#c:ingots/refined_iron", "T": "good-old-times:treetap"},
				 "pattern": ["I I", "I I", "ITI"],
				 "result": {"count": 8, "id": "good-old-times:ic2_mining_pipe"}}"""),
				read(DATA.resolve("recipe/ic2_mining_pipe.json")));
		assertEquals(json("""
				{"parent": "minecraft:block/fence_post", "textures": {"texture": "good-old-times:block/ic2_mining_pipe"}}"""),
				read(ASSETS.resolve("models/block/ic2_mining_pipe_post.json")));
		assertEquals(json("""
				{"variants": {"": {"model": "good-old-times:block/ic2_mining_pipe_post"}}}"""),
				read(ASSETS.resolve("blockstates/ic2_mining_pipe.json")));
		assertEquals(json("""
				{"model": {"type": "minecraft:model", "model": "good-old-times:block/ic2_mining_pipe_post"}}"""),
				read(ASSETS.resolve("items/ic2_mining_pipe.json")));
		assertEquals(json("""
				{"variants": {"": {"model": "good-old-times:block/ic2_mining_pipe_tip"}}}"""),
				read(ASSETS.resolve("blockstates/ic2_mining_pipe_tip.json")));
		assertEquals(json("""
				{"parent": "minecraft:block/cube_all", "textures": {"all": "good-old-times:block/ic2_mining_pipe_tip"}}"""),
				read(ASSETS.resolve("models/block/ic2_mining_pipe_tip.json")));
		for (String block : List.of("ic2_mining_pipe", "ic2_mining_pipe_tip")) {
			JsonArray entries = read(DATA.resolve("loot_table/blocks/" + block + ".json")).getAsJsonArray("pools")
					.get(0).getAsJsonObject().getAsJsonArray("entries");
			assertEquals(1, entries.size(), block);
			assertEquals(NS + "ic2_mining_pipe", entries.get(0).getAsJsonObject().get("name").getAsString(), block);
		}
		assertTrue(Files.notExists(ASSETS.resolve("items/ic2_mining_pipe_tip.json")), "the tip has an item");
		assertEquals("Mining Pipe", name("block.good-old-times.ic2_mining_pipe", "en_us"));
		assertEquals("Cano de mineração", name("block.good-old-times.ic2_mining_pipe", "pt_br"));
		assertEquals("Mining Pipe Tip", name("block.good-old-times.ic2_mining_pipe_tip", "en_us"));
		assertEquals("Ponta do cano de mineração", name("block.good-old-times.ic2_mining_pipe_tip", "pt_br"));
	}

	@Test
	void pumpRecipeIsWritten() throws IOException {
		assertEquals(json("""
				{"type": "minecraft:crafting_shaped",
				 "key": {"C": "good-old-times:electronic_circuit", "M": "good-old-times:machine_block",
				         "P": "good-old-times:ic2_mining_pipe", "T": "good-old-times:treetap", "c": "good-old-times:empty_cell"},
				 "pattern": ["cCc", "cMc", "PTP"],
				 "result": {"id": "good-old-times:ic2_pump"}}"""),
				read(DATA.resolve("recipe/ic2_pump.json")));
	}
}
