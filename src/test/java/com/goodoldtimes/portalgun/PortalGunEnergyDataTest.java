package com.goodoldtimes.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the recipes of the pellet and heat beam devices written by {@code runDatagen} as plain JSON. No game class is loaded. */
class PortalGunEnergyDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final String NONE = "-";
	private static final String IRON = "iron_ingot";
	private static final String GOLD = "gold_ingot";
	private static final String REDSTONE = "redstone";
	private static final String OBSIDIAN = "obsidian";
	private static final String PANE = "glass_pane";

	@Test
	void pelletDeviceRecipes() throws IOException {
		assertGrid("pellet_launcher", IRON, NONE, IRON, IRON, NONE, IRON, GOLD, REDSTONE, GOLD);
		assertGrid("pellet_catcher", OBSIDIAN, NONE, OBSIDIAN, IRON, NONE, IRON, GOLD, REDSTONE, GOLD);
	}

	@Test
	void beamDeviceRecipes() throws IOException {
		assertGrid("heat_beam_emitter", OBSIDIAN, OBSIDIAN, PANE, OBSIDIAN, "redstone_torch", "diamond", OBSIDIAN, OBSIDIAN, PANE);
		assertGrid("heat_beam_receiver", PANE, IRON, PANE, IRON, OBSIDIAN, IRON, PANE, IRON, PANE);
		assertGrid("heat_beam_sensor", NONE, IRON, NONE, NONE, "glass", NONE, OBSIDIAN, REDSTONE, OBSIDIAN);
	}

	/** The recipe {@code id} is shaped, gives one {@code id} and its nine cells, row by row, are {@code cells}. */
	private static void assertGrid(String id, String... cells) throws IOException {
		Path file = RECIPES.resolve(id + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		JsonObject recipe;
		try (Reader reader = Files.newBufferedReader(file)) {
			recipe = JsonParser.parseReader(reader).getAsJsonObject();
		}
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), id);
		Map<String, JsonElement> key = recipe.getAsJsonObject("key").asMap();
		List<String> grid = new ArrayList<>();
		for (JsonElement row : recipe.getAsJsonArray("pattern")) {
			for (char cell : row.getAsString().toCharArray()) {
				grid.add(cell == ' ' ? NONE : key.get(String.valueOf(cell)).getAsString().replace("minecraft:", ""));
			}
		}
		assertEquals(List.of(cells), grid, id);
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("good-old-times:" + id, result.get("id").getAsString(), id);
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, id + ": result count");
	}
}
