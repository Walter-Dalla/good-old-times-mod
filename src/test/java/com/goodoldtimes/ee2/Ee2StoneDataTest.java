package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the Philosopher's Stone of Equivalent Exchange 2 written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2StoneDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path STONE_RECIPES = DATA.resolve("good-old-times/recipe/philosophers_stone");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English text, Portuguese text. */
	static Stream<Arguments> texts() {
		return Stream.of(
				Arguments.of("item.good-old-times.philosophers_stone", "Philosopher's Stone", "Pedra Filosofal"),
				Arguments.of("message.good-old-times.ee2.stone_mode.cube", "Philosopher's Stone: cube mode", "Pedra Filosofal: modo cubo"),
				Arguments.of("message.good-old-times.ee2.stone_mode.line", "Philosopher's Stone: line mode", "Pedra Filosofal: modo linha"),
				Arguments.of("message.good-old-times.ee2.stone_mode.panel", "Philosopher's Stone: panel mode", "Pedra Filosofal: modo painel"),
				Arguments.of("entity.good-old-times.philosopher_essence", "Philosopher's Essence", "Essência Filosofal"),
				Arguments.of("container.good-old-times.ee2.portable_crafting", "Portable Crafting", "Bancada Portátil"),
				Arguments.of("message.good-old-times.ee2.klein_points", "Klein Star: %s EMC", "Estrela de Klein: %s EMC"));
	}

	@ParameterizedTest
	@MethodSource("texts")
	void bothLanguagesHaveTheText(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	@Test
	void theModelShowsTheStonesTexture() throws IOException {
		String path = NS + "item/philosophers_stone";
		JsonObject model = read(ASSETS.resolve("models/item/philosophers_stone.json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString());
		assertEquals(path, model.getAsJsonObject("textures").get("layer0").getAsString());
		assertEquals(path, read(ASSETS.resolve("items/philosophers_stone.json")).getAsJsonObject("model").get("model").getAsString());
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("philosophers_stone", "{\"result\": {\"id\": \"good-old-times:philosophers_stone\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LRL\", \"RXR\", \"LRL\"], \"key\": {\"L\": \"minecraft:glowstone_dust\", \"R\": \"minecraft:redstone\", \"X\": \"minecraft:diamond\"}}"),
				Arguments.of("philosophers_stone_alt", "{\"result\": {\"id\": \"good-old-times:philosophers_stone\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"RLR\", \"LXL\", \"RLR\"], \"key\": {\"L\": \"minecraft:glowstone_dust\", \"R\": \"minecraft:redstone\", \"X\": \"minecraft:diamond\"}}"),
				Arguments.of("transmutation_tablet", "{\"result\": {\"id\": \"good-old-times:transmutation_tablet\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DSD\", \"SPS\", \"DSD\"], \"key\": {\"D\": \"minecraft:obsidian\", \"S\": \"minecraft:stone\", \"P\": \"good-old-times:philosophers_stone\"}}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	/** Recipe of the generated list, what it takes beside the stone, what it makes and how many. */
	static Stream<Arguments> recipesWithTheStone() {
		return Stream.of(
				Arguments.of("alchemical_coal_from_coal", 4, "minecraft:coal", 1, NS + "alchemical_coal"),
				Arguments.of("coal_from_alchemical_coal", 1, NS + "alchemical_coal", 4, "minecraft:coal"),
				Arguments.of("mobius_fuel_from_alchemical_coal", 4, NS + "alchemical_coal", 1, NS + "mobius_fuel"),
				Arguments.of("alchemical_coal_from_mobius_fuel", 1, NS + "mobius_fuel", 4, NS + "alchemical_coal"),
				Arguments.of("aeternalis_fuel_from_mobius_fuel", 4, NS + "mobius_fuel", 1, NS + "aeternalis_fuel"),
				Arguments.of("mobius_fuel_from_aeternalis_fuel", 1, NS + "aeternalis_fuel", 4, NS + "mobius_fuel"),
				Arguments.of("coal_from_charcoal", 4, "minecraft:charcoal", 1, "minecraft:coal"),
				Arguments.of("charcoal_from_coal", 1, "minecraft:coal", 4, "minecraft:charcoal"),
				Arguments.of("gold_ingot_from_iron_ingot", 8, "minecraft:iron_ingot", 1, "minecraft:gold_ingot"),
				Arguments.of("iron_ingot_from_gold_ingot", 1, "minecraft:gold_ingot", 8, "minecraft:iron_ingot"),
				Arguments.of("diamond_from_gold_ingot", 4, "minecraft:gold_ingot", 1, "minecraft:diamond"),
				Arguments.of("gold_ingot_from_diamond", 1, "minecraft:diamond", 4, "minecraft:gold_ingot"));
	}

	@ParameterizedTest
	@MethodSource("recipesWithTheStone")
	void theStoneTurnsOneMaterialIntoAnother(String id, int taken, String input, int made, String output) throws IOException {
		JsonObject recipe = read(STONE_RECIPES.resolve(id + ".json"));
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
		List<String> ingredients = new ArrayList<>();
		recipe.getAsJsonArray("ingredients").forEach(one -> ingredients.add(one.getAsString()));
		assertTrue(ingredients.remove(NS + "philosophers_stone"), "no stone in " + id);
		assertEquals(Collections.nCopies(taken, input), ingredients, id);
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(output, result.get("id").getAsString(), id);
		assertEquals(made, result.has("count") ? result.get("count").getAsInt() : 1, id);
	}

	/** The files are those of the list the script writes, and the table above has them all. */
	@Test
	void eachGeneratedRecordHasItsFile() throws IOException {
		Set<String> listed = new TreeSet<>();
		Matcher record = Pattern.compile("new StoneRecipe\\(\"(\\w+)\"").matcher(Files.readString(
				Path.of("src/client/java/com/goodoldtimes/client/datagen/Ee2StoneRecipes.java")));
		while (record.find()) {
			listed.add(record.group(1));
		}
		Set<String> written = new TreeSet<>();
		try (Stream<Path> files = Files.list(STONE_RECIPES)) {
			files.forEach(file -> written.add(file.getFileName().toString().replace(".json", "")));
		}
		Set<String> tested = new TreeSet<>();
		recipesWithTheStone().forEach(row -> tested.add((String) row.get()[0]));
		assertEquals(listed, written);
		assertEquals(listed, tested);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
