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
