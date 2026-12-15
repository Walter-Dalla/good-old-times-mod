package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * Reads the tin and bronze data written by {@code runDatagen}, the lang files and the texture
 * folder as plain files (core-foundation-4): recipes, loot, tags, names. No game class is loaded.
 */
class MaterialsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path RECIPES = DATA.resolve("good-old-times/recipe");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");

	private static final String TIN_ORE = "good-old-times:tin_ore";
	private static final String TIN_BLOCK = "good-old-times:tin_block";
	private static final String TIN_INGOT = "good-old-times:tin_ingot";
	private static final String BRONZE_INGOT = "good-old-times:bronze_ingot";
	private static final String SILVER_INGOT = "good-old-times:silver_ingot";
	/** Every ore of the mod that lies in stone. */
	private static final List<String> ORES = List.of(TIN_ORE, "good-old-times:uranium_ore",
			"good-old-times:ruby_ore", "good-old-times:sapphire_ore", "good-old-times:silver_ore", "good-old-times:tungsten_ore", "good-old-times:nikolite_ore");
	private static final List<String> STORAGE_BLOCKS = List.of(TIN_BLOCK, "good-old-times:bronze_block", "good-old-times:uranium_block",
			"good-old-times:ruby_block", "good-old-times:sapphire_block");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static JsonObject recipe(String id) throws IOException {
		return read(RECIPES.resolve(id + ".json"));
	}

	private static int count(JsonObject result) {
		return result.has("count") ? result.get("count").getAsInt() : 1;
	}

	@Test
	void smeltingGivesOneTinIngot() throws IOException {
		JsonObject json = recipe("tin_ingot_from_smelting_tin_ore");
		assertEquals("minecraft:smelting", json.get("type").getAsString());
		assertEquals(TIN_ORE, json.get("ingredient").getAsString());
		assertEquals(TIN_INGOT, json.getAsJsonObject("result").get("id").getAsString());
		assertEquals(1, count(json.getAsJsonObject("result")));
		assertEquals(0.7F, json.get("experience").getAsFloat());
		assertEquals(200, json.get("cookingtime").getAsInt());
	}

	@Test
	void blastingGivesOneTinIngotInHalfTheTime() throws IOException {
		JsonObject json = recipe("tin_ingot_from_blasting_tin_ore");
		assertEquals("minecraft:blasting", json.get("type").getAsString());
		assertEquals(TIN_ORE, json.get("ingredient").getAsString());
		assertEquals(TIN_INGOT, json.getAsJsonObject("result").get("id").getAsString());
		assertEquals(1, count(json.getAsJsonObject("result")));
		assertEquals(0.7F, json.get("experience").getAsFloat());
		assertEquals(100, json.get("cookingtime").getAsInt());
	}

	@Test
	void nineTinIngotsMakeATinBlock() throws IOException {
		JsonObject json = recipe("tin_block");
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		List<String> pattern = json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList();
		assertEquals(3, pattern.size());
		String symbol = pattern.get(0).substring(0, 1);
		assertEquals(List.of(symbol.repeat(3), symbol.repeat(3), symbol.repeat(3)), pattern);
		JsonObject key = json.getAsJsonObject("key");
		assertEquals(1, key.size());
		assertEquals("#c:ingots/tin", key.get(symbol).getAsString());
		assertEquals(TIN_BLOCK, json.getAsJsonObject("result").get("id").getAsString());
		assertEquals(1, count(json.getAsJsonObject("result")));
	}

	@Test
	void aTinBlockGivesNineTinIngots() throws IOException {
		JsonObject json = recipe("tin_ingot_from_tin_block");
		assertEquals("minecraft:crafting_shapeless", json.get("type").getAsString());
		JsonArray ingredients = json.getAsJsonArray("ingredients");
		assertEquals(1, ingredients.size());
		assertEquals(TIN_BLOCK, ingredients.get(0).getAsString());
		assertEquals(TIN_INGOT, json.getAsJsonObject("result").get("id").getAsString());
		assertEquals(9, count(json.getAsJsonObject("result")));
	}

	@Test
	void bronzeComesOnlyFromBronzeDustOrTheBronzeBlock() throws IOException {
		List<String> makers = new ArrayList<>();
		try (Stream<Path> files = Files.walk(DATA)) {
			for (Path file : files.filter(path -> path.toString().endsWith(".json"))
					.filter(path -> path.getParent().getFileName().toString().equals("recipe")).sorted().toList()) {
				JsonObject json = read(file);
				JsonObject result = json.getAsJsonObject("result");
				if (result != null && BRONZE_INGOT.equals(result.get("id").getAsString())) {
					String ingredient = json.has("ingredient") ? json.get("ingredient").getAsString()
							: json.has("ingredients") ? json.getAsJsonArray("ingredients").toString() : "";
					makers.add(json.get("type").getAsString() + " " + ingredient);
				}
			}
		}
		assertEquals(List.of("minecraft:blasting good-old-times:bronze_dust", "minecraft:crafting_shapeless [\"good-old-times:bronze_block\"]",
				"minecraft:smelting good-old-times:bronze_dust"), makers);
	}

	@ParameterizedTest
	@ValueSource(strings = {"tin_ore", "tin_block"})
	void lootTableDropsItsOwnBlock(String id) throws IOException {
		JsonObject json = read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json"));
		assertEquals("minecraft:block", json.get("type").getAsString());
		JsonArray pools = json.getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonObject pool = pools.get(0).getAsJsonObject();
		assertEquals(1, pool.get("rolls").getAsInt());
		assertEquals("minecraft:survives_explosion", pool.getAsJsonObject("condition").get("type").getAsString());
		JsonArray entries = pool.getAsJsonArray("entries");
		assertEquals(1, entries.size());
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("minecraft:item", entry.get("type").getAsString());
		assertEquals("good-old-times:" + id, entry.get("name").getAsString());
		assertFalse(entry.has("modifier"), "the drop is the plain block");
	}

	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/item/ingots/tin.json", List.of(TIN_INGOT)),
				Arguments.of("c/tags/item/ingots/bronze.json", List.of(BRONZE_INGOT)),
				Arguments.of("c/tags/item/ingots.json", List.of(SILVER_INGOT, TIN_INGOT, BRONZE_INGOT,
						"good-old-times:refined_iron_ingot", "good-old-times:uranium_ingot",
						"good-old-times:red_alloy_ingot", "good-old-times:blue_alloy_ingot", "good-old-times:brass_ingot")),
				Arguments.of("c/tags/item/ores/tin.json", List.of(TIN_ORE)),
				Arguments.of("c/tags/item/ores.json", ORES),
				Arguments.of("c/tags/item/storage_blocks/tin.json", List.of(TIN_BLOCK)),
				Arguments.of("c/tags/item/storage_blocks.json", STORAGE_BLOCKS),
				Arguments.of("c/tags/block/ores/tin.json", List.of(TIN_ORE)),
				Arguments.of("c/tags/block/ores.json", ORES),
				Arguments.of("c/tags/block/ores_in_ground/stone.json", ORES),
				Arguments.of("c/tags/block/storage_blocks/tin.json", List.of(TIN_BLOCK)),
				Arguments.of("c/tags/block/storage_blocks.json", STORAGE_BLOCKS));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsExactlyTheListedIds(String file, List<String> expected) throws IOException {
		assertEquals(expected.stream().sorted().toList(), values(DATA.resolve(file)).stream().sorted().toList(), file);
	}

	@Test
	void onlyTheOreNeedsAStonePickaxe() throws IOException {
		List<String> stone = values(DATA.resolve("minecraft/tags/block/needs_stone_tool.json"));
		assertTrue(stone.contains(TIN_ORE), "needs_stone_tool holds " + stone);
		assertFalse(stone.contains(TIN_BLOCK), "needs_stone_tool holds " + stone);
		List<String> pickaxe = values(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json"));
		assertTrue(pickaxe.contains(TIN_ORE) && pickaxe.contains(TIN_BLOCK), "mineable/pickaxe holds " + pickaxe);
	}

	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.tin_ore", "Tin Ore", "Minério de Estanho"),
				Arguments.of("block.good-old-times.tin_block", "Block of Tin", "Bloco de Estanho"),
				Arguments.of("item.good-old-times.tin_ingot", "Tin Ingot", "Lingote de Estanho"),
				Arguments.of("item.good-old-times.bronze_ingot", "Bronze Ingot", "Lingote de Bronze"),
				Arguments.of("tag.item.c.ingots.tin", "Tin Ingots", "Lingotes de Estanho"),
				Arguments.of("tag.item.c.ingots.bronze", "Bronze Ingots", "Lingotes de Bronze"),
				Arguments.of("tag.item.c.ores.tin", "Tin Ores", "Minérios de Estanho"),
				Arguments.of("tag.item.c.storage_blocks.tin", "Tin Storage Blocks", "Blocos de Estanho"),
				Arguments.of("tag.block.c.ores.tin", "Tin Ores", "Minérios de Estanho"),
				Arguments.of("tag.block.c.storage_blocks.tin", "Tin Storage Blocks", "Blocos de Estanho"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		Map<String, String> enUs = lang("en_us");
		Map<String, String> ptBr = lang("pt_br");
		assertEquals(english, enUs.get(key), "en_us " + key);
		assertEquals(portuguese, ptBr.get(key), "pt_br " + key);
	}

	@ParameterizedTest
	@ValueSource(strings = {"block/tin_ore.png", "block/tin_block.png", "item/tin_ingot.png", "item/bronze_ingot.png"})
	void textureExists(String path) {
		assertTrue(Files.isRegularFile(TEXTURES.resolve(path)), "missing " + path);
	}

	private static Map<String, String> lang(String code) throws IOException {
		Map<String, String> entries = new HashMap<>();
		read(LANG.resolve(code + ".json")).entrySet().forEach(entry -> entries.put(entry.getKey(), entry.getValue().getAsString()));
		return entries;
	}

	private static List<String> values(Path file) throws IOException {
		List<String> values = new ArrayList<>();
		for (JsonElement value : read(file).getAsJsonArray("values")) {
			values.add(value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString());
		}
		return values;
	}
}
