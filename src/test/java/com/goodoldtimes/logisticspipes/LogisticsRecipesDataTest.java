package com.goodoldtimes.logisticspipes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads what {@code runDatagen} wrote for the crafting recipes of Logistics Pipes, as plain JSON. No game class is loaded. */
class LogisticsRecipesDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");

	private static final String GLASS = "minecraft:glass";
	private static final String TORCH = "minecraft:redstone_torch";
	private static final String REDSTONE = "minecraft:redstone";
	private static final String GLOWSTONE = "minecraft:glowstone_dust";
	private static final String LAPIS = "minecraft:lapis_lazuli";
	private static final String INK = "minecraft:ink_sac";
	private static final String YELLOW = "minecraft:yellow_dye";
	private static final String GREEN = "minecraft:green_dye";
	private static final String RED = "minecraft:red_dye";
	private static final String ORANGE = "minecraft:orange_dye";
	private static final String PURPLE = "minecraft:purple_dye";
	private static final String BUCKET = "minecraft:bucket";
	private static final String IRON = "minecraft:iron_ingot";
	private static final String GOLD = "minecraft:gold_ingot";
	private static final String NUGGET = "minecraft:gold_nugget";
	private static final String DIAMOND = "minecraft:diamond";
	private static final String DIAMOND_BLOCK = "minecraft:diamond_block";
	private static final String GOLD_BLOCK = "minecraft:gold_block";
	private static final String PAPER = "minecraft:paper";
	private static final String IRON_GEAR = "good-old-times:iron_gear";
	private static final String GOLD_GEAR = "good-old-times:gold_gear";
	private static final String DIAMOND_GEAR = "good-old-times:diamond_gear";
	private static final String CHIPSET = "good-old-times:redstone_chipset";
	private static final String IRON_CHIPSET = "good-old-times:redstone_iron_chipset";
	private static final String GOLD_CHIPSET = "good-old-times:redstone_golden_chipset";
	private static final String DIAMOND_CHIPSET = "good-old-times:redstone_diamond_chipset";
	private static final String DIAMOND_PIPE = "good-old-times:diamond_transport_pipe";
	private static final String PIPE = "good-old-times:basic_logistics_pipe";
	private static final String BLANK = "good-old-times:logistics_module_blank";
	private static final String EXTRACTOR = "good-old-times:logistics_module_extractor";

	/** One expected recipe: the file name (the result id or {@code <id>_from_chipset}), the result, the rows and the key. */
	private record Expected(String file, String result, int count, List<String> pattern, Map<String, String> key) {
	}

	private static Expected recipe(String file, String result, int count, List<String> pattern, String... pairs) {
		Map<String, String> key = new TreeMap<>();
		for (int i = 0; i < pairs.length; i += 2) {
			key.put(pairs[i], pairs[i + 1]);
		}
		return new Expected(file, "good-old-times:" + result, count, pattern, key);
	}

	private static final List<Expected> PIPES = List.of(
			recipe("basic_logistics_pipe", "basic_logistics_pipe", 8, List.of("grg", "GdG", "grg"),
					"g", GLASS, "r", TORCH, "G", GOLD_GEAR, "d", DIAMOND_PIPE),
			recipe("basic_logistics_pipe_from_chipset", "basic_logistics_pipe", 8, List.of("grg", "GdG", "grg"),
					"g", GLASS, "r", TORCH, "G", GOLD_CHIPSET, "d", DIAMOND_PIPE),
			recipe("request_logistics_pipe", "request_logistics_pipe", 1, List.of("gPg"), "g", GOLD_GEAR, "P", PIPE),
			recipe("request_logistics_pipe_from_chipset", "request_logistics_pipe", 1, List.of("gPg"), "g", GOLD_CHIPSET, "P", PIPE),
			recipe("provider_logistics_pipe", "provider_logistics_pipe", 1, List.of("d", "P"), "d", GLOWSTONE, "P", PIPE),
			recipe("crafting_logistics_pipe", "crafting_logistics_pipe", 1, List.of("dPd"), "d", GLOWSTONE, "P", PIPE),
			recipe("satellite_logistics_pipe", "satellite_logistics_pipe", 1, List.of("rPr"), "r", REDSTONE, "P", PIPE),
			recipe("supplier_logistics_pipe", "supplier_logistics_pipe", 1, List.of("lPl"), "l", LAPIS, "P", PIPE),
			recipe("builder_supplier_logistics_pipe", "builder_supplier_logistics_pipe", 1, List.of("iPy"),
					"i", INK, "y", YELLOW, "P", PIPE),
			recipe("liquid_supplier_logistics_pipe", "liquid_supplier_logistics_pipe", 1, List.of(" B ", "lPl", " B "),
					"B", BUCKET, "l", LAPIS, "P", PIPE));

	private static List<Expected> chassisAndTools() {
		List<Expected> table = new ArrayList<>();
		String[] ids = { "logistics_chassis_mk1", "logistics_chassis_mk2", "logistics_chassis_mk3", "logistics_chassis_mk4" };
		String[] materials = { REDSTONE, IRON, GOLD, DIAMOND };
		String[] chipsets = { CHIPSET, IRON_CHIPSET, GOLD_CHIPSET, DIAMOND_CHIPSET };
		for (int i = 0; i < ids.length; i++) {
			table.add(recipe(ids[i], ids[i], 1, List.of("iii", "iPi", "iii"), "i", materials[i], "P", PIPE));
			table.add(recipe(ids[i] + "_from_chipset", ids[i], 1, List.of(" i ", "iPi"), "i", chipsets[i], "P", PIPE));
		}
		table.add(recipe("logistics_chassis_mk5", "logistics_chassis_mk5", 1, List.of("gig", "iPi", "gig"),
				"i", DIAMOND_BLOCK, "g", GOLD_BLOCK, "P", PIPE));
		table.add(recipe("logistics_network_monitor", "logistics_network_monitor", 1, List.of("g g", " G ", " g "),
				"g", GOLD, "G", GOLD_GEAR));
		table.add(recipe("logistics_remote_orderer", "logistics_remote_orderer", 1, List.of("gg", "gg", "DD"),
				"g", GLASS, "D", DIAMOND_GEAR));
		return table;
	}

	private static final List<String> GEAR_ROWS = List.of("CGC", "rBr", "CrC");
	private static final List<String> CHIPSET_ROWS = List.of(" G ", "rBr", "CrC");

	private static void module(List<Expected> table, String id, String dye, String gear, String chipset) {
		String result = "logistics_module_" + id;
		table.add(recipe(result, result, 1, GEAR_ROWS, "C", dye, "G", gear, "r", REDSTONE, "B", BLANK));
		table.add(recipe(result + "_from_chipset", result, 1, CHIPSET_ROWS, "C", dye, "G", chipset, "r", REDSTONE, "B", BLANK));
	}

	private static List<Expected> modules() {
		List<Expected> table = new ArrayList<>();
		table.add(recipe("logistics_module_blank", "logistics_module_blank", 1, List.of("prp", "prp", "pgp"),
				"p", PAPER, "r", REDSTONE, "g", NUGGET));
		module(table, "item_sink", GREEN, IRON_GEAR, IRON_CHIPSET);
		module(table, "passive_supplier", RED, IRON_GEAR, IRON_CHIPSET);
		module(table, "extractor", LAPIS, IRON_GEAR, IRON_CHIPSET);
		module(table, "polymorphic_item_sink", ORANGE, IRON_GEAR, IRON_CHIPSET);
		module(table, "quick_sort", LAPIS, DIAMOND_GEAR, DIAMOND_CHIPSET);
		module(table, "provider", LAPIS, GOLD_GEAR, GOLD_CHIPSET);
		table.add(recipe("logistics_module_terminus", "logistics_module_terminus", 1, List.of("CGD", "rBr", "DrC"),
				"C", INK, "D", PURPLE, "G", IRON_GEAR, "r", REDSTONE, "B", BLANK));
		table.add(recipe("logistics_module_terminus_from_chipset", "logistics_module_terminus", 1, List.of(" G ", "rBr", "CrD"),
				"C", INK, "D", PURPLE, "G", IRON_CHIPSET, "r", REDSTONE, "B", BLANK));
		table.add(recipe("logistics_module_extractor_mk2", "logistics_module_extractor_mk2", 1, List.of("U", "B"),
				"U", GOLD_GEAR, "B", EXTRACTOR));
		table.add(recipe("logistics_module_extractor_mk2_from_chipset", "logistics_module_extractor_mk2", 1, List.of("U", "B"),
				"U", GOLD_CHIPSET, "B", EXTRACTOR));
		return table;
	}

	private static void check(List<Expected> table) throws IOException {
		for (Expected expected : table) {
			Path path = RECIPES.resolve(expected.file() + ".json");
			assertTrue(Files.isRegularFile(path), "missing " + path);
			JsonObject json;
			try (Reader reader = Files.newBufferedReader(path)) {
				json = JsonParser.parseReader(reader).getAsJsonObject();
			}
			assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), expected.file());
			List<String> pattern = new ArrayList<>();
			json.getAsJsonArray("pattern").forEach(row -> pattern.add(row.getAsString()));
			assertEquals(expected.pattern(), pattern, expected.file() + " pattern");
			Map<String, String> key = new TreeMap<>();
			json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
			assertEquals(expected.key(), key, expected.file() + " key");
			JsonObject result = json.getAsJsonObject("result");
			assertEquals(expected.result(), result.get("id").getAsString(), expected.file() + " result");
			int count = result.has("count") ? result.get("count").getAsInt() : 1;
			assertEquals(expected.count(), count, expected.file() + " count");
		}
	}

	@Test
	void pipeRecipes() throws IOException {
		assertEquals(10, PIPES.size());
		check(PIPES);
	}

	@Test
	void chassisAndToolRecipes() throws IOException {
		List<Expected> table = chassisAndTools();
		assertEquals(11, table.size());
		check(table);
	}

	@Test
	void moduleRecipes() throws IOException {
		List<Expected> table = modules();
		assertEquals(17, table.size());
		check(table);
	}

	@Test
	void exactlyTheThirtyEightRecipes() throws IOException {
		List<String> expected = new ArrayList<>();
		for (List<Expected> table : List.of(PIPES, chassisAndTools(), modules())) {
			table.forEach(recipe -> expected.add(recipe.file() + ".json"));
		}
		assertEquals(38, expected.size());
		assertEquals(38, expected.stream().distinct().count());
		List<String> found = new ArrayList<>();
		try (Stream<Path> files = Files.list(RECIPES)) {
			files.map(path -> path.getFileName().toString()).filter(name -> name.contains("logistics")).forEach(found::add);
		}
		expected.sort(null);
		found.sort(null);
		assertEquals(expected, found);
	}
}
