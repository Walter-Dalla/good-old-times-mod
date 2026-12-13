package com.goodoldtimes.advancedmachines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the Advanced Machines data written by {@code runDatagen} as plain JSON
 * (addons-chests-15): both looks of each machine for the four facings, the casing each one drops,
 * the pickaxe tag and the dust's flat item model. No game class is loaded.
 */
class AdvancedMachinesDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path MINEABLE = Path.of("src/main/generated/data/minecraft/tags/block/mineable");
	private static final String NS = "good-old-times:";
	private static final List<String> MACHINES = List.of("rotary_macerator", "singularity_compressor", "centrifuge_extractor");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** Facing and the y turn the block state gives it (the model's front looks north). */
	@ParameterizedTest
	@CsvSource({"north,0", "east,90", "south,180", "west,270"})
	void everyFacingHasBothLooks(String facing, int y) throws IOException {
		for (String id : MACHINES) {
			JsonObject variants = read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
			assertEquals(8, variants.size(), id + " variants");
			for (String look : List.of("", "_active")) {
				JsonObject variant = variants.getAsJsonObject("active=" + !look.isEmpty() + ",facing=" + facing);
				assertEquals(NS + "block/" + id + look, variant.get("model").getAsString(), id + " " + facing + look);
				assertEquals(y, variant.has("y") ? variant.get("y").getAsInt() : 0, id + " " + facing + look);
				JsonObject textures = read(ASSETS.resolve("models/block/" + id + look + ".json")).getAsJsonObject("textures");
				assertEquals(NS + "block/" + id + "_front" + look, textures.get("north").getAsString(), id + look);
				assertEquals(NS + "block/" + id + "_side" + look, textures.get("east").getAsString(), id + look);
			}
		}
	}

	@Test
	void machinesDropTheAdvancedCasing() throws IOException {
		for (String id : MACHINES) {
			JsonArray pools = read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
			assertEquals(1, pools.size(), id);
			JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
			assertEquals(1, entries.size(), id);
			assertEquals(NS + "advanced_machine_block", entries.get(0).getAsJsonObject().get("name").getAsString(), id);
		}
	}

	@Test
	void pickaxeTagHoldsTheThreeMachines() throws IOException {
		List<String> values = new ArrayList<>();
		read(MINEABLE.resolve("pickaxe.json")).getAsJsonArray("values").forEach(value -> values.add(value.getAsString()));
		for (String id : MACHINES) {
			assertTrue(values.contains(NS + id), id + " not in mineable/pickaxe");
		}
	}

	@Test
	void itemModels() throws IOException {
		for (String id : MACHINES) {
			assertEquals(NS + "block/" + id, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
		}
		assertEquals(NS + "item/refined_iron_dust",
				read(ASSETS.resolve("items/refined_iron_dust.json")).getAsJsonObject("model").get("model").getAsString());
		assertEquals("minecraft:item/generated", read(ASSETS.resolve("models/item/refined_iron_dust.json")).get("parent").getAsString());
		assertEquals(NS + "item/refined_iron_dust",
				read(ASSETS.resolve("models/item/refined_iron_dust.json")).getAsJsonObject("textures").get("layer0").getAsString());
	}
}
