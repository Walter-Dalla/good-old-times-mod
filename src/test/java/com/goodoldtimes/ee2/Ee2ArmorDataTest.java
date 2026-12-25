package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Equivalent Exchange 2 armor written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2ArmorDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path WORN = Path.of("src/main/resources/assets/good-old-times/textures/entity/equipment");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.dark_matter_helmet", "Dark Matter Helmet", "Capacete de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_chestplate", "Dark Matter Armor", "Peitoral de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_leggings", "Dark Matter Greaves", "Grevas de Matéria Escura"),
				Arguments.of("item.good-old-times.dark_matter_boots", "Dark Matter Boots", "Botas de Matéria Escura"),
				Arguments.of("item.good-old-times.red_matter_helmet", "Red Matter Helmet", "Capacete de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_chestplate", "Red Matter Armor", "Peitoral de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_leggings", "Red Matter Greaves", "Grevas de Matéria Vermelha"),
				Arguments.of("item.good-old-times.red_matter_boots", "Red Matter Boots", "Botas de Matéria Vermelha"),
				Arguments.of("item.good-old-times.abyss_helmet", "Abyss Helmet", "Capacete do Abismo"),
				Arguments.of("item.good-old-times.infernal_armor", "Infernal Armor", "Armadura Infernal"),
				Arguments.of("item.good-old-times.gravity_greaves", "Gravity Greaves", "Grevas da Gravidade"),
				Arguments.of("item.good-old-times.hurricane_boots", "Hurricane Boots", "Botas do Furacão"));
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
				Arguments.of("dark_matter_helmet", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("dark_matter_chestplate", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("dark_matter_leggings", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("dark_matter_boots", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("red_matter_helmet", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("red_matter_chestplate", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("red_matter_leggings", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("red_matter_boots", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("abyss_helmet", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("infernal_armor", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("gravity_greaves", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("hurricane_boots", "item", "layer0", "minecraft:item/generated"));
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
				Arguments.of("dark_matter_helmet", "{\"result\": {\"id\": \"good-old-times:dark_matter_helmet\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"XXX\", \"X X\"], \"key\": {\"X\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("dark_matter_chestplate", "{\"result\": {\"id\": \"good-old-times:dark_matter_chestplate\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"X X\", \"XXX\", \"XXX\"], \"key\": {\"X\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("dark_matter_leggings", "{\"result\": {\"id\": \"good-old-times:dark_matter_leggings\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"XXX\", \"X X\", \"X X\"], \"key\": {\"X\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("dark_matter_boots", "{\"result\": {\"id\": \"good-old-times:dark_matter_boots\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"X X\", \"X X\"], \"key\": {\"X\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("red_matter_helmet", "{\"result\": {\"id\": \"good-old-times:red_matter_helmet\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"XXX\", \"XAX\"], \"key\": {\"X\": \"good-old-times:red_matter\", \"A\": \"good-old-times:dark_matter_helmet\"}}"),
				Arguments.of("red_matter_chestplate", "{\"result\": {\"id\": \"good-old-times:red_matter_chestplate\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"XAX\", \"XXX\", \"XXX\"], \"key\": {\"X\": \"good-old-times:red_matter\", \"A\": \"good-old-times:dark_matter_chestplate\"}}"),
				Arguments.of("red_matter_leggings", "{\"result\": {\"id\": \"good-old-times:red_matter_leggings\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"XXX\", \"XAX\", \"X X\"], \"key\": {\"X\": \"good-old-times:red_matter\", \"A\": \"good-old-times:dark_matter_leggings\"}}"),
				Arguments.of("red_matter_boots", "{\"result\": {\"id\": \"good-old-times:red_matter_boots\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"XAX\", \"X X\"], \"key\": {\"X\": \"good-old-times:red_matter\", \"A\": \"good-old-times:dark_matter_boots\"}}"),
				Arguments.of("abyss_helmet", "{\"result\": {\"id\": \"good-old-times:abyss_helmet\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:red_matter_helmet\", {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:klein_star_omega\", \"components\": {\"good-old-times:ee2_klein_points\": 51200000}}, \"good-old-times:evertide_amulet\", {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:soul_stone\", \"components\": {\"!good-old-times:ee2_active\": {}, \"!good-old-times:ee2_pushing\": {}}}]}"),
				Arguments.of("infernal_armor", "{\"result\": {\"id\": \"good-old-times:infernal_armor\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:red_matter_chestplate\", {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:klein_star_omega\", \"components\": {\"good-old-times:ee2_klein_points\": 51200000}}, \"good-old-times:volcanite_amulet\", {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:body_stone\", \"components\": {\"!good-old-times:ee2_active\": {}, \"!good-old-times:ee2_pushing\": {}}}]}"),
				Arguments.of("gravity_greaves", "{\"result\": {\"id\": \"good-old-times:gravity_greaves\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:red_matter_leggings\", {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:klein_star_omega\", \"components\": {\"good-old-times:ee2_klein_points\": 51200000}}, {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:gem_of_eternal_density\", \"components\": {\"!good-old-times:ee2_active\": {}, \"!good-old-times:ee2_pushing\": {}}}, \"good-old-times:watch_of_flowing_time\"]}"),
				Arguments.of("hurricane_boots", "{\"result\": {\"id\": \"good-old-times:hurricane_boots\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:red_matter_boots\", {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:klein_star_omega\", \"components\": {\"good-old-times:ee2_klein_points\": 51200000}}, {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:swiftwolfs_rending_gale\", \"components\": {\"!good-old-times:ee2_active\": {}, \"!good-old-times:ee2_pushing\": {}}}, {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:swiftwolfs_rending_gale\", \"components\": {\"!good-old-times:ee2_active\": {}, \"!good-old-times:ee2_pushing\": {}}}]}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	/** Every set draws the image of its name in both layers. */
	@ParameterizedTest
	@ValueSource(strings = {"dark_matter", "red_matter", "red_matter_plus"})
	void theWornLookIsTheImageOfTheSet(String look) throws IOException {
		JsonObject layers = read(ASSETS.resolve("equipment/" + look + ".json")).getAsJsonObject("layers");
		for (String layer : List.of("humanoid", "humanoid_leggings")) {
			assertEquals(NS + look, layers.getAsJsonArray(layer).get(0).getAsJsonObject().get("texture").getAsString(), layer);
			assertTrue(Files.isRegularFile(WORN.resolve(layer + "/" + look + ".png")), layer);
		}
	}

	/** As in the original, whose red leggings never find their own image. */
	@ParameterizedTest
	@ValueSource(strings = {"red_matter", "red_matter_plus"})
	void theRedLeggingsWearTheImageOfTheOtherPieces(String look) throws IOException {
		assertEquals(-1, Files.mismatch(WORN.resolve("humanoid/" + look + ".png"), WORN.resolve("humanoid_leggings/" + look + ".png")));
		assertNotEquals(-1, Files.mismatch(WORN.resolve("humanoid/dark_matter.png"), WORN.resolve("humanoid_leggings/dark_matter.png")));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
