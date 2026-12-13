package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the explosives' data written by {@code runDatagen} as plain files: the recipes of
 * {@code docs/modpack/industrialcraft-2-explosivos.md} § Receitas, the loot tables, the models and
 * the dispenser data; and the mass fabricator's sounds in the code. No game class is loaded.
 */
class Ic2ExplosivesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path CODE = Path.of("src/main/java/com/goodoldtimes/ic2");
	private static final String NS = "good-old-times:";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** A shaped recipe as its rows, its key and its result. */
	private static void assertShaped(String name, List<String> pattern, Map<String, String> key, String result, int count) throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + name + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), name);
		List<String> rows = new ArrayList<>();
		recipe.getAsJsonArray("pattern").forEach(row -> rows.add(row.getAsString()));
		assertEquals(pattern, rows, name);
		Map<String, String> keys = new TreeMap<>();
		recipe.getAsJsonObject("key").entrySet().forEach(entry -> keys.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(new TreeMap<>(key), keys, name);
		JsonObject out = recipe.getAsJsonObject("result");
		assertEquals(NS + result, out.get("id").getAsString(), name);
		assertEquals(count, out.has("count") ? out.get("count").getAsInt() : 1, name);
	}

	@Test
	void recipesAreTheModpackOnes() throws IOException {
		assertShaped("industrial_tnt", List.of("FFF", "TTT", "FFF"), Map.of("F", "minecraft:flint", "T", "minecraft:tnt"), "industrial_tnt", 4);
		assertShaped("industrial_tnt_columns", List.of("FTF", "FTF", "FTF"), Map.of("F", "minecraft:flint", "T", "minecraft:tnt"),
				"industrial_tnt", 4);
		assertShaped("nuke", List.of("GUG", "UGU", "GUG"), Map.of("G", "minecraft:gunpowder", "U", NS + "uranium_ingot"), "nuke", 1);
		assertShaped("dynamite", List.of("S", "T"), Map.of("S", "minecraft:string", "T", NS + "industrial_tnt"), "dynamite", 8);
		assertShaped("sticky_dynamite", List.of("DDD", "DRD", "DDD"), Map.of("D", NS + "dynamite", "R", NS + "sticky_resin"), "sticky_dynamite", 8);
		assertShaped("dynamite_remote_control", List.of(" c ", "GCG", "TTT"), Map.of("c", NS + "copper_cable", "G", "minecraft:glowstone_dust",
				"C", NS + "electronic_circuit", "T", "minecraft:tnt"), "dynamite_remote_control", 1);
		assertShaped("dynamite_remote_control_from_tin", List.of(" C ", "TLT", " F "), Map.of("C", NS + "copper_cable", "T", "#c:ingots/tin",
				"L", "minecraft:lapis_lazuli", "F", NS + "frequency_transmitter"), "dynamite_remote_control", 1);
	}

	@Test
	void tntAndNukeDropThemselvesAndDynamiteNothing() throws IOException {
		for (String block : List.of("industrial_tnt", "nuke")) {
			JsonArray pools = read(DATA.resolve("loot_table/blocks/" + block + ".json")).getAsJsonArray("pools");
			assertEquals(1, pools.size(), block);
			JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
			assertEquals(NS + block, entries.get(0).getAsJsonObject().get("name").getAsString(), block);
		}
		for (String block : List.of("dynamite", "dynamite_remote")) {
			JsonObject table = read(DATA.resolve("loot_table/blocks/" + block + ".json"));
			assertEquals("minecraft:block", table.get("type").getAsString(), block);
			assertFalse(table.has("pools") && !table.getAsJsonArray("pools").isEmpty(), block + " drops something");
		}
	}

	@Test
	void blockModels() throws IOException {
		for (String block : List.of("industrial_tnt", "nuke")) {
			JsonObject model = read(ASSETS.resolve("models/block/" + block + ".json"));
			assertEquals("minecraft:block/cube_bottom_top", model.get("parent").getAsString(), block);
			assertEquals(NS + "block/" + block + "_side", model.getAsJsonObject("textures").get("side").getAsString(), block);
		}
		for (String block : List.of("dynamite", "dynamite_remote")) {
			JsonObject floor = read(ASSETS.resolve("models/block/" + block + ".json"));
			assertEquals("minecraft:block/template_torch", floor.get("parent").getAsString(), block);
			assertEquals(NS + "block/" + block, floor.getAsJsonObject("textures").get("torch").getAsString(), block);
			JsonObject wall = read(ASSETS.resolve("models/block/" + block + "_wall.json"));
			assertEquals("minecraft:block/template_torch_wall", wall.get("parent").getAsString(), block);
			JsonObject variants = read(ASSETS.resolve("blockstates/" + block + ".json")).getAsJsonObject("variants");
			assertEquals(Map.of("support=down", 0, "support=west", 0, "support=north", 90, "support=east", 180, "support=south", 270),
					rotations(variants), block);
			assertEquals(NS + "block/" + block, variants.getAsJsonObject("support=down").get("model").getAsString(), block);
			assertEquals(NS + "block/" + block + "_wall", variants.getAsJsonObject("support=east").get("model").getAsString(), block);
		}
	}

	private static Map<String, Integer> rotations(JsonObject variants) {
		Map<String, Integer> rotations = new TreeMap<>();
		for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
			JsonObject value = variant.getValue().getAsJsonObject();
			rotations.put(variant.getKey(), value.has("y") ? value.get("y").getAsInt() : 0);
		}
		return rotations;
	}

	@Test
	void itemModelsAreFlat() throws IOException {
		for (String item : List.of("dynamite", "sticky_dynamite", "dynamite_remote_control")) {
			JsonObject model = read(ASSETS.resolve("items/" + item + ".json")).getAsJsonObject("model");
			assertEquals(NS + "item/" + item, model.get("model").getAsString(), item);
			JsonObject flat = read(ASSETS.resolve("models/item/" + item + ".json"));
			assertEquals("minecraft:item/generated", flat.get("parent").getAsString(), item);
			assertEquals(NS + "item/" + item, flat.getAsJsonObject("textures").get("layer0").getAsString(), item);
		}
		for (String block : List.of("industrial_tnt", "nuke")) {
			assertEquals(NS + "block/" + block, read(ASSETS.resolve("items/" + block + ".json")).getAsJsonObject("model").get("model").getAsString());
		}
	}

	@Test
	void dispenserThrowsDynamite() throws IOException {
		Path file = DATA.resolve("dispense_behavior/dynamite.json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		JsonArray behaviours;
		try (Reader reader = Files.newBufferedReader(file)) {
			behaviours = JsonParser.parseReader(reader).getAsJsonArray();
		}
		assertEquals(1, behaviours.size());
		assertEquals(NS + "throw_dynamite", behaviours.get(0).getAsJsonObject().get("type").getAsString());
	}

	@Test
	void massFabricatorHasItsSounds() throws IOException {
		String sounds = Files.readString(CODE.resolve("Ic2Sounds.java"));
		assertTrue(Pattern.compile("(?m)^\\s*blockLoop\\(Ic2Machines\\.MASS_FABRICATOR,").matcher(sounds).find(), "no loop for the mass fabricator");
		int at = sounds.indexOf("blockLoop(Ic2Machines.MASS_FABRICATOR,");
		String call = sounds.substring(at, sounds.indexOf(";", at));
		assertTrue(call.contains("isActive(state)"), call);
		assertTrue(call.contains("MachineBlock.Fabricator.SCRAP"), call);
		assertTrue(call.contains("List.of(Ic2Sounds.MASS_FAB_LOOP, Ic2Sounds.MASS_FAB_SCRAP_SOLO)"), call);
		assertTrue(call.contains(": List.of(Ic2Sounds.MASS_FAB_LOOP)"), call);
		String fabricator = Files.readString(CODE.resolve("MassFabricatorBlockEntity.java"));
		assertTrue(fabricator.contains("setValue(MachineBlock.ACTIVE, active).setValue(MachineBlock.Fabricator.SCRAP, scrap)"),
				"the block entity no longer sets the states the loops read");
	}
}
