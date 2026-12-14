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
 * Reads what {@code runDatagen} wrote for the two marks and the filler, and the two language
 * files, as plain JSON. No game class is loaded.
 */
class BuildCraftBuildersDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");

	private static final List<String> BLOCKS = List.of("land_mark", "path_mark", "filler");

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
		}
	}

	/** The model and the x and y turns of each variant of a block state, by its property key. */
	private static Map<String, String> variants(String block) throws IOException {
		Map<String, String> map = new TreeMap<>();
		read(ASSETS.resolve("blockstates/" + block + ".json")).getAsJsonObject("variants").entrySet().forEach(entry -> {
			JsonObject variant = entry.getValue().getAsJsonObject();
			map.put(entry.getKey(), variant.get("model").getAsString() + " x=" + (variant.has("x") ? variant.get("x").getAsInt() : 0)
					+ " y=" + (variant.has("y") ? variant.get("y").getAsInt() : 0));
		});
		return map;
	}

	/** The post stands up for {@code up} and is turned to point to the other five faces. */
	private static Map<String, String> turns(String prefix, String model) {
		Map<String, String> map = new TreeMap<>();
		map.put(prefix + "up", model + " x=0 y=0");
		map.put(prefix + "down", model + " x=180 y=0");
		map.put(prefix + "north", model + " x=90 y=0");
		map.put(prefix + "east", model + " x=90 y=90");
		map.put(prefix + "south", model + " x=90 y=180");
		map.put(prefix + "west", model + " x=90 y=270");
		return map;
	}

	@Test
	void landMarkHasSixFacingVariants() throws IOException {
		assertEquals(turns("facing=", "good-old-times:block/land_mark"), variants("land_mark"));
	}

	@Test
	void pathMarkHasTwelveVariantsOfFacingAndActive() throws IOException {
		Map<String, String> expected = new TreeMap<>();
		for (boolean active : new boolean[] {false, true}) {
			String model = active ? "good-old-times:block/path_mark_active" : "good-old-times:block/path_mark";
			turns("", model).forEach((facing, turn) -> expected.put("active=" + active + ",facing=" + facing, turn));
		}
		assertEquals(expected, variants("path_mark"));
	}

	@Test
	void fillerHasTwoVariantsOfActive() throws IOException {
		assertEquals(Map.of("active=false", "good-old-times:block/filler x=0 y=0", "active=true",
				"good-old-times:block/filler_active x=0 y=0"), variants("filler"));
	}

	/** The working path mark shows the active sprite on every face but the top one. */
	@Test
	void activePostKeepsThePlainTip() throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/path_mark_active.json")).getAsJsonObject("textures");
		assertEquals("good-old-times:block/path_mark_active", textures.get("side").getAsString());
		assertEquals("good-old-times:block/path_mark", textures.get("tip").getAsString());
	}

	/** The filler's working cube changes the top and the bottom and keeps the side. */
	@Test
	void fillerWorkingSprites() throws IOException {
		JsonObject idle = read(ASSETS.resolve("models/block/filler.json")).getAsJsonObject("textures");
		JsonObject working = read(ASSETS.resolve("models/block/filler_active.json")).getAsJsonObject("textures");
		assertEquals("good-old-times:block/filler_top", idle.get("top").getAsString());
		assertEquals("good-old-times:block/filler_bottom", idle.get("bottom").getAsString());
		assertEquals("good-old-times:block/filler_top_active", working.get("top").getAsString());
		assertEquals("good-old-times:block/filler_bottom_active", working.get("bottom").getAsString());
		assertEquals(idle.get("side").getAsString(), working.get("side").getAsString());
		assertEquals("good-old-times:block/filler_side", idle.get("side").getAsString());
	}

	/** Each block drops its own id. */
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
