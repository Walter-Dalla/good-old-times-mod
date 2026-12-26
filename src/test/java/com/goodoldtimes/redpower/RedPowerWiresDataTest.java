package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower wires written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerWiresDataTest {
	private static final Path ITEMS = Path.of("src/main/generated/assets/good-old-times/items");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	private static final String NS = "good-old-times:";
	private static final List<String> COLOURS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.red_alloy_wire", "Red Alloy Wire", "Fio de Liga Vermelha"),
				Arguments.of("item.good-old-times.white_insulated_wire", "White Insulated Wire", "Fio Isolado Branco"),
				Arguments.of("item.good-old-times.orange_insulated_wire", "Orange Insulated Wire", "Fio Isolado Laranja"),
				Arguments.of("item.good-old-times.magenta_insulated_wire", "Magenta Insulated Wire", "Fio Isolado Magenta"),
				Arguments.of("item.good-old-times.light_blue_insulated_wire", "Light Blue Insulated Wire", "Fio Isolado Azul-Claro"),
				Arguments.of("item.good-old-times.yellow_insulated_wire", "Yellow Insulated Wire", "Fio Isolado Amarelo"),
				Arguments.of("item.good-old-times.lime_insulated_wire", "Lime Insulated Wire", "Fio Isolado Verde-Limão"),
				Arguments.of("item.good-old-times.pink_insulated_wire", "Pink Insulated Wire", "Fio Isolado Rosa"),
				Arguments.of("item.good-old-times.gray_insulated_wire", "Gray Insulated Wire", "Fio Isolado Cinza"),
				Arguments.of("item.good-old-times.light_gray_insulated_wire", "Light Gray Insulated Wire", "Fio Isolado Cinza-Claro"),
				Arguments.of("item.good-old-times.cyan_insulated_wire", "Cyan Insulated Wire", "Fio Isolado Ciano"),
				Arguments.of("item.good-old-times.purple_insulated_wire", "Purple Insulated Wire", "Fio Isolado Roxo"),
				Arguments.of("item.good-old-times.blue_insulated_wire", "Blue Insulated Wire", "Fio Isolado Azul"),
				Arguments.of("item.good-old-times.brown_insulated_wire", "Brown Insulated Wire", "Fio Isolado Marrom"),
				Arguments.of("item.good-old-times.green_insulated_wire", "Green Insulated Wire", "Fio Isolado Verde"),
				Arguments.of("item.good-old-times.red_insulated_wire", "Red Insulated Wire", "Fio Isolado Vermelho"),
				Arguments.of("item.good-old-times.black_insulated_wire", "Black Insulated Wire", "Fio Isolado Preto"),
				Arguments.of("item.good-old-times.bundled_cable", "Bundled Cable", "Cabo Agrupado"),
				Arguments.of("item.good-old-times.white_bundled_cable", "White Bundled Cable", "Cabo Agrupado Branco"),
				Arguments.of("item.good-old-times.orange_bundled_cable", "Orange Bundled Cable", "Cabo Agrupado Laranja"),
				Arguments.of("item.good-old-times.magenta_bundled_cable", "Magenta Bundled Cable", "Cabo Agrupado Magenta"),
				Arguments.of("item.good-old-times.light_blue_bundled_cable", "Light Blue Bundled Cable", "Cabo Agrupado Azul-Claro"),
				Arguments.of("item.good-old-times.yellow_bundled_cable", "Yellow Bundled Cable", "Cabo Agrupado Amarelo"),
				Arguments.of("item.good-old-times.lime_bundled_cable", "Lime Bundled Cable", "Cabo Agrupado Verde-Limão"),
				Arguments.of("item.good-old-times.pink_bundled_cable", "Pink Bundled Cable", "Cabo Agrupado Rosa"),
				Arguments.of("item.good-old-times.gray_bundled_cable", "Gray Bundled Cable", "Cabo Agrupado Cinza"),
				Arguments.of("item.good-old-times.light_gray_bundled_cable", "Light Gray Bundled Cable", "Cabo Agrupado Cinza-Claro"),
				Arguments.of("item.good-old-times.cyan_bundled_cable", "Cyan Bundled Cable", "Cabo Agrupado Ciano"),
				Arguments.of("item.good-old-times.purple_bundled_cable", "Purple Bundled Cable", "Cabo Agrupado Roxo"),
				Arguments.of("item.good-old-times.blue_bundled_cable", "Blue Bundled Cable", "Cabo Agrupado Azul"),
				Arguments.of("item.good-old-times.brown_bundled_cable", "Brown Bundled Cable", "Cabo Agrupado Marrom"),
				Arguments.of("item.good-old-times.green_bundled_cable", "Green Bundled Cable", "Cabo Agrupado Verde"),
				Arguments.of("item.good-old-times.red_bundled_cable", "Red Bundled Cable", "Cabo Agrupado Vermelho"),
				Arguments.of("item.good-old-times.black_bundled_cable", "Black Bundled Cable", "Cabo Agrupado Preto"),
				Arguments.of("item.good-old-times.blue_alloy_wire", "Blue Alloy Wire", "Fio de Liga Azul"),
				Arguments.of("item.good-old-times.jacketed_wire", "Jacketed Wire", "Fio Encapado"),
				Arguments.of("item.good-old-times.jacketed_cable", "Jacketed Cable", "Cabo Encapado"),
				Arguments.of("item.good-old-times.jacketed_blue_alloy_wire", "Jacketed Blue Alloy Wire", "Fio de Liga Azul Encapado"),
				Arguments.of("item.good-old-times.ribbon_cable", "Ribbon Cable", "Cabo de Fita"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Every item names only the type of the model that the client draws in code. */
	@ParameterizedTest
	@MethodSource("names")
	void theItemNamesTheModelOfTheWires(String key, String english, String portuguese) throws IOException {
		String id = key.substring(key.lastIndexOf('.') + 1);
		assertEquals(JsonParser.parseString("{\"model\": {\"type\": \"good-old-times:redpower_wire\"}}"), read(ITEMS.resolve(id + ".json")), id);
	}

	private static JsonObject recipe(String id) throws IOException {
		return read(RECIPES.resolve(id + ".json"));
	}

	private static JsonElement json(String text) {
		return JsonParser.parseString(text.replace('\'', '"'));
	}

	/** How many of the generated recipes have a file name that matches the whole expression. */
	private static long files(String folder, String name) throws IOException {
		try (Stream<Path> files = Files.list(RECIPES.resolve(folder))) {
			return files.filter(file -> file.getFileName().toString().matches(name + "\\.json")).count();
		}
	}

	private static String shaped(String pattern, String key, String result, int count) {
		return "{'type': 'minecraft:crafting_shaped', 'category': 'redstone', 'pattern': " + pattern + ", 'key': " + key + ", 'result': {'id': '"
				+ NS + result + "', 'count': " + count + "}}";
	}

	private static String shapeless(String result, String... ingredients) {
		return "{'type': 'minecraft:crafting_shapeless', 'category': 'redstone', 'ingredients': ['" + String.join("', '", ingredients)
				+ "'], 'result': {'id': '" + NS + result + "'}}";
	}

	@Test
	void theAlloyWiresAreMadeTwelveAtATime() throws IOException {
		assertEquals(json(shaped("['R', 'R', 'R']", "{'R': 'good-old-times:red_alloy_ingot'}", "red_alloy_wire", 12)), recipe("red_alloy_wire"));
		assertEquals(json(shaped("['WBW', 'WBW', 'WBW']", "{'B': 'good-old-times:blue_alloy_ingot', 'W': '#minecraft:wool'}", "blue_alloy_wire", 12)),
				recipe("blue_alloy_wire"));
	}

	@Test
	void theRibbonCableIsMadeEightAtATime() throws IOException {
		assertEquals(json(shaped("['C', 'C', 'C']", "{'C': 'good-old-times:fine_copper_wire'}", "ribbon_cable", 8)), recipe("ribbon_cable"));
	}

	@Test
	void eachColourHasItsWireItsCableAndThePlainCable() throws IOException {
		for (String colour : COLOURS) {
			assertEquals(json(shaped("['WRW', 'WRW', 'WRW']", "{'R': 'good-old-times:red_alloy_ingot', 'W': 'minecraft:" + colour + "_wool'}",
					colour + "_insulated_wire", 12)), recipe(colour + "_insulated_wire"), colour);
			assertEquals(json(shaped("['SWS', 'WWW', 'SWS']", "{'S': 'minecraft:string', 'W': 'good-old-times:" + colour + "_insulated_wire'}",
					"bundled_cable", 2)), recipe("bundled_cable_from_" + colour), colour);
			assertEquals(json(shapeless(colour + "_bundled_cable", NS + "bundled_cable", "#c:dyes/" + colour, "minecraft:paper")),
					recipe(colour + "_bundled_cable"), colour);
		}
		String any = "(" + String.join("|", COLOURS) + ")";
		assertEquals(16, files("", any + "_insulated_wire"), "insulated wires");
		assertEquals(16, files("", "bundled_cable.*"), "plain cables");
		assertEquals(16, files("", any + "_bundled_cable"), "coloured cables");
	}

	/** A wire, or a cable with a colour, takes the dye of any of the 15 others. */
	@Test
	void recolourTakesEveryOtherColour() throws IOException {
		String any = "(" + String.join("|", COLOURS) + ")";
		for (String wire : List.of("_insulated_wire", "_bundled_cable")) {
			for (String to : COLOURS) {
				for (String from : COLOURS) {
					if (!from.equals(to)) {
						assertEquals(json(shapeless(to + wire, NS + from + wire, "#c:dyes/" + to)), recipe(to + wire + "_from_" + from), from + " to " + to);
					}
				}
			}
			assertEquals(240, files("", any + wire + "_from_.*"), wire);
		}
	}

	/** One recipe in code for every material: its file names only the type. */
	@Test
	void theJacketsAreOneRecipe() throws IOException {
		assertEquals(json("{'type': 'good-old-times:redpower_jacket'}"), recipe("redpower_jacket"));
	}

	/** The indigo of RedPower dyes as the blue of the game does. */
	@Test
	void indigoIsABlueDye() throws IOException {
		assertTrue(read(Path.of("src/main/generated/data/c/tags/item/dyes/blue.json")).getAsJsonArray("values").contains(json("'good-old-times:indigo_dye'")));
	}

	/** Item, how many of it, ingot, how many of it: back in the alloy furnace. */
	static Stream<Arguments> melted() {
		Stream<Arguments> plain = Stream.of(
				Arguments.of("red_alloy_wire", 4, "red_alloy_ingot", 1),
				Arguments.of("bundled_cable", 8, "red_alloy_ingot", 5),
				Arguments.of("blue_alloy_wire", 4, "blue_alloy_ingot", 1),
				Arguments.of("jacketed_wire", 4, "red_alloy_ingot", 1),
				Arguments.of("jacketed_cable", 8, "red_alloy_ingot", 5),
				Arguments.of("jacketed_blue_alloy_wire", 4, "blue_alloy_ingot", 1));
		return Stream.concat(plain, COLOURS.stream().flatMap(colour -> Stream.of(
				Arguments.of(colour + "_insulated_wire", 4, "red_alloy_ingot", 1),
				Arguments.of(colour + "_bundled_cable", 8, "red_alloy_ingot", 5))));
	}

	@ParameterizedTest
	@MethodSource("melted")
	void theAlloyFurnaceGivesTheIngotsBack(String wire, int taken, String ingot, int count) throws IOException {
		String made = count == 1 ? "" : ", 'count': " + count;
		assertEquals(json("{'type': 'good-old-times:alloy_smelting', 'ingredients': [{'ingredient': '" + NS + wire + "', 'count': " + taken
				+ "}], 'result': {'id': '" + NS + ingot + "'" + made + "}}"), recipe("alloy_smelting/wire_melt_" + wire), wire);
	}

	@Test
	void theAlloyFurnaceHasNoOtherRecipeOfWires() throws IOException {
		assertEquals(melted().count(), files("alloy_smelting", "wire_melt_.*"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
