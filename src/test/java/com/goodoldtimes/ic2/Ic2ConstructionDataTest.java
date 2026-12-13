package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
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
 * Reads the construction block data written by {@code runDatagen}, the lang files and the
 * textures as plain files: recipes, loot, tags, models, names. No game class is loaded.
 */
class Ic2ConstructionDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path MOD = DATA.resolve("good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");

	static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static List<String> values(String tag) throws IOException {
		return read(DATA.resolve(tag)).getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList();
	}

	private static List<String> strings(JsonArray array) {
		return array.asList().stream().map(JsonElement::getAsString).toList();
	}

	private static JsonObject recipe(String id) throws IOException {
		return read(MOD.resolve("recipe/" + id + ".json"));
	}

	/** Recipe id, metal ingot tag, block id. */
	static Stream<Arguments> storageBlocks() {
		return Stream.of(
				Arguments.of("bronze", "#c:ingots/bronze", "good-old-times:bronze_ingot"),
				Arguments.of("uranium", "#c:ingots/uranium", "good-old-times:uranium_ingot"));
	}

	@ParameterizedTest
	@MethodSource("storageBlocks")
	void nineIngotsMakeTheBlockAndTheBlockGivesThemBack(String metal, String ingots, String ingot) throws IOException {
		String block = "good-old-times:" + metal + "_block";
		JsonObject shaped = recipe(metal + "_block");
		assertEquals("minecraft:crafting_shaped", shaped.get("type").getAsString());
		assertEquals(List.of("###", "###", "###"), strings(shaped.getAsJsonArray("pattern")));
		assertEquals(ingots, shaped.getAsJsonObject("key").get("#").getAsString());
		assertEquals(block, shaped.getAsJsonObject("result").get("id").getAsString());
		assertTrue(!shaped.getAsJsonObject("result").has("count") || shaped.getAsJsonObject("result").get("count").getAsInt() == 1);

		JsonObject back = recipe(metal + "_ingot_from_" + metal + "_block");
		assertEquals("minecraft:crafting_shapeless", back.get("type").getAsString());
		assertEquals(List.of(block), strings(back.getAsJsonArray("ingredients")));
		assertEquals(ingot, back.getAsJsonObject("result").get("id").getAsString());
		assertEquals(9, back.getAsJsonObject("result").get("count").getAsInt());
	}

	/** Recipe id, pattern, key letter to ingredient, result id, result count. */
	static Stream<Arguments> shapedRecipes() {
		return Stream.of(
				Arguments.of("reinforced_stone", List.of("SSS", "SAS", "SSS"),
						Map.of("S", "minecraft:stone", "A", "good-old-times:advanced_alloy"), "good-old-times:reinforced_stone", 8),
				Arguments.of("reinforced_glass", List.of("GAG", "GGG", "GAG"),
						Map.of("G", "minecraft:glass", "A", "good-old-times:advanced_alloy"), "good-old-times:reinforced_glass", 7),
				Arguments.of("reinforced_glass_sideways", List.of("GGG", "AGA", "GGG"),
						Map.of("G", "minecraft:glass", "A", "good-old-times:advanced_alloy"), "good-old-times:reinforced_glass", 7),
				Arguments.of("reinforced_door", List.of("SS", "SS", "SS"),
						Map.of("S", "good-old-times:reinforced_stone"), "good-old-times:reinforced_door", 1),
				Arguments.of("iron_fence", List.of("III", "III"),
						Map.of("I", "#c:ingots/refined_iron"), "good-old-times:iron_fence", 12),
				Arguments.of("rubber_sheet", List.of("RRR", "RRR"),
						Map.of("R", "good-old-times:rubber"), "good-old-times:rubber_sheet", 3),
				Arguments.of("scaffold", List.of("PPP", " s ", "s s"),
						Map.of("P", "#minecraft:planks", "s", "minecraft:stick"), "good-old-times:scaffold", 16),
				Arguments.of("iron_scaffold", List.of("PPP", " s ", "s s"),
						Map.of("P", "#c:ingots/refined_iron", "s", "good-old-times:iron_fence"), "good-old-times:iron_scaffold", 16));
	}

	@ParameterizedTest
	@MethodSource("shapedRecipes")
	void shapedRecipeAsIn125(String id, List<String> pattern, Map<String, String> key, String result, int count) throws IOException {
		JsonObject json = recipe(id);
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		assertEquals(pattern, strings(json.getAsJsonArray("pattern")));
		Map<String, String> actual = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> actual.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(new TreeMap<>(key), actual);
		JsonObject output = json.getAsJsonObject("result");
		assertEquals(result, output.get("id").getAsString());
		assertEquals(count, output.has("count") ? output.get("count").getAsInt() : 1);
	}

	/** The reinforced glass drops only to Silk Touch, as the game's glass. */
	@Test
	void reinforcedGlassDropsOnlyToSilkTouch() throws IOException {
		JsonObject pool = read(MOD.resolve("loot_table/blocks/reinforced_glass.json")).getAsJsonArray("pools").get(0).getAsJsonObject();
		assertEquals("minecraft:tool/can_silk_touch", pool.get("condition").getAsString());
		assertEquals("good-old-times:reinforced_glass", pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
	}

	/** One door item, and only from the lower half. */
	@Test
	void reinforcedDoorDropsOneDoorFromItsLowerHalf() throws IOException {
		String json = read(MOD.resolve("loot_table/blocks/reinforced_door.json")).toString();
		assertTrue(json.contains("\"name\":\"good-old-times:reinforced_door\""), json);
		assertTrue(json.contains("\"half\":\"lower\""), json);
	}

	@Test
	void reinforcedDoorUsesTheDoorModelsAndAFlatItem() throws IOException {
		JsonObject bottom = read(ASSETS.resolve("models/block/reinforced_door_bottom_left.json"));
		assertEquals("minecraft:block/door_bottom_left", bottom.get("parent").getAsString());
		assertEquals("good-old-times:block/reinforced_door_top", bottom.getAsJsonObject("textures").get("top").getAsString());
		assertEquals("good-old-times:block/reinforced_door_bottom", bottom.getAsJsonObject("textures").get("bottom").getAsString());
		JsonObject item = read(ASSETS.resolve("models/item/reinforced_door.json"));
		assertEquals("good-old-times:item/reinforced_door", item.getAsJsonObject("textures").get("layer0").getAsString());
	}

	/** The iron fence: the game's post always, a rail on each joined side, the game's fence item model. */
	@Test
	void ironFenceUsesTheGameFenceModels() throws IOException {
		JsonArray multipart = read(ASSETS.resolve("blockstates/iron_fence.json")).getAsJsonArray("multipart");
		assertEquals(5, multipart.size());
		assertEquals("good-old-times:block/iron_fence_post",
				multipart.get(0).getAsJsonObject().getAsJsonObject("apply").get("model").getAsString());
		String parts = multipart.toString();
		for (String side : List.of("north", "east", "south", "west")) {
			assertTrue(parts.contains("{\"" + side + "\":\"true\"}"), "no rail for " + side + ": " + parts);
		}
		assertEquals("minecraft:block/fence_post", read(ASSETS.resolve("models/block/iron_fence_post.json")).get("parent").getAsString());
		assertEquals("minecraft:block/fence_side", read(ASSETS.resolve("models/block/iron_fence_side.json")).get("parent").getAsString());
		JsonObject inventory = read(ASSETS.resolve("models/block/iron_fence_inventory.json"));
		assertEquals("minecraft:block/fence_inventory", inventory.get("parent").getAsString());
		assertEquals("good-old-times:block/iron_fence", inventory.getAsJsonObject("textures").get("texture").getAsString());
	}

	/** The rubber sheet is the game's two-pixel layer with its own texture. */
	@Test
	void rubberSheetIsATwoPixelLayer() throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/rubber_sheet.json"));
		assertEquals("minecraft:block/snow_height2", model.get("parent").getAsString());
		assertEquals("good-old-times:block/rubber_sheet", model.getAsJsonObject("textures").get("texture").getAsString());
	}

	/** Scaffold id, reinforced strength, reinforcement item, how many. */
	static Stream<Arguments> scaffolds() {
		return Stream.of(
				Arguments.of("scaffold", 5, "minecraft:stick", 2),
				Arguments.of("iron_scaffold", 12, "good-old-times:iron_fence", 1));
	}

	/** The scaffold drops itself, plus what reinforced it when broken at the reinforced strength. */
	@ParameterizedTest
	@MethodSource("scaffolds")
	void scaffoldDropsItselfAndItsReinforcement(String id, int reinforced, String reinforcement, int count) throws IOException {
		JsonArray pools = read(MOD.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
		assertEquals(2, pools.size());
		assertEquals("good-old-times:" + id, pools.get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
		String extra = pools.get(1).toString();
		assertTrue(extra.contains("\"name\":\"" + reinforcement + "\""), extra);
		assertTrue(extra.contains("\"strength\":\"" + reinforced + "\""), extra);
		assertTrue(extra.contains("\"count\":" + count), extra);
	}

	/** The reinforced strength shows the reinforced sides; every other strength the plain column. */
	@ParameterizedTest
	@MethodSource("scaffolds")
	void scaffoldLooksReinforcedOnlyAtTheReinforcedStrength(String id, int reinforced, String reinforcement, int count) throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(13, variants.size());
		for (int strength = 0; strength <= 12; strength++) {
			String model = variants.getAsJsonObject("strength=" + strength).get("model").getAsString();
			assertEquals("good-old-times:block/" + id + (strength == reinforced ? "_reinforced" : ""), model, "strength " + strength);
		}
		JsonObject plain = read(ASSETS.resolve("models/block/" + id + ".json"));
		assertEquals("minecraft:block/cube_column", plain.get("parent").getAsString());
		assertEquals("good-old-times:block/" + id + "_top", plain.getAsJsonObject("textures").get("end").getAsString());
		assertEquals("good-old-times:block/" + id + "_side", plain.getAsJsonObject("textures").get("side").getAsString());
		assertEquals("good-old-times:block/" + id + "_reinforced",
				read(ASSETS.resolve("models/block/" + id + "_reinforced.json")).getAsJsonObject("textures").get("side").getAsString());
	}

	/** One pool that survives the explosion and gives the block itself. */
	@ParameterizedTest
	@ValueSource(strings = {"bronze_block", "uranium_block", "reinforced_stone", "iron_fence", "rubber_sheet"})
	void blockDropsItself(String id) throws IOException {
		JsonObject json = read(MOD.resolve("loot_table/blocks/" + id + ".json"));
		JsonArray pools = json.getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonObject pool = pools.get(0).getAsJsonObject();
		assertEquals("minecraft:survives_explosion", pool.getAsJsonObject("condition").get("type").getAsString());
		JsonArray entries = pool.getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals("good-old-times:" + id, entries.get(0).getAsJsonObject().get("name").getAsString());
	}

	/** Tag file, the ids it must hold exactly ({@code null}: only contains). */
	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/block/storage_blocks/bronze.json", List.of("good-old-times:bronze_block")),
				Arguments.of("c/tags/block/storage_blocks/uranium.json", List.of("good-old-times:uranium_block")),
				Arguments.of("c/tags/item/storage_blocks/bronze.json", List.of("good-old-times:bronze_block")),
				Arguments.of("c/tags/item/storage_blocks/uranium.json", List.of("good-old-times:uranium_block")));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsExactlyTheListedIds(String file, List<String> expected) throws IOException {
		assertEquals(expected, values(file));
	}

	/** Mining tag file, a block it must hold. */
	static Stream<Arguments> miningTags() {
		return Stream.of(
				Arguments.of("minecraft/tags/block/mineable/pickaxe.json", "good-old-times:bronze_block"),
				Arguments.of("minecraft/tags/block/mineable/pickaxe.json", "good-old-times:uranium_block"),
				Arguments.of("minecraft/tags/block/mineable/pickaxe.json", "good-old-times:reinforced_stone"),
				Arguments.of("minecraft/tags/block/needs_iron_tool.json", "good-old-times:reinforced_stone"),
				Arguments.of("minecraft/tags/block/mineable/pickaxe.json", "good-old-times:reinforced_door"),
				Arguments.of("minecraft/tags/block/needs_iron_tool.json", "good-old-times:reinforced_door"),
				Arguments.of("minecraft/tags/block/doors.json", "good-old-times:reinforced_door"),
				Arguments.of("minecraft/tags/block/mineable/pickaxe.json", "good-old-times:iron_fence"),
				Arguments.of("minecraft/tags/block/mineable/axe.json", "good-old-times:scaffold"),
				Arguments.of("minecraft/tags/block/mineable/pickaxe.json", "good-old-times:iron_scaffold"));
	}

	@ParameterizedTest
	@MethodSource("miningTags")
	void miningTagHoldsTheBlock(String file, String id) throws IOException {
		assertTrue(values(file).contains(id), file + " lacks " + id);
	}

	@ParameterizedTest
	@ValueSource(strings = {"bronze_block", "reinforced_stone", "reinforced_glass"})
	void sameTextureAllRound(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/" + id + ".json"));
		assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());
		assertEquals("good-old-times:block/" + id, model.getAsJsonObject("textures").get("all").getAsString());
	}

	@ParameterizedTest
	@ValueSource(strings = {"uranium_block"})
	void ownTopAndBottom(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/" + id + ".json"));
		assertEquals("minecraft:block/cube_column", model.get("parent").getAsString());
		JsonObject textures = model.getAsJsonObject("textures");
		assertEquals("good-old-times:block/" + id + "_top", textures.get("end").getAsString());
		assertEquals("good-old-times:block/" + id + "_side", textures.get("side").getAsString());
	}

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.bronze_block", "Block of Bronze", "Bloco de Bronze"),
				Arguments.of("block.good-old-times.uranium_block", "Block of Uranium", "Bloco de Urânio"),
				Arguments.of("tag.item.c.storage_blocks.bronze", "Bronze Storage Blocks", "Blocos de Bronze"),
				Arguments.of("tag.item.c.storage_blocks.uranium", "Uranium Storage Blocks", "Blocos de Urânio"),
				Arguments.of("tag.block.c.storage_blocks.bronze", "Bronze Storage Blocks", "Blocos de Bronze"),
				Arguments.of("tag.block.c.storage_blocks.uranium", "Uranium Storage Blocks", "Blocos de Urânio"),
				Arguments.of("block.good-old-times.reinforced_stone", "Reinforced Stone", "Pedra Reforçada"),
				Arguments.of("block.good-old-times.reinforced_glass", "Reinforced Glass", "Vidro Reforçado"),
				Arguments.of("block.good-old-times.reinforced_door", "Reinforced Door", "Porta Reforçada"),
				Arguments.of("block.good-old-times.iron_fence", "Iron Fence", "Grade de Ferro"),
				Arguments.of("block.good-old-times.rubber_sheet", "Rubber Sheet", "Folha de Borracha"),
				Arguments.of("block.good-old-times.scaffold", "Scaffold", "Andaime"),
				Arguments.of("block.good-old-times.iron_scaffold", "Iron Scaffold", "Andaime de Ferro"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}

	@ParameterizedTest
	@ValueSource(strings = {"block/bronze_block.png", "block/uranium_block_side.png", "block/uranium_block_top.png",
			"block/reinforced_stone.png", "block/reinforced_glass.png", "block/reinforced_door_top.png", "block/reinforced_door_bottom.png",
			"item/reinforced_door.png", "block/iron_fence.png", "block/rubber_sheet.png",
			"block/scaffold_side.png", "block/scaffold_reinforced.png", "block/scaffold_top.png",
			"block/iron_scaffold_side.png", "block/iron_scaffold_reinforced.png", "block/iron_scaffold_top.png"})
	void textureIsSixteenSquare(String path) throws IOException {
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve(path));
	}
}
