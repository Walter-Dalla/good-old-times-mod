package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.goodoldtimes.forestry.apiculture.FlowerRule;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the block tags of the bee flowers written by {@code runDatagen} as plain files. No game class is loaded. */
class BeeFlowersDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path TAGS = DATA.resolve("good-old-times/tags/block/bee_flowers");

	@Test
	void oneTagForEachFlowerAllele() throws IOException {
		Set<String> expected = FlowerRule.PROVIDERS.values().stream().map(FlowerRule.Provider::acceptTag).collect(Collectors.toCollection(TreeSet::new));
		assertEquals(8, expected.size());
		try (Stream<Path> files = Files.list(TAGS)) {
			assertEquals(expected, files.map(file -> "good-old-times:bee_flowers/" + file.getFileName().toString().replace(".json", ""))
					.collect(Collectors.toCollection(TreeSet::new)));
		}
	}

	@ParameterizedTest
	@CsvSource({
		"nether, minecraft:nether_wart",
		"wheat, minecraft:wheat",
		"cacti, minecraft:cactus",
		"end, minecraft:dragon_egg",
		"jungle, minecraft:vine minecraft:fern",
		"mushrooms, minecraft:brown_mushroom minecraft:red_mushroom"})
	void theBlocksOfEachFlower(String name, String blocks) throws IOException {
		assertEquals(Set.of(blocks.split(" ")), members(TAGS.resolve(name + ".json")));
	}

	@ParameterizedTest
	@ValueSource(strings = {"vanilla", "snow"})
	void theCommonBeesTakeEverySmallFlower(String name) throws IOException {
		Set<String> expected = new TreeSet<>(Set.of("minecraft:dandelion", "minecraft:open_eyeblossom", "minecraft:poppy", "minecraft:blue_orchid",
				"minecraft:allium", "minecraft:azure_bluet", "minecraft:red_tulip", "minecraft:orange_tulip", "minecraft:white_tulip",
				"minecraft:pink_tulip", "minecraft:oxeye_daisy", "minecraft:cornflower", "minecraft:lily_of_the_valley", "minecraft:wither_rose",
				"minecraft:torchflower", "minecraft:closed_eyeblossom", "minecraft:golden_dandelion"));
		// the flowers this mod adds to the game's own tag
		expected.addAll(members(DATA.resolve("minecraft/tags/block/small_flowers.json")));
		assertEquals(expected, members(TAGS.resolve(name + ".json")));
	}

	private static Set<String> members(Path file) throws IOException {
		JsonObject tag = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		return tag.getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).collect(Collectors.toCollection(TreeSet::new));
	}
}
