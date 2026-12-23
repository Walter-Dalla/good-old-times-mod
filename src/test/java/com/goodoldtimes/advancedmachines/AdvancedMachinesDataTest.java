package com.goodoldtimes.advancedmachines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the Advanced Machines data written by {@code runDatagen} as plain JSON
 * (addons-chests-15, -22): both looks of each machine for the four facings, the casing each one
 * drops, the pickaxe tag, the dust's flat item model and the recipes of 4.1. No game class is loaded.
 */
class AdvancedMachinesDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path MINEABLE = Path.of("src/main/generated/data/minecraft/tags/block/mineable");
	private static final Path GENERATED_DATA = Path.of("src/main/generated/data");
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
			}
		}
	}

	/** Asserts the texture of each face of a model whose front looks north; {@code faces} as down, up, south, north, west, east. */
	private static void assertFaces(String id, String look, String faces) throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/" + id + look + ".json")).getAsJsonObject("textures");
		String[] names = faces.split(" ");
		List<String> sides = List.of("down", "up", "south", "north", "west", "east");
		assertEquals(sides.size(), names.length, faces);
		for (int i = 0; i < names.length; i++) {
			assertEquals(NS + "block/" + id + "_" + names[i], textures.get(sides.get(i)).getAsString(), id + look + " " + sides.get(i));
		}
	}

	/** The tiles of the original sheet, one per face (down, up, south, north, west, east), idle and working. */
	@ParameterizedTest
	@CsvSource({
		"rotary_macerator, bottom top side front side side, bottom top_on side front side side",
		"singularity_compressor, bottom top side front side side, bottom top side front_on side side",
		"centrifuge_extractor, bottom top side front side side, bottom top side_on front_on side_on side_on"})
	void machineHasATextureForEachFace(String id, String idle, String working) throws IOException {
		assertFaces(id, "", idle);
		assertFaces(id, "_active", working);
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

	/** The R of {@code RRR / RMR / RAR} and the IC2 machine M, per machine; A is always the advanced casing. */
	private static final Map<String, List<String>> MACHINE_RECIPES = Map.of(
			"rotary_macerator", List.of("#c:ingots/refined_iron", NS + "macerator"),
			"singularity_compressor", List.of("minecraft:obsidian", NS + "compressor"),
			"centrifuge_extractor", List.of(NS + "electrolyzed_water_cell", NS + "extractor"));

	@Test
	void recipesMatchTheTable() throws IOException {
		for (String id : MACHINES) {
			JsonObject recipe = read(DATA.resolve("recipe/" + id + ".json"));
			assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), id);
			List<String> pattern = new ArrayList<>();
			recipe.getAsJsonArray("pattern").forEach(row -> pattern.add(row.getAsString()));
			assertEquals(List.of("RRR", "RMR", "RAR"), pattern, id);
			JsonObject key = recipe.getAsJsonObject("key");
			assertEquals(3, key.size(), id + " key");
			assertEquals(MACHINE_RECIPES.get(id).get(0), key.get("R").getAsString(), id + " R");
			assertEquals(MACHINE_RECIPES.get(id).get(1), key.get("M").getAsString(), id + " M");
			assertEquals(NS + "advanced_machine_block", key.get("A").getAsString(), id + " A");
			JsonObject result = recipe.getAsJsonObject("result");
			assertEquals(NS + id, result.get("id").getAsString(), id);
			assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, id + " count");
		}
		for (String method : List.of("smelting", "blasting")) {
			JsonObject recipe = read(DATA.resolve("recipe/refined_iron_ingot_from_" + method + "_refined_iron_dust.json"));
			assertEquals("minecraft:" + method, recipe.get("type").getAsString(), method);
			assertEquals(NS + "refined_iron_dust", recipe.get("ingredient").getAsString(), method);
			assertEquals(NS + "refined_iron_ingot", recipe.getAsJsonObject("result").get("id").getAsString(), method);
			assertEquals(method.equals("smelting") ? 200 : 100, recipe.get("cookingtime").getAsInt(), method);
			assertTrue(!recipe.has("experience") || recipe.get("experience").getAsFloat() == 0.0F, method + " experience");
		}
	}

	/** Only the three recipes above make one of the machines, in any namespace and recipe type. */
	@Test
	void noOtherRecipeMakesAMachine() throws IOException {
		Set<String> machines = new TreeSet<>();
		MACHINES.forEach(id -> machines.add(NS + id));
		List<Path> files = new ArrayList<>();
		try (Stream<Path> all = Files.walk(GENERATED_DATA)) {
			all.filter(path -> GENERATED_DATA.relativize(path).getNameCount() > 2
					&& GENERATED_DATA.relativize(path).getName(1).toString().equals("recipe") && path.toString().endsWith(".json"))
					.forEach(files::add);
		}
		Set<String> making = new TreeSet<>();
		for (Path file : files) {
			JsonObject json = read(file);
			if (json.has("result") && json.get("result").isJsonObject() && json.getAsJsonObject("result").has("id")
					&& machines.contains(json.getAsJsonObject("result").get("id").getAsString())) {
				making.add(GENERATED_DATA.relativize(file).toString().replace('\\', '/'));
			}
		}
		Set<String> expected = new TreeSet<>();
		MACHINES.forEach(id -> expected.add("good-old-times/recipe/" + id + ".json"));
		assertEquals(expected, making);
	}
}
