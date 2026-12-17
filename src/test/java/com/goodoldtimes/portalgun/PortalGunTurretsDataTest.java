package com.goodoldtimes.portalgun;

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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the turret recipes written by {@code runDatagen} as plain JSON. No game class is loaded. */
class PortalGunTurretsDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");

	private static JsonObject read(String name) throws IOException {
		Path file = RECIPES.resolve(name + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static void assertGivesOne(String item, JsonObject recipe) {
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(item, result.get("id").getAsString());
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, item + ": result count");
	}

	@Test
	void turretRecipes() throws IOException {
		JsonObject guard = read("guard_turret");
		assertEquals("minecraft:crafting_shaped", guard.get("type").getAsString());
		assertEquals(List.of("###", "#R#", "X X"), guard.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		Map<String, String> key = new TreeMap<>();
		guard.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(Map.of("#", "minecraft:iron_ingot", "R", "minecraft:redstone", "X", "minecraft:obsidian"), key);
		assertGivesOne("good-old-times:guard_turret", guard);

		for (String turret : List.of("guard_turret", "singing_turret")) {
			JsonObject smelting = read("faulty_turret_from_smelting_" + turret);
			assertEquals("minecraft:smelting", smelting.get("type").getAsString(), turret);
			assertEquals("good-old-times:" + turret, smelting.get("ingredient").getAsString());
			assertEquals(200, smelting.get("cookingtime").getAsInt(), turret);
			assertTrue(!smelting.has("experience") || smelting.get("experience").getAsFloat() == 0.0F, turret + ": experience");
			assertGivesOne("good-old-times:faulty_turret", smelting);
		}
	}
}
