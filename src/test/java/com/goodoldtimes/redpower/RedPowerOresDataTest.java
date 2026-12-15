package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of RedPower 2's ores written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerOresDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.ruby_ore", "Ruby Ore", "Minério de Rubi"),
				Arguments.of("block.good-old-times.sapphire_ore", "Sapphire Ore", "Minério de Safira"),
				Arguments.of("block.good-old-times.silver_ore", "Silver Ore", "Minério de Prata"),
				Arguments.of("block.good-old-times.tungsten_ore", "Tungsten Ore", "Minério de Tungstênio"),
				Arguments.of("block.good-old-times.nikolite_ore", "Nikolite Ore", "Minério de Nikolita"),
				Arguments.of("block.good-old-times.ruby_block", "Ruby Block", "Bloco de Rubi"),
				Arguments.of("block.good-old-times.sapphire_block", "Sapphire Block", "Bloco de Safira"),
				Arguments.of("item.good-old-times.ruby", "Ruby", "Rubi"),
				Arguments.of("item.good-old-times.sapphire", "Sapphire", "Safira"),
				Arguments.of("item.good-old-times.nikolite", "Nikolite", "Nikolita"),
				Arguments.of("tag.item.c.ores.ruby", "Ruby Ores", "Minérios de Rubi"),
				Arguments.of("tag.block.c.ores.ruby", "Ruby Ores", "Minérios de Rubi"),
				Arguments.of("tag.item.c.ores.sapphire", "Sapphire Ores", "Minérios de Safira"),
				Arguments.of("tag.block.c.ores.sapphire", "Sapphire Ores", "Minérios de Safira"),
				Arguments.of("tag.item.c.ores.silver", "Silver Ores", "Minérios de Prata"),
				Arguments.of("tag.block.c.ores.silver", "Silver Ores", "Minérios de Prata"),
				Arguments.of("tag.item.c.ores.tungsten", "Tungsten Ores", "Minérios de Tungstênio"),
				Arguments.of("tag.block.c.ores.tungsten", "Tungsten Ores", "Minérios de Tungstênio"),
				Arguments.of("tag.item.c.ores.nikolite", "Nikolite Ores", "Minérios de Nikolita"),
				Arguments.of("tag.block.c.ores.nikolite", "Nikolite Ores", "Minérios de Nikolita"),
				Arguments.of("tag.item.c.gems.ruby", "Ruby Gems", "Gemas de Rubi"),
				Arguments.of("tag.item.c.gems.sapphire", "Sapphire Gems", "Gemas de Safira"),
				Arguments.of("tag.item.c.storage_blocks.ruby", "Ruby Storage Blocks", "Blocos de Rubi"),
				Arguments.of("tag.block.c.storage_blocks.ruby", "Ruby Storage Blocks", "Blocos de Rubi"),
				Arguments.of("tag.item.c.storage_blocks.sapphire", "Sapphire Storage Blocks", "Blocos de Safira"),
				Arguments.of("tag.block.c.storage_blocks.sapphire", "Sapphire Storage Blocks", "Blocos de Safira"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Id, folder of its model, texture slot, parent. */
	static Stream<Arguments> models() {
		return Stream.of(
				Arguments.of("ruby_ore", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("sapphire_ore", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("silver_ore", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("tungsten_ore", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("nikolite_ore", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("ruby_block", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("sapphire_block", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("ruby", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("sapphire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("nikolite", "item", "layer0", "minecraft:item/generated"));
	}

	@ParameterizedTest
	@MethodSource("models")
	void modelShowsItsOwnTexture(String id, String folder, String slot, String parent) throws IOException {
		String path = NS + folder + "/" + id;
		JsonObject model = read(ASSETS.resolve("models/" + folder + "/" + id + ".json"));
		assertEquals(parent, model.get("parent").getAsString(), id);
		assertEquals(path, model.getAsJsonObject("textures").get(slot).getAsString(), id);
		assertEquals(path, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	/** Id, items its loot table names (the block first when Silk Touch matters), mining tool, lowest tier. */
	static Stream<Arguments> blocks() {
		return Stream.of(
				Arguments.of("ruby_ore", List.of(NS + "ruby_ore", NS + "ruby"), "pickaxe", "iron"),
				Arguments.of("sapphire_ore", List.of(NS + "sapphire_ore", NS + "sapphire"), "pickaxe", "iron"),
				Arguments.of("silver_ore", List.of(NS + "silver_ore"), "pickaxe", "stone"),
				Arguments.of("tungsten_ore", List.of(NS + "tungsten_ore"), "pickaxe", "iron"),
				Arguments.of("nikolite_ore", List.of(NS + "nikolite_ore", NS + "nikolite"), "pickaxe", "iron"),
				Arguments.of("ruby_block", List.of(NS + "ruby_block"), "pickaxe", "iron"),
				Arguments.of("sapphire_block", List.of(NS + "sapphire_block"), "pickaxe", "iron"));
	}

	@ParameterizedTest
	@MethodSource("blocks")
	void blockDropsAndIsMinedAsTheTableSays(String id, List<String> drops, String tool, String tier) throws IOException {
		List<String> named = new ArrayList<>();
		itemNames(read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json")), named);
		assertEquals(drops, named, id + " loot");
		for (String one : List.of("pickaxe", "axe", "shovel", "hoe")) {
			assertEquals(one.equals(tool), tagged("minecraft/tags/block/mineable/" + one, id), id + " mineable/" + one);
		}
		for (String one : List.of("stone", "iron", "diamond")) {
			assertEquals(one.equals(tier), tagged("minecraft/tags/block/needs_" + one + "_tool", id), id + " needs_" + one);
		}
	}

	/** Ore, the modifiers of its gem in file order (the 1.2.5 counts). */
	static Stream<Arguments> bonuses() {
		String decay = "{\"type\": \"minecraft:explosion_decay\"}";
		String oreBonus = "{\"type\": \"minecraft:apply_bonus\", \"enchantment\": \"minecraft:fortune\", \"formula\": \"minecraft:ore_drops\"}";
		String four = "{\"type\": \"minecraft:set_count\", \"count\": {\"type\": \"minecraft:uniform\", \"min\": 4, \"max\": 5}}";
		String uniformBonus = "{\"type\": \"minecraft:apply_bonus\", \"enchantment\": \"minecraft:fortune\","
				+ " \"formula\": \"minecraft:uniform_bonus_count\", \"parameters\": {\"bonusMultiplier\": 1}}";
		return Stream.of(
				Arguments.of("ruby_ore", "[" + oreBonus + ", " + decay + "]"),
				Arguments.of("sapphire_ore", "[" + oreBonus + ", " + decay + "]"),
				Arguments.of("nikolite_ore", "[" + four + ", " + uniformBonus + ", " + decay + "]"));
	}

	@ParameterizedTest
	@MethodSource("bonuses")
	void oreDropsItselfWithSilkTouchOrItsGemWithTheBonus(String id, String modifiers) throws IOException {
		JsonObject entry = read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json")).getAsJsonArray("pools").get(0)
				.getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
		assertEquals("minecraft:alternatives", entry.get("type").getAsString(), id);
		JsonObject silk = entry.getAsJsonArray("children").get(0).getAsJsonObject();
		assertEquals("minecraft:tool/can_silk_touch", silk.get("condition").getAsString(), id);
		assertEquals(NS + id, silk.get("name").getAsString(), id);
		assertEquals(JsonParser.parseString(modifiers), entry.getAsJsonArray("children").get(1).getAsJsonObject().get("modifier"), id);
	}

	/** The macerator reads this tag: it holds the silver ore and nothing else of ours. */
	@Test
	void silverOreTagHoldsOnlyTheSilverOre() throws IOException {
		assertEquals(JsonParser.parseString("[\"good-old-times:silver_ore\"]"), read(DATA.resolve("c/tags/item/ores/silver.json")).get("values"));
	}

	/** Tag file, id it holds. */
	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/item/ores", "ruby_ore"),
				Arguments.of("c/tags/block/ores", "ruby_ore"),
				Arguments.of("c/tags/item/ores/ruby", "ruby_ore"),
				Arguments.of("c/tags/block/ores/ruby", "ruby_ore"),
				Arguments.of("c/tags/item/ores", "sapphire_ore"),
				Arguments.of("c/tags/block/ores", "sapphire_ore"),
				Arguments.of("c/tags/item/ores/sapphire", "sapphire_ore"),
				Arguments.of("c/tags/block/ores/sapphire", "sapphire_ore"),
				Arguments.of("c/tags/item/ores", "silver_ore"),
				Arguments.of("c/tags/block/ores", "silver_ore"),
				Arguments.of("c/tags/item/ores/silver", "silver_ore"),
				Arguments.of("c/tags/block/ores/silver", "silver_ore"),
				Arguments.of("c/tags/item/ores", "tungsten_ore"),
				Arguments.of("c/tags/block/ores", "tungsten_ore"),
				Arguments.of("c/tags/item/ores/tungsten", "tungsten_ore"),
				Arguments.of("c/tags/block/ores/tungsten", "tungsten_ore"),
				Arguments.of("c/tags/item/ores", "nikolite_ore"),
				Arguments.of("c/tags/block/ores", "nikolite_ore"),
				Arguments.of("c/tags/item/ores/nikolite", "nikolite_ore"),
				Arguments.of("c/tags/block/ores/nikolite", "nikolite_ore"),
				Arguments.of("c/tags/item/storage_blocks", "ruby_block"),
				Arguments.of("c/tags/block/storage_blocks", "ruby_block"),
				Arguments.of("c/tags/item/storage_blocks/ruby", "ruby_block"),
				Arguments.of("c/tags/block/storage_blocks/ruby", "ruby_block"),
				Arguments.of("c/tags/item/storage_blocks", "sapphire_block"),
				Arguments.of("c/tags/block/storage_blocks", "sapphire_block"),
				Arguments.of("c/tags/item/storage_blocks/sapphire", "sapphire_block"),
				Arguments.of("c/tags/block/storage_blocks/sapphire", "sapphire_block"),
				Arguments.of("c/tags/block/ores_in_ground/stone", "ruby_ore"),
				Arguments.of("c/tags/block/ores_in_ground/stone", "sapphire_ore"),
				Arguments.of("c/tags/block/ores_in_ground/stone", "silver_ore"),
				Arguments.of("c/tags/block/ores_in_ground/stone", "tungsten_ore"),
				Arguments.of("c/tags/block/ores_in_ground/stone", "nikolite_ore"),
				Arguments.of("c/tags/item/gems", "ruby"),
				Arguments.of("c/tags/item/gems/ruby", "ruby"),
				Arguments.of("c/tags/item/gems", "sapphire"),
				Arguments.of("c/tags/item/gems/sapphire", "sapphire"));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsTheId(String tag, String id) throws IOException {
		assertTrue(tagged(tag, id), tag + " without " + id);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("silver_ingot_from_smelting_silver_ore", "{\"result\": {\"id\": \"good-old-times:silver_ingot\"}, \"type\": \"minecraft:smelting\", \"cookingtime\": 200, \"ingredient\": \"good-old-times:silver_ore\", \"experience\": 0.7}"),
				Arguments.of("silver_ingot_from_blasting_silver_ore", "{\"result\": {\"id\": \"good-old-times:silver_ingot\"}, \"type\": \"minecraft:blasting\", \"cookingtime\": 100, \"ingredient\": \"good-old-times:silver_ore\", \"experience\": 0.7}"),
				Arguments.of("ruby_block", "{\"result\": {\"id\": \"good-old-times:ruby_block\"}, \"type\": \"minecraft:crafting_shaped\", \"category\": \"building\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"#c:gems/ruby\"}}"),
				Arguments.of("sapphire_block", "{\"result\": {\"id\": \"good-old-times:sapphire_block\"}, \"type\": \"minecraft:crafting_shaped\", \"category\": \"building\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"#c:gems/sapphire\"}}"),
				Arguments.of("ruby_from_ruby_block", "{\"result\": {\"id\": \"good-old-times:ruby\", \"count\": 9}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:ruby_block\"]}"),
				Arguments.of("sapphire_from_sapphire_block", "{\"result\": {\"id\": \"good-old-times:sapphire\", \"count\": 9}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:sapphire_block\"]}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	/** Whether the generated tag holds the id; a tag with no file holds nothing. */
	private static boolean tagged(String tag, String id) throws IOException {
		Path file = DATA.resolve(tag + ".json");
		return Files.isRegularFile(file) && read(file).getAsJsonArray("values").contains(new JsonPrimitive(NS + id));
	}

	/** Every {@code name} under {@code json}, in file order. */
	private static void itemNames(JsonElement json, List<String> into) {
		if (json.isJsonArray()) {
			json.getAsJsonArray().forEach(one -> itemNames(one, into));
		} else if (json.isJsonObject()) {
			json.getAsJsonObject().entrySet().forEach(entry -> {
				if (entry.getKey().equals("name")) {
					into.add(entry.getValue().getAsString());
				} else {
					itemNames(entry.getValue(), into);
				}
			});
		}
	}
}
