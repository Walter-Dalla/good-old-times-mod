package com.goodoldtimes.ee2.stone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.goodoldtimes.ee2.stone.StoneExchangeRule.Beside;
import com.goodoldtimes.ee2.stone.StoneExchangeRule.Change;

/** What the Philosopher's Stone makes of each block, line by line of the original's table. */
class StoneExchangeRuleTest {
	/** Block, sneaking, nether, above, what it becomes, and the block that changes with it: how far up, and to what. */
	@ParameterizedTest
	@CsvSource({
			"dirt, false, false, air, sand,,",
			"grass_block, false, false, air, sand,,",
			"dirt, false, false, stone, sand,,",
			"grass_block, false, false, short_grass, sand, 1, dead_bush",
			"dirt, false, true, short_grass, sand, 1, dead_bush",
			"grass_block, false, false, fern, sand,,",
			"grass_block, false, false, dead_bush, sand,,",
			"dirt, true, false, air, cobblestone,,",
			"grass_block, true, false, short_grass, cobblestone,,",
			"netherrack, false, true, air, cobblestone,,",
			"netherrack, true, false, stone, cobblestone,,",
			"glass, true, false, air, sand,,",
			"cobblestone, false, false, air, stone,,",
			"cobblestone, false, true, air, netherrack,,",
			"cobblestone, true, true, air, netherrack,,",
			"cobblestone, true, false, air, grass_block,,",
			"cobblestone, true, false, torch, dirt,,",
			"stone, false, false, air, cobblestone,,",
			"stone, false, true, air, cobblestone,,",
			"stone, true, false, air, grass_block,,",
			"stone, true, true, air, grass_block,,",
			"stone, true, false, snow, dirt,,",
			"sand, false, false, air, grass_block,,",
			"sand, false, false, cactus, dirt,,",
			"sand, false, false, short_grass, dirt,,",
			"sand, false, false, dead_bush, grass_block, 1, short_grass",
			"sand, true, false, air, cobblestone,,",
			"sand, true, false, dead_bush, cobblestone,,",
			"sandstone, false, false, air, gravel,,",
			"chiseled_sandstone, false, false, air, gravel,,",
			"cut_sandstone, true, false, air, gravel,,",
			"gravel, false, false, air, sandstone,,",
			"dead_bush, false, false, air, short_grass, -1, grass_block",
			"short_grass, false, false, air, dead_bush, -1, sand",
			"oak_sapling, false, false, air, spruce_sapling,,",
			"spruce_sapling, false, false, air, spruce_sapling,,",
			"birch_sapling, false, false, air, oak_sapling,,",
			"jungle_sapling, false, false, air, spruce_sapling,,",
			"pumpkin, false, false, air, melon,,",
			"melon, false, false, air, pumpkin,,",
			"poppy, false, false, air, dandelion,,",
			"dandelion, false, false, air, poppy,,",
			"red_mushroom, false, false, air, brown_mushroom,,",
			"brown_mushroom, false, false, air, red_mushroom,,",
			"oak_log, false, false, air, spruce_log,,",
			"spruce_log, false, false, air, birch_log,,",
			"birch_log, true, false, air, oak_log,,",
			"jungle_log, false, true, air, oak_log,,",
			"oak_leaves, false, false, air, spruce_leaves,,",
			"spruce_leaves, false, false, air, birch_leaves,,",
			"birch_leaves, false, false, air, oak_leaves,,",
			"jungle_leaves, false, false, air, oak_leaves,,"})
	void aBlockOfTheTableBecomes(String block, boolean sneaking, boolean nether, String above, String result, Integer y, String beside) {
		Change expected = new Change(id(result), y == null ? null : new Beside(y, id(beside)));
		assertEquals(expected, StoneExchangeRule.exchange(id(block), sneaking, nether, id(above)));
	}

	@Test
	void glassNeedsSneakingButSmokesWithoutIt() {
		assertNull(StoneExchangeRule.exchange("minecraft:glass", false, false, "minecraft:air"));
		assertTrue(StoneExchangeRule.smokes("minecraft:glass"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"bedrock", "air", "fern", "coarse_dirt", "podzol", "red_sand", "red_sandstone", "smooth_sandstone", "granite",
			"white_stained_glass", "carved_pumpkin", "jack_o_lantern", "acacia_sapling", "acacia_log", "stripped_oak_log", "oak_wood",
			"dark_oak_leaves", "blue_orchid", "water"})
	void aBlockOutOfTheTableIsLeftAlone(String block) {
		for (boolean sneaking : List.of(false, true)) {
			assertNull(StoneExchangeRule.exchange(id(block), sneaking, false, "minecraft:air"));
		}
		assertFalse(StoneExchangeRule.smokes(id(block)));
		assertFalse(StoneExchangeRule.changesAlone(id(block)));
	}

	@Test
	void theBlocksOfOneOldIdAreOneOrigin() {
		List<List<String>> groups = List.of(
				List.of("dirt", "grass_block"),
				List.of("sandstone", "chiseled_sandstone", "cut_sandstone"),
				List.of("oak_sapling", "spruce_sapling", "birch_sapling", "jungle_sapling"),
				List.of("short_grass", "fern"),
				List.of("stone"), List.of("cobblestone"), List.of("sand"), List.of("dead_bush"), List.of("poppy"), List.of("dandelion"));
		for (List<String> clicked : groups) {
			for (List<String> visited : groups) {
				for (String from : clicked) {
					for (String block : visited) {
						assertEquals(clicked == visited, StoneExchangeRule.sameOrigin(id(from), id(block)), from + " and " + block);
					}
				}
			}
		}
	}

	@Test
	void onlyLogsAndLeavesChangeAlone() {
		assertTrue(StoneExchangeRule.changesAlone("minecraft:jungle_log"));
		assertTrue(StoneExchangeRule.changesAlone("minecraft:oak_leaves"));
		assertFalse(StoneExchangeRule.changesAlone("minecraft:dirt"));
		assertFalse(StoneExchangeRule.changesAlone("minecraft:oak_sapling"));
		assertFalse(StoneExchangeRule.smokes("minecraft:oak_log"));
	}

	private static String id(String path) {
		return "minecraft:" + path;
	}
}
