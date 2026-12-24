package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Forestry backpacks written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class ForestryBackpacksDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.miner_backpack", "Miner's Backpack", "Mochila do Minerador"),
				Arguments.of("item.good-old-times.digger_backpack", "Digger's Backpack", "Mochila do Escavador"),
				Arguments.of("item.good-old-times.forester_backpack", "Forester's Backpack", "Mochila do Silvicultor"),
				Arguments.of("item.good-old-times.hunter_backpack", "Hunter's Backpack", "Mochila do Caçador"),
				Arguments.of("item.good-old-times.adventurer_backpack", "Adventurer's Backpack", "Mochila do Aventureiro"),
				Arguments.of("item.good-old-times.builder_backpack", "Builder's Backpack", "Mochila do Construtor"),
				Arguments.of("item.good-old-times.woven_miner_backpack", "Woven Miner's Backpack", "Mochila Tecida do Minerador"),
				Arguments.of("item.good-old-times.woven_digger_backpack", "Woven Digger's Backpack", "Mochila Tecida do Escavador"),
				Arguments.of("item.good-old-times.woven_forester_backpack", "Woven Forester's Backpack", "Mochila Tecida do Silvicultor"),
				Arguments.of("item.good-old-times.woven_hunter_backpack", "Woven Hunter's Backpack", "Mochila Tecida do Caçador"),
				Arguments.of("item.good-old-times.woven_adventurer_backpack", "Woven Adventurer's Backpack", "Mochila Tecida do Aventureiro"),
				Arguments.of("item.good-old-times.woven_builder_backpack", "Woven Builder's Backpack", "Mochila Tecida do Construtor"),
				Arguments.of("item.good-old-times.apiarist_bag", "Apiarist's Bag", "Bolsa do Apicultor"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("miner_backpack", "{\"result\": {\"id\": \"good-old-times:miner_backpack\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SWS\", \"KCK\", \"SWS\"], \"key\": {\"S\": \"minecraft:string\", \"W\": \"#minecraft:wool\", \"K\": \"minecraft:iron_ingot\", \"C\": \"minecraft:chest\"}}"),
				Arguments.of("digger_backpack", "{\"result\": {\"id\": \"good-old-times:digger_backpack\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SWS\", \"KCK\", \"SWS\"], \"key\": {\"S\": \"minecraft:string\", \"W\": \"#minecraft:wool\", \"K\": \"minecraft:stone\", \"C\": \"minecraft:chest\"}}"),
				Arguments.of("forester_backpack", "{\"result\": {\"id\": \"good-old-times:forester_backpack\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SWS\", \"KCK\", \"SWS\"], \"key\": {\"S\": \"minecraft:string\", \"W\": \"#minecraft:wool\", \"K\": \"#minecraft:logs\", \"C\": \"minecraft:chest\"}}"),
				Arguments.of("hunter_backpack", "{\"result\": {\"id\": \"good-old-times:hunter_backpack\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SWS\", \"KCK\", \"SWS\"], \"key\": {\"S\": \"minecraft:string\", \"W\": \"#minecraft:wool\", \"K\": \"minecraft:feather\", \"C\": \"minecraft:chest\"}}"),
				Arguments.of("adventurer_backpack", "{\"result\": {\"id\": \"good-old-times:adventurer_backpack\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SWS\", \"KCK\", \"SWS\"], \"key\": {\"S\": \"minecraft:string\", \"W\": \"#minecraft:wool\", \"K\": \"minecraft:bone\", \"C\": \"minecraft:chest\"}}"),
				Arguments.of("builder_backpack", "{\"result\": {\"id\": \"good-old-times:builder_backpack\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SWS\", \"KCK\", \"SWS\"], \"key\": {\"S\": \"minecraft:string\", \"W\": \"#minecraft:wool\", \"K\": \"minecraft:clay_ball\", \"C\": \"minecraft:chest\"}}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	/** Recipe type, recipe id. */
	static Stream<Arguments> machineRecipes() {
		return Stream.of(
				Arguments.of("forestry_carpenter", "woven_miner_backpack"),
				Arguments.of("forestry_carpenter", "woven_digger_backpack"),
				Arguments.of("forestry_carpenter", "woven_forester_backpack"),
				Arguments.of("forestry_carpenter", "woven_hunter_backpack"),
				Arguments.of("forestry_carpenter", "woven_adventurer_backpack"),
				Arguments.of("forestry_carpenter", "woven_builder_backpack"));
	}

	@ParameterizedTest
	@MethodSource("machineRecipes")
	void machineRecipeIsWritten(String type, String id) throws IOException {
		assertEquals(NS + type, read(DATA.resolve("good-old-times/recipe/" + type + "/" + id + ".json")).get("type").getAsString(), id);
	}

	private static final List<String> KINDS = List.of("miner", "digger", "forester", "hunter", "adventurer", "builder", "apiarist");

	/** What a backpack stores, as written: item ids and tags. */
	private static List<String> accepted(String kind) throws IOException {
		return read(DATA.resolve("good-old-times/tags/item/backpack/" + kind + ".json")).getAsJsonArray("values").asList().stream()
				.map(JsonElement::getAsString).toList();
	}

	@Test
	void thirteenItemsHaveAnItemModel() throws IOException {
		Set<String> items = names().map(row -> row.get()[0].toString().replace("item.good-old-times.", "")).collect(Collectors.toSet());
		assertEquals(13, items.size());
		for (String item : items) {
			JsonObject model = read(Path.of("src/main/generated/assets/good-old-times/items/" + item + ".json")).getAsJsonObject("model");
			assertEquals(NS + "backpack_mode", model.get("component").getAsString(), item);
			assertEquals(4, model.getAsJsonArray("cases").size(), item);
		}
	}

	@Test
	void everyKindHasItsTag() throws IOException {
		for (String kind : KINDS) {
			assertEquals(kind.equals("adventurer"), accepted(kind).isEmpty(), kind);
		}
	}

	@Test
	void minerStoresOresAndWhatTheyGive() throws IOException {
		assertTrue(accepted("miner").containsAll(List.of("minecraft:obsidian", "minecraft:coal", "minecraft:redstone", "minecraft:glowstone_dust",
				NS + "uranium_drop", "#c:ores", "#c:gems", "#c:ingots", "#c:raw_materials", "#c:ores/apatite", "#c:gems/apatite")));
		assertEquals(List.of(NS + "apatite"), values("c/tags/item/gems/apatite.json"));
		assertEquals(List.of(NS + "apatite_ore"), values("c/tags/item/ores/apatite.json"));
	}

	@Test
	void foresterStoresTheFamiliesOfToday() throws IOException {
		assertTrue(accepted("forester").containsAll(List.of("#minecraft:logs", "#minecraft:saplings", "#minecraft:leaves", "#minecraft:small_flowers",
				NS + "rubber_sapling", NS + "rubber_leaves", "minecraft:dead_bush", "minecraft:golden_apple")));
		assertTrue(values("minecraft/tags/item/logs.json").contains(NS + "rubber_wood"));
	}

	@Test
	void theOtherKindsKeepTheOriginalLists() throws IOException {
		assertEquals(9, accepted("digger").size());
		assertEquals(22, accepted("hunter").size());
		assertTrue(accepted("hunter").contains("#minecraft:wool"));
		assertEquals(34, accepted("builder").size());
		assertEquals(List.of("#" + NS + "bees"), accepted("apiarist"));
	}

	private static List<String> values(String tag) throws IOException {
		return read(DATA.resolve(tag)).getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList();
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
