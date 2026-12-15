package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** Reads the recipe of RedPower 2's tweaks written by {@code runDatagen} as a plain file. No game class is loaded. */
class RedPowerTweaksDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");

	@Test
	void fourStoneBricksMakeFourChiseled() throws IOException {
		assertEquals(JsonParser.parseString("""
				{
					"type": "minecraft:crafting_shaped",
					"category": "building",
					"pattern": ["BB", "BB"],
					"key": {"B": "minecraft:stone_bricks"},
					"result": {"id": "minecraft:chiseled_stone_bricks", "count": 4}
				}"""), JsonParser.parseString(Files.readString(RECIPES.resolve("chiseled_stone_bricks_from_stone_bricks.json"))));
	}
}
