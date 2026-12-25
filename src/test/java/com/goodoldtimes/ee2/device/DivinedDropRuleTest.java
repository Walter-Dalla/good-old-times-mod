package com.goodoldtimes.ee2.device;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

/**
 * Expected values from the statements of ItemDiviningRod.java:91-96, with EEMaps.java:324-334 and the drops of the blocks
 * of 1.2.5 (OreBlock, WheatBlock, StemBlock, BedBlock, MushroomBlock, StoneSlabBlock; BlockCustomOre.java:25-27 of RedPower).
 */
class DivinedDropRuleTest {
	private static final int INK_SAC = 8;
	private static final int MUSHROOM = 32;
	private static final Map<String, String> PORES = Map.of("east", "false", "north", "false", "south", "false", "west", "false", "up", "false",
			"down", "false");

	@Test
	void lapisOreCountsAsInkSacs() {
		for (String ore : new String[] {"minecraft:lapis_ore", "minecraft:deepslate_lapis_ore"}) {
			assertEquals(32, value(ore, Map.of(), 0, bound -> 0));
			assertEquals(64, value(ore, Map.of(), 0, bound -> bound - 1));
		}
	}

	@Test
	void theGemOresOfRedPowerCountForNothing() {
		for (String ore : new String[] {"ruby_ore", "sapphire_ore", "nikolite_ore"}) {
			assertEquals(0, value("good-old-times:" + ore, Map.of(), 0, bound -> 0), ore);
		}
		assertEquals(DivinedDropRule.ASK_THE_GAME, value("good-old-times:silver_ore", Map.of(), 0, bound -> 0));
	}

	@Test
	void ripeCropsStemsBedsAndCakesDropNothing() {
		for (String block : new String[] {"wheat", "melon_stem", "pumpkin_stem", "nether_wart", "cake", "red_bed", "oak_wall_sign"}) {
			assertEquals(0, value("minecraft:" + block, Map.of("age", "7"), 144, bound -> 0), block);
		}
	}

	@Test
	void anItemApartHasAValueOnlyForMetadataZero() {
		assertOnlyPlain("redstone_wire", Map.of("power", "0"), Map.of("power", "3"));
		assertOnlyPlain("farmland", Map.of("moisture", "0"), Map.of("moisture", "7"));
		assertOnlyPlain("sugar_cane", Map.of("age", "0"), Map.of("age", "1"));
		assertOnlyPlain("oak_sign", Map.of("rotation", "0"), Map.of("rotation", "8"));
		assertOnlyPlain("repeater", Map.of("facing", "south", "delay", "1"), Map.of("facing", "south", "delay", "2"));
		for (String door : new String[] {"oak_door", "iron_door"}) {
			assertOnlyPlain(door, Map.of("half", "lower", "facing", "east", "open", "false"), Map.of("half", "upper", "facing", "east", "open", "false"));
		}
	}

	@Test
	void aMushroomBlockMostlyDropsNothing() {
		assertEquals(0, value("minecraft:red_mushroom_block", PORES, 0, bound -> 7));
		assertEquals(32, value("minecraft:red_mushroom_block", PORES, 0, bound -> 8));
		assertEquals(64, value("minecraft:brown_mushroom_block", PORES, 0, bound -> 9));
		assertEquals(0, value("minecraft:red_mushroom_block", Map.of("up", "true"), 0, bound -> 9));
	}

	@Test
	void aDoubleSlabCountsAsTheTwoItDrops() {
		assertEquals(4, value("minecraft:sandstone_slab", Map.of("type", "double"), 2, bound -> 0));
		assertEquals(DivinedDropRule.ASK_THE_GAME, value("minecraft:sandstone_slab", Map.of("type", "top"), 2, bound -> 0));
	}

	@Test
	void theBrewingStandHasTheValueOfTheBlock() {
		assertEquals(1539, value("minecraft:brewing_stand", Map.of(), 0, bound -> 0));
	}

	private static void assertOnlyPlain(String block, Map<String, String> plain, Map<String, String> other) {
		assertEquals(DivinedDropRule.ASK_THE_GAME, value("minecraft:" + block, plain, 0, bound -> 0), block);
		assertEquals(0, value("minecraft:" + block, other, 0, bound -> 0), block);
	}

	private static int value(String block, Map<String, String> state, int item, IntUnaryOperator random) {
		return DivinedDropRule.value(block, name -> state.getOrDefault(name, ""), item, INK_SAC, MUSHROOM, random);
	}
}
