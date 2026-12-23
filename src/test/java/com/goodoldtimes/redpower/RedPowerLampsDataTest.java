package com.goodoldtimes.redpower;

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
 * Reads the data of RedPower lighting written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerLampsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.white_lamp", "White Lamp", "Lâmpada Branca"),
				Arguments.of("block.good-old-times.orange_lamp", "Orange Lamp", "Lâmpada Laranja"),
				Arguments.of("block.good-old-times.magenta_lamp", "Magenta Lamp", "Lâmpada Magenta"),
				Arguments.of("block.good-old-times.light_blue_lamp", "Light Blue Lamp", "Lâmpada Azul-Clara"),
				Arguments.of("block.good-old-times.yellow_lamp", "Yellow Lamp", "Lâmpada Amarela"),
				Arguments.of("block.good-old-times.lime_lamp", "Lime Lamp", "Lâmpada Verde-Limão"),
				Arguments.of("block.good-old-times.pink_lamp", "Pink Lamp", "Lâmpada Rosa"),
				Arguments.of("block.good-old-times.gray_lamp", "Gray Lamp", "Lâmpada Cinza"),
				Arguments.of("block.good-old-times.light_gray_lamp", "Light Gray Lamp", "Lâmpada Cinza-Clara"),
				Arguments.of("block.good-old-times.cyan_lamp", "Cyan Lamp", "Lâmpada Ciano"),
				Arguments.of("block.good-old-times.purple_lamp", "Purple Lamp", "Lâmpada Roxa"),
				Arguments.of("block.good-old-times.blue_lamp", "Blue Lamp", "Lâmpada Azul"),
				Arguments.of("block.good-old-times.brown_lamp", "Brown Lamp", "Lâmpada Marrom"),
				Arguments.of("block.good-old-times.green_lamp", "Green Lamp", "Lâmpada Verde"),
				Arguments.of("block.good-old-times.red_lamp", "Red Lamp", "Lâmpada Vermelha"),
				Arguments.of("block.good-old-times.black_lamp", "Black Lamp", "Lâmpada Preta"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Id, items its loot table names (the block first when Silk Touch matters), mining tool, lowest tier. */
	static Stream<Arguments> blocks() {
		return Stream.of(
				Arguments.of("white_lamp", List.of(NS + "white_lamp"), "none", "any"),
				Arguments.of("orange_lamp", List.of(NS + "orange_lamp"), "none", "any"),
				Arguments.of("magenta_lamp", List.of(NS + "magenta_lamp"), "none", "any"),
				Arguments.of("light_blue_lamp", List.of(NS + "light_blue_lamp"), "none", "any"),
				Arguments.of("yellow_lamp", List.of(NS + "yellow_lamp"), "none", "any"),
				Arguments.of("lime_lamp", List.of(NS + "lime_lamp"), "none", "any"),
				Arguments.of("pink_lamp", List.of(NS + "pink_lamp"), "none", "any"),
				Arguments.of("gray_lamp", List.of(NS + "gray_lamp"), "none", "any"),
				Arguments.of("light_gray_lamp", List.of(NS + "light_gray_lamp"), "none", "any"),
				Arguments.of("cyan_lamp", List.of(NS + "cyan_lamp"), "none", "any"),
				Arguments.of("purple_lamp", List.of(NS + "purple_lamp"), "none", "any"),
				Arguments.of("blue_lamp", List.of(NS + "blue_lamp"), "none", "any"),
				Arguments.of("brown_lamp", List.of(NS + "brown_lamp"), "none", "any"),
				Arguments.of("green_lamp", List.of(NS + "green_lamp"), "none", "any"),
				Arguments.of("red_lamp", List.of(NS + "red_lamp"), "none", "any"),
				Arguments.of("black_lamp", List.of(NS + "black_lamp"), "none", "any"));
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
				Arguments.of("white_lamp", "{\"result\": {\"id\": \"good-old-times:white_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:white_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("orange_lamp", "{\"result\": {\"id\": \"good-old-times:orange_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:orange_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("magenta_lamp", "{\"result\": {\"id\": \"good-old-times:magenta_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:magenta_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("light_blue_lamp", "{\"result\": {\"id\": \"good-old-times:light_blue_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:light_blue_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("yellow_lamp", "{\"result\": {\"id\": \"good-old-times:yellow_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:yellow_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("lime_lamp", "{\"result\": {\"id\": \"good-old-times:lime_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:lime_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("pink_lamp", "{\"result\": {\"id\": \"good-old-times:pink_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:pink_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("gray_lamp", "{\"result\": {\"id\": \"good-old-times:gray_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:gray_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("light_gray_lamp", "{\"result\": {\"id\": \"good-old-times:light_gray_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:light_gray_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("cyan_lamp", "{\"result\": {\"id\": \"good-old-times:cyan_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:cyan_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("purple_lamp", "{\"result\": {\"id\": \"good-old-times:purple_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:purple_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("blue_lamp", "{\"result\": {\"id\": \"good-old-times:blue_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:blue_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("brown_lamp", "{\"result\": {\"id\": \"good-old-times:brown_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:brown_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("green_lamp", "{\"result\": {\"id\": \"good-old-times:green_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:green_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("red_lamp", "{\"result\": {\"id\": \"good-old-times:red_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:red_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("black_lamp", "{\"result\": {\"id\": \"good-old-times:black_lamp\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GLG\", \"GLG\", \"GRG\"], \"key\": {\"L\": \"good-old-times:black_lumar\", \"G\": \"minecraft:glass\", \"R\": \"minecraft:redstone\"}}"));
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
