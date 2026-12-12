package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the uranium ore data written by {@code runDatagen}, the lang files and the textures as plain
 * files (ic2-machines-19, form of {@code TinGenerationDataTest}): the drop and its Silk Touch
 * alternative, the tags, the vein feature, its placement and its biome modifier, names and
 * textures. No game class is loaded.
 */
class Ic2UraniumDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path MOD = DATA.resolve("good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String ORE = "good-old-times:uranium_ore";
	private static final String DROP = "good-old-times:uranium_drop";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static List<String> values(String tag) throws IOException {
		return read(DATA.resolve(tag)).getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList();
	}

	/** One pool: Silk Touch gives the block, else one uranium drop with explosion decay and no Fortune. */
	@Test
	void oreDropsUraniumOrItselfWithSilkTouch() throws IOException {
		JsonObject json = read(MOD.resolve("loot_table/blocks/uranium_ore.json"));
		assertEquals("minecraft:block", json.get("type").getAsString());
		JsonArray pools = json.getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonObject pool = pools.get(0).getAsJsonObject();
		assertEquals(1, pool.get("rolls").getAsInt());
		JsonArray entries = pool.getAsJsonArray("entries");
		assertEquals(1, entries.size());
		JsonObject alternatives = entries.get(0).getAsJsonObject();
		assertEquals("minecraft:alternatives", alternatives.get("type").getAsString());
		JsonArray children = alternatives.getAsJsonArray("children");
		assertEquals(2, children.size());
		JsonObject silk = children.get(0).getAsJsonObject();
		assertEquals(ORE, silk.get("name").getAsString());
		assertEquals("minecraft:tool/can_silk_touch", silk.get("condition").getAsString());
		JsonObject drop = children.get(1).getAsJsonObject();
		assertEquals(DROP, drop.get("name").getAsString());
		assertFalse(drop.has("condition"));
		String modifiers = String.valueOf(drop.get("modifier")) + drop.get("functions");
		assertTrue(modifiers.contains("minecraft:explosion_decay"), modifiers);
		assertFalse(modifiers.contains("apply_bonus"), "no Fortune bonus: " + modifiers);
		assertFalse(modifiers.contains("set_count"), "one drop: " + modifiers);
	}

	/** Tag file, an id it must hold. */
	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/block/ores/uranium.json", ORE),
				Arguments.of("c/tags/block/ores.json", ORE),
				Arguments.of("c/tags/block/ores_in_ground/stone.json", ORE),
				Arguments.of("c/tags/item/ores/uranium.json", ORE),
				Arguments.of("c/tags/item/ores.json", ORE),
				Arguments.of("c/tags/item/raw_materials/uranium.json", DROP),
				Arguments.of("c/tags/item/raw_materials.json", DROP),
				Arguments.of("minecraft/tags/block/needs_iron_tool.json", ORE),
				Arguments.of("minecraft/tags/block/mineable/pickaxe.json", ORE));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsTheId(String tag, String id) throws IOException {
		assertTrue(values(tag).contains(id), tag + " lacks " + id + ": " + values(tag));
	}

	@Test
	void ownTagsHoldOnlyUranium() throws IOException {
		assertEquals(List.of(ORE), values("c/tags/block/ores/uranium.json"));
		assertEquals(List.of(ORE), values("c/tags/item/ores/uranium.json"));
		assertEquals(List.of(DROP), values("c/tags/item/raw_materials/uranium.json"));
	}

	@Test
	void veinsOfThreeInStoneOnly() throws IOException {
		JsonObject json = read(MOD.resolve("worldgen/feature/ore_uranium.json"));
		assertEquals("minecraft:ore", json.get("type").getAsString());
		assertEquals(3, json.get("size").getAsInt());
		assertEquals(0.0F, json.get("discard_chance_on_air_exposure").getAsFloat());
		JsonArray targets = json.getAsJsonArray("targets");
		assertEquals(1, targets.size());
		JsonObject target = targets.get(0).getAsJsonObject();
		assertEquals(ORE, target.get("state").getAsString());
		JsonObject test = target.getAsJsonObject("target");
		assertEquals("minecraft:tag_match", test.get("predicate_type").getAsString());
		assertEquals("minecraft:stone_ore_replaceables", test.get("tag").getAsString());
	}

	/** About 20 veins per chunk (normal of mean 20.5, deviation sqrt(20), clamped), heights 0 to 63. */
	@Test
	void placementFollowsThe125Pass() throws IOException {
		JsonObject json = read(MOD.resolve("worldgen/placed_feature/ore_uranium.json"));
		assertEquals("good-old-times:ore_uranium", json.get("feature").getAsString());
		List<JsonObject> placement = json.getAsJsonArray("placement").asList().stream().map(JsonElement::getAsJsonObject).toList();
		assertEquals(List.of("minecraft:count", "minecraft:in_square", "minecraft:height_range", "minecraft:biome"),
				placement.stream().map(modifier -> modifier.get("type").getAsString()).toList());
		JsonObject count = placement.get(0).getAsJsonObject("count");
		assertEquals("minecraft:clamped_normal", count.get("type").getAsString());
		assertEquals(20.5F, count.get("mean").getAsFloat());
		assertEquals((float) Math.sqrt(20.0), count.get("deviation").getAsFloat());
		assertEquals(0, count.get("min_inclusive").getAsInt());
		assertEquals(256, count.get("max_inclusive").getAsInt());
		JsonObject height = placement.get(2).getAsJsonObject("height");
		assertEquals("minecraft:uniform", height.get("type").getAsString());
		assertEquals(0, height.getAsJsonObject("min_inclusive").get("absolute").getAsInt());
		assertEquals(63, height.getAsJsonObject("max_inclusive").get("absolute").getAsInt());
	}

	@Test
	void modifierAddsTheVeinsToTheOverworldOres() throws IOException {
		JsonObject json = read(MOD.resolve("fabric/biome_modifier/add_uranium_ore.json"));
		assertEquals("fabric:add_features", json.get("type").getAsString());
		assertEquals("#minecraft:is_overworld", json.get("biomes").getAsString());
		JsonElement features = json.get("features");
		List<String> ids = features.isJsonArray() ? features.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()
				: List.of(features.getAsString());
		assertEquals(List.of("good-old-times:ore_uranium"), ids);
		assertEquals("underground_ores", json.get("step").getAsString());
	}

	/** Lang key, English name, Portuguese name: the drop is named like the block, as in 1.2.5. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.uranium_ore", "Uranium Ore", "Minério de Urânio"),
				Arguments.of("item.good-old-times.uranium_drop", "Uranium Ore", "Minério de Urânio"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}

	@ParameterizedTest
	@ValueSource(strings = {"block/uranium_ore.png", "item/uranium_drop.png"})
	void textureIsSixteenSquare(String path) throws IOException {
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve(path));
	}
}
