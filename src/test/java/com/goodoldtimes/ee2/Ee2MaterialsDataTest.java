package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of Equivalent Exchange 2 materials written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2MaterialsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.low_covalence_dust", "Low Covalence Dust", "Pó de Covalência Baixa"),
				Arguments.of("item.good-old-times.medium_covalence_dust", "Medium Covalence Dust", "Pó de Covalência Média"),
				Arguments.of("item.good-old-times.high_covalence_dust", "High Covalence Dust", "Pó de Covalência Alta"),
				Arguments.of("item.good-old-times.alchemical_coal", "Alchemical Coal", "Carvão Alquímico"),
				Arguments.of("item.good-old-times.mobius_fuel", "Mobius Fuel", "Combustível Mobius"),
				Arguments.of("item.good-old-times.aeternalis_fuel", "Aeternalis Fuel", "Combustível Aeternalis"),
				Arguments.of("item.good-old-times.dark_matter", "Dark Matter", "Matéria Escura"),
				Arguments.of("item.good-old-times.red_matter", "Red Matter", "Matéria Vermelha"),
				Arguments.of("block.good-old-times.dark_matter_block", "Dark Matter Block", "Bloco de Matéria Escura"),
				Arguments.of("block.good-old-times.red_matter_block", "Red Matter Block", "Bloco de Matéria Vermelha"),
				Arguments.of("item.good-old-times.iron_band", "Iron Band", "Anel de Ferro"));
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
				Arguments.of("low_covalence_dust", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("medium_covalence_dust", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("high_covalence_dust", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("alchemical_coal", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("mobius_fuel", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("aeternalis_fuel", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("dark_matter", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("red_matter", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("dark_matter_block", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("red_matter_block", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("iron_band", "item", "layer0", "minecraft:item/generated"));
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
				Arguments.of("dark_matter_block", List.of(NS + "dark_matter_block"), "pickaxe", "any"),
				Arguments.of("red_matter_block", List.of(NS + "red_matter_block"), "pickaxe", "any"));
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

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("low_covalence_dust", "{\"result\": {\"id\": \"good-old-times:low_covalence_dust\", \"count\": 40}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"minecraft:cobblestone\", \"minecraft:cobblestone\", \"minecraft:cobblestone\", \"minecraft:cobblestone\", \"minecraft:cobblestone\", \"minecraft:cobblestone\", \"minecraft:cobblestone\", \"minecraft:cobblestone\", \"minecraft:charcoal\"]}"),
				Arguments.of("medium_covalence_dust", "{\"result\": {\"id\": \"good-old-times:medium_covalence_dust\", \"count\": 40}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"minecraft:iron_ingot\", \"minecraft:redstone\"]}"),
				Arguments.of("high_covalence_dust", "{\"result\": {\"id\": \"good-old-times:high_covalence_dust\", \"count\": 40}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"minecraft:diamond\", \"minecraft:coal\"]}"),
				Arguments.of("dark_matter", "{\"result\": {\"id\": \"good-old-times:dark_matter\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"FFF\", \"FDF\", \"FFF\"], \"key\": {\"F\": \"good-old-times:aeternalis_fuel\", \"D\": \"minecraft:diamond_block\"}}"),
				Arguments.of("red_matter", "{\"result\": {\"id\": \"good-old-times:red_matter\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"FFF\", \"DDD\", \"FFF\"], \"key\": {\"F\": \"good-old-times:aeternalis_fuel\", \"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("dark_matter_block", "{\"result\": {\"id\": \"good-old-times:dark_matter_block\", \"count\": 4}, \"category\": \"building\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DD\", \"DD\"], \"key\": {\"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("red_matter_block", "{\"result\": {\"id\": \"good-old-times:red_matter_block\", \"count\": 4}, \"category\": \"building\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DD\", \"DD\"], \"key\": {\"D\": \"good-old-times:red_matter\"}}"),
				Arguments.of("iron_band", "{\"result\": {\"id\": \"good-old-times:iron_band\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"III\", \"ILI\", \"III\"], \"key\": {\"I\": \"minecraft:iron_ingot\", \"L\": \"minecraft:lava_bucket\"}}"));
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
