package com.goodoldtimes.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads what {@code runDatagen} wrote for the silicon and gate blocks and items, and the two
 * language files, as plain JSON. No game class is loaded.
 */
class BuildCraftSiliconDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");

	/** The laser and the assembly table. */
	private static final List<String> BLOCKS = List.of("buildcraft_laser", "assembly_table");

	/** The 4 chipsets, the 4 wires and the 7 gates. */
	private static final List<String> ITEMS = List.of("redstone_chipset", "redstone_iron_chipset", "redstone_golden_chipset",
			"redstone_diamond_chipset", "red_pipe_wire", "blue_pipe_wire", "green_pipe_wire", "yellow_pipe_wire", "buildcraft_gate",
			"iron_and_gate", "iron_or_gate", "gold_and_gate", "gold_or_gate", "diamond_and_gate", "diamond_or_gate");

	private static JsonObject read(Path path) throws IOException {
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void everyBlockHasABlockStateAndAnItem() throws IOException {
		for (String block : BLOCKS) {
			read(ASSETS.resolve("blockstates/" + block + ".json"));
			read(ASSETS.resolve("items/" + block + ".json"));
			read(ASSETS.resolve("models/block/" + block + ".json"));
		}
	}

	/** Each of the 15 items points at a flat model of its own sprite. */
	@Test
	void everyItemHasAModel() throws IOException {
		for (String item : ITEMS) {
			assertEquals("good-old-times:item/" + item,
					read(ASSETS.resolve("items/" + item + ".json")).getAsJsonObject("model").get("model").getAsString(), item);
			JsonObject model = read(ASSETS.resolve("models/item/" + item + ".json"));
			assertEquals("minecraft:item/generated", model.get("parent").getAsString(), item);
			assertEquals("good-old-times:item/" + item, model.getAsJsonObject("textures").get("layer0").getAsString(), item);
			assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/good-old-times/textures/item/" + item + ".png")), item);
		}
	}

	/** The model and the x and y turns of each variant of a block state, by its property key. */
	private static Map<String, String> variants(String block) throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + block + ".json")).getAsJsonObject("variants");
		Map<String, String> map = new TreeMap<>();
		variants.entrySet().forEach(entry -> {
			JsonObject variant = entry.getValue().getAsJsonObject();
			map.put(entry.getKey(), variant.get("model").getAsString() + " x=" + (variant.has("x") ? variant.get("x").getAsInt() : 0)
					+ " y=" + (variant.has("y") ? variant.get("y").getAsInt() : 0));
		});
		return map;
	}

	/** The laser's top face is the one it emits from: the six facings turn a model whose top points up. */
	@Test
	void laserHasSixFacings() throws IOException {
		String model = "good-old-times:block/buildcraft_laser";
		assertEquals(Map.of("facing=up", model + " x=0 y=0", "facing=down", model + " x=180 y=0", "facing=north", model + " x=270 y=0",
				"facing=south", model + " x=90 y=0", "facing=east", model + " x=90 y=90", "facing=west", model + " x=90 y=270"),
				variants("buildcraft_laser"));
		JsonObject textures = read(ASSETS.resolve("models/block/buildcraft_laser.json")).getAsJsonObject("textures");
		assertEquals("good-old-times:block/buildcraft_laser_top", textures.get("top").getAsString());
		assertEquals("good-old-times:block/buildcraft_laser_bottom", textures.get("bottom").getAsString());
		assertEquals("good-old-times:block/buildcraft_laser_side", textures.get("side").getAsString());
	}

	/** The table is one box as high as its collision shape, 9 sixteenths. */
	@Test
	void assemblyTableIsALowBox() throws IOException {
		assertEquals(Map.of("", "good-old-times:block/assembly_table x=0 y=0"), variants("assembly_table"));
		JsonObject model = read(ASSETS.resolve("models/block/assembly_table.json"));
		JsonObject element = model.getAsJsonArray("elements").get(0).getAsJsonObject();
		assertEquals(List.of(0, 0, 0), element.getAsJsonArray("from").asList().stream().map(e -> e.getAsInt()).toList());
		assertEquals(List.of(16, AssemblyTableBlock.HEIGHT, 16), element.getAsJsonArray("to").asList().stream().map(e -> e.getAsInt()).toList());
		assertEquals(9, AssemblyTableBlock.HEIGHT);
		JsonObject textures = model.getAsJsonObject("textures");
		assertEquals("good-old-times:block/assembly_table_top", textures.get("top").getAsString());
		assertEquals("good-old-times:block/assembly_table_bottom", textures.get("bottom").getAsString());
		assertEquals("good-old-times:block/assembly_table_side", textures.get("side").getAsString());
	}

	/** One row of the assembly table: the recipe file (and the result), what it takes, its energy and the count it makes. */
	private record Assembly(String result, List<String> ingredients, int energy, int count) {
	}

	private static final String REDSTONE = "minecraft:redstone";
	private static final String IRON = "minecraft:iron_ingot";

	private static String mod(String path) {
		return "good-old-times:" + path;
	}

	/** The 15 assembly recipes of the silicon and gate areas, the 4 chipset ones included. */
	private static final List<Assembly> ASSEMBLY = List.of(
			new Assembly("redstone_chipset", List.of(REDSTONE), 10000, 1),
			new Assembly("redstone_iron_chipset", List.of(REDSTONE, IRON), 20000, 1),
			new Assembly("redstone_golden_chipset", List.of(REDSTONE, "minecraft:gold_ingot"), 40000, 1),
			new Assembly("redstone_diamond_chipset", List.of(REDSTONE, "minecraft:diamond"), 80000, 1),
			new Assembly("red_pipe_wire", List.of("minecraft:red_dye", REDSTONE, IRON), 500, 8),
			new Assembly("blue_pipe_wire", List.of("minecraft:lapis_lazuli", REDSTONE, IRON), 500, 8),
			new Assembly("green_pipe_wire", List.of("minecraft:green_dye", REDSTONE, IRON), 500, 8),
			new Assembly("yellow_pipe_wire", List.of("minecraft:yellow_dye", REDSTONE, IRON), 500, 8),
			new Assembly("buildcraft_gate", List.of(mod("redstone_chipset")), 20000, 1),
			new Assembly("iron_and_gate", List.of(mod("redstone_iron_chipset"), mod("red_pipe_wire")), 40000, 1),
			new Assembly("iron_or_gate", List.of(mod("redstone_iron_chipset"), mod("red_pipe_wire")), 40000, 1),
			new Assembly("gold_and_gate", List.of(mod("redstone_golden_chipset"), mod("red_pipe_wire"), mod("blue_pipe_wire")), 80000, 1),
			new Assembly("gold_or_gate", List.of(mod("redstone_golden_chipset"), mod("red_pipe_wire"), mod("blue_pipe_wire")), 80000, 1),
			new Assembly("diamond_and_gate", List.of(mod("redstone_diamond_chipset"), mod("red_pipe_wire"), mod("blue_pipe_wire"),
					mod("green_pipe_wire"), mod("yellow_pipe_wire")), 160000, 1),
			new Assembly("diamond_or_gate", List.of(mod("redstone_diamond_chipset"), mod("red_pipe_wire"), mod("blue_pipe_wire"),
					mod("green_pipe_wire"), mod("yellow_pipe_wire")), 160000, 1));

	/** The closed list of files under {@code recipe/assembly}, and each one's ingredients, energy and result. */
	@Test
	void assemblyRecipes() throws IOException {
		try (var files = Files.list(DATA.resolve("recipe/assembly"))) {
			assertEquals(ASSEMBLY.stream().map(row -> row.result() + ".json").sorted().toList(),
					files.map(file -> file.getFileName().toString()).sorted().toList());
		}
		for (Assembly row : ASSEMBLY) {
			JsonObject json = read(DATA.resolve("recipe/assembly/" + row.result() + ".json"));
			assertEquals("good-old-times:assembly", json.get("type").getAsString(), row.result());
			assertEquals(row.ingredients(), json.getAsJsonArray("ingredients").asList().stream().map(e -> e.getAsString()).toList(),
					row.result());
			assertEquals(row.energy(), json.get("energy").getAsInt(), row.result());
			JsonObject result = json.getAsJsonObject("result");
			assertEquals(mod(row.result()), result.get("id").getAsString(), row.result());
			assertEquals(row.count(), result.has("count") ? result.get("count").getAsInt() : 1, row.result() + " count");
		}
	}

	/** A shaped recipe, read whole: its pattern rows, its key by symbol, its result and count. */
	private static void assertShaped(String id, List<String> pattern, Map<String, String> key) throws IOException {
		JsonObject json = read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), id);
		assertEquals(pattern, json.getAsJsonArray("pattern").asList().stream().map(e -> e.getAsString()).toList(), id);
		Map<String, String> keys = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> keys.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(new TreeMap<>(key), keys, id);
		JsonObject result = json.getAsJsonObject("result");
		assertEquals(mod(id), result.get("id").getAsString(), id);
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1, id + " count");
	}

	@Test
	void craftingRecipes() throws IOException {
		assertShaped("buildcraft_laser", List.of("ORR", "DDR", "ORR"),
				Map.of("O", "minecraft:obsidian", "R", REDSTONE, "D", "minecraft:diamond"));
		assertShaped("assembly_table", List.of("ORO", "ODO", "OGO"),
				Map.of("O", "minecraft:obsidian", "R", REDSTONE, "D", "minecraft:diamond", "G", mod("diamond_gear")));
	}

	/** Both blocks drop themselves, one pool, one entry. */
	@Test
	void loot() throws IOException {
		for (String block : BLOCKS) {
			JsonObject json = read(DATA.resolve("loot_table/blocks/" + block + ".json"));
			assertEquals("minecraft:block", json.get("type").getAsString(), block);
			assertEquals(1, json.getAsJsonArray("pools").size(), block);
			JsonObject pool = json.getAsJsonArray("pools").get(0).getAsJsonObject();
			assertEquals(1, pool.getAsJsonArray("entries").size(), block);
			assertEquals("good-old-times:" + block, pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString(), block);
		}
	}
}
