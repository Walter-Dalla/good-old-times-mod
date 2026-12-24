package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of Equivalent Exchange 2 alchemy bags written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2BagDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.white_alchemy_bag", "White Alchemy Bag", "Bolsa Alquímica Branca"),
				Arguments.of("item.good-old-times.orange_alchemy_bag", "Orange Alchemy Bag", "Bolsa Alquímica Laranja"),
				Arguments.of("item.good-old-times.magenta_alchemy_bag", "Magenta Alchemy Bag", "Bolsa Alquímica Magenta"),
				Arguments.of("item.good-old-times.light_blue_alchemy_bag", "Light Blue Alchemy Bag", "Bolsa Alquímica Azul-clara"),
				Arguments.of("item.good-old-times.yellow_alchemy_bag", "Yellow Alchemy Bag", "Bolsa Alquímica Amarela"),
				Arguments.of("item.good-old-times.lime_alchemy_bag", "Lime Alchemy Bag", "Bolsa Alquímica Verde-limão"),
				Arguments.of("item.good-old-times.pink_alchemy_bag", "Pink Alchemy Bag", "Bolsa Alquímica Rosa"),
				Arguments.of("item.good-old-times.gray_alchemy_bag", "Gray Alchemy Bag", "Bolsa Alquímica Cinza"),
				Arguments.of("item.good-old-times.light_gray_alchemy_bag", "Light Gray Alchemy Bag", "Bolsa Alquímica Cinza-clara"),
				Arguments.of("item.good-old-times.cyan_alchemy_bag", "Cyan Alchemy Bag", "Bolsa Alquímica Ciano"),
				Arguments.of("item.good-old-times.purple_alchemy_bag", "Purple Alchemy Bag", "Bolsa Alquímica Roxa"),
				Arguments.of("item.good-old-times.blue_alchemy_bag", "Blue Alchemy Bag", "Bolsa Alquímica Azul"),
				Arguments.of("item.good-old-times.brown_alchemy_bag", "Brown Alchemy Bag", "Bolsa Alquímica Marrom"),
				Arguments.of("item.good-old-times.green_alchemy_bag", "Green Alchemy Bag", "Bolsa Alquímica Verde"),
				Arguments.of("item.good-old-times.red_alchemy_bag", "Red Alchemy Bag", "Bolsa Alquímica Vermelha"),
				Arguments.of("item.good-old-times.black_alchemy_bag", "Black Alchemy Bag", "Bolsa Alquímica Preta"),
				Arguments.of("item.good-old-times.loot_ball", "Loot Ball", "Bola de Saque"),
				Arguments.of("entity.good-old-times.loot_ball", "Loot Ball", "Bola de Saque"),
				Arguments.of("tag.item.good-old-times.ee2.alchemy_bags", "Alchemy Bags", "Bolsas Alquímicas"));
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
				Arguments.of("white_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("orange_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("magenta_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("light_blue_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("yellow_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("lime_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("pink_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("gray_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("light_gray_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("cyan_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("purple_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("blue_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("brown_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("green_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("red_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("black_alchemy_bag", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("loot_ball", "item", "layer0", "minecraft:item/generated"));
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

	/** Tag file, id it holds. */
	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "white_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "orange_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "magenta_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "light_blue_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "yellow_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "lime_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "pink_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "gray_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "light_gray_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "cyan_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "purple_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "blue_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "brown_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "green_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "red_alchemy_bag"),
				Arguments.of("good-old-times/tags/item/ee2/alchemy_bags", "black_alchemy_bag"));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsTheId(String tag, String id) throws IOException {
		assertTrue(tagged(tag, id), tag + " without " + id);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("white_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:white_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:white_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("white_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:white_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:white_dye\"]}"),
				Arguments.of("orange_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:orange_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:orange_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("orange_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:orange_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:orange_dye\"]}"),
				Arguments.of("magenta_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:magenta_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:magenta_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("magenta_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:magenta_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:magenta_dye\"]}"),
				Arguments.of("light_blue_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:light_blue_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:light_blue_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("light_blue_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:light_blue_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:light_blue_dye\"]}"),
				Arguments.of("yellow_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:yellow_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:yellow_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("yellow_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:yellow_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:yellow_dye\"]}"),
				Arguments.of("lime_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:lime_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:lime_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("lime_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:lime_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:lime_dye\"]}"),
				Arguments.of("pink_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:pink_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:pink_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("pink_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:pink_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:pink_dye\"]}"),
				Arguments.of("gray_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:gray_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:gray_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("gray_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:gray_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:gray_dye\"]}"),
				Arguments.of("light_gray_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:light_gray_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:light_gray_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("light_gray_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:light_gray_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:light_gray_dye\"]}"),
				Arguments.of("cyan_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:cyan_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:cyan_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("cyan_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:cyan_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:cyan_dye\"]}"),
				Arguments.of("purple_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:purple_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:purple_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("purple_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:purple_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:purple_dye\"]}"),
				Arguments.of("blue_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:blue_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:blue_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("blue_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:blue_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:blue_dye\"]}"),
				Arguments.of("brown_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:brown_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:brown_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("brown_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:brown_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:brown_dye\"]}"),
				Arguments.of("green_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:green_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:green_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("green_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:green_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:green_dye\"]}"),
				Arguments.of("red_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:red_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:red_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("red_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:red_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:red_dye\"]}"),
				Arguments.of("black_alchemy_bag", "{\"result\": {\"id\": \"good-old-times:black_alchemy_bag\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HHH\", \"WCW\", \"WWW\"], \"key\": {\"H\": \"good-old-times:high_covalence_dust\", \"W\": \"minecraft:black_wool\", \"C\": \"good-old-times:alchemical_chest\"}}"),
				Arguments.of("black_alchemy_bag_dyed", "{\"result\": {\"id\": \"good-old-times:black_alchemy_bag\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#good-old-times:ee2/alchemy_bags\", \"minecraft:black_dye\"]}"));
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
}
