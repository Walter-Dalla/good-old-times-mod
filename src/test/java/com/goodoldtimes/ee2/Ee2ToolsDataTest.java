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

/**
 * Reads the data of the tools of Equivalent Exchange 2 written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2ToolsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.dark_matter_pickaxe", "Dark Matter Pickaxe", "Picareta de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_axe", "Dark Matter Axe", "Machado de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_shovel", "Dark Matter Shovel", "Pá de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_hoe", "Dark Matter Hoe", "Enxada de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_sword", "Dark Matter Sword", "Espada de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_shears", "Dark Matter Shears", "Tesoura de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_hammer", "Dark Matter Hammer", "Martelo de Matéria Escura"),
				Arguments.of("item.good-old-times.red_matter_pickaxe", "Red Matter Pickaxe", "Picareta de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_axe", "Red Matter Axe", "Machado de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_shovel", "Red Matter Shovel", "Pá de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_hoe", "Red Matter Hoe", "Enxada de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_sword", "Red Matter Sword", "Espada de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_shears", "Red Matter Shears", "Tesoura de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_hammer", "Red Matter Hammer", "Martelo de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_katar", "Red Katar", "Katar Vermelho"),
				Arguments.of("item.good-old-times.red_morning_star", "Red Morning Star", "Estrela da Manhã Vermelha"));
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
				Arguments.of("dark_matter_pickaxe", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("dark_matter_axe", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("dark_matter_shovel", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("dark_matter_hoe", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("dark_matter_sword", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("dark_matter_shears", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("dark_matter_hammer", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_matter_pickaxe", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_matter_axe", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_matter_shovel", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_matter_hoe", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_matter_sword", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_matter_shears", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_matter_hammer", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_katar", "item", "layer0", "minecraft:item/handheld"),
				Arguments.of("red_morning_star", "item", "layer0", "minecraft:item/handheld"));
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

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("dark_matter_pickaxe", "{\"result\": {\"id\": \"good-old-times:dark_matter_pickaxe\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MMM\", \" D \", \" D \"], \"key\": {\"M\": \"good-old-times:dark_matter\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("dark_matter_axe", "{\"result\": {\"id\": \"good-old-times:dark_matter_axe\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MM \", \"MD \", \" D \"], \"key\": {\"M\": \"good-old-times:dark_matter\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("dark_matter_shovel", "{\"result\": {\"id\": \"good-old-times:dark_matter_shovel\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" M \", \" D \", \" D \"], \"key\": {\"M\": \"good-old-times:dark_matter\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("dark_matter_hoe", "{\"result\": {\"id\": \"good-old-times:dark_matter_hoe\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MM \", \" D \", \" D \"], \"key\": {\"M\": \"good-old-times:dark_matter\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("dark_matter_sword", "{\"result\": {\"id\": \"good-old-times:dark_matter_sword\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" M \", \" M \", \" D \"], \"key\": {\"M\": \"good-old-times:dark_matter\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("dark_matter_shears", "{\"result\": {\"id\": \"good-old-times:dark_matter_shears\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" M\", \"D \"], \"key\": {\"M\": \"good-old-times:dark_matter\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("dark_matter_hammer", "{\"result\": {\"id\": \"good-old-times:dark_matter_hammer\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MDM\", \" D \", \" D \"], \"key\": {\"M\": \"good-old-times:dark_matter\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("red_matter_pickaxe", "{\"result\": {\"id\": \"good-old-times:red_matter_pickaxe\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MMM\", \" T \", \" D \"], \"key\": {\"M\": \"good-old-times:red_matter\", \"T\": \"good-old-times:dark_matter_pickaxe\", \"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("red_matter_axe", "{\"result\": {\"id\": \"good-old-times:red_matter_axe\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MM \", \"MT \", \" D \"], \"key\": {\"M\": \"good-old-times:red_matter\", \"T\": \"good-old-times:dark_matter_axe\", \"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("red_matter_shovel", "{\"result\": {\"id\": \"good-old-times:red_matter_shovel\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" M \", \" T \", \" D \"], \"key\": {\"M\": \"good-old-times:red_matter\", \"T\": \"good-old-times:dark_matter_shovel\", \"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("red_matter_hoe", "{\"result\": {\"id\": \"good-old-times:red_matter_hoe\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MM \", \" T \", \" D \"], \"key\": {\"M\": \"good-old-times:red_matter\", \"T\": \"good-old-times:dark_matter_hoe\", \"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("red_matter_sword", "{\"result\": {\"id\": \"good-old-times:red_matter_sword\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" M \", \" M \", \" T \"], \"key\": {\"M\": \"good-old-times:red_matter\", \"T\": \"good-old-times:dark_matter_sword\"}}"),
				Arguments.of("red_matter_shears", "{\"result\": {\"id\": \"good-old-times:red_matter_shears\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" M\", \"T \"], \"key\": {\"M\": \"good-old-times:red_matter\", \"T\": \"good-old-times:dark_matter_shears\"}}"),
				Arguments.of("red_matter_hammer", "{\"result\": {\"id\": \"good-old-times:red_matter_hammer\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"MDM\", \" T \", \" D \"], \"key\": {\"M\": \"good-old-times:red_matter\", \"T\": \"good-old-times:dark_matter_hammer\", \"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("red_katar", "{\"result\": {\"id\": \"good-old-times:red_katar\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:red_matter_shears\", \"good-old-times:red_matter_axe\", \"good-old-times:red_matter_sword\", \"good-old-times:red_matter_hoe\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\"]}"),
				Arguments.of("red_morning_star", "{\"result\": {\"id\": \"good-old-times:red_morning_star\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:red_matter_hammer\", \"good-old-times:red_matter_pickaxe\", \"good-old-times:red_matter_shovel\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\", \"good-old-times:red_matter\"]}"));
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
}
