package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.redpower.logic.GateKind;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower logic parts written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerLogicPartsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.stone_wafer", "Stone Wafer", "Pastilha de Pedra"),
				Arguments.of("item.good-old-times.stone_wire", "Stone Wire", "Fio de Pedra"),
				Arguments.of("item.good-old-times.stone_anode", "Stone Anode", "Ânodo de Pedra"),
				Arguments.of("item.good-old-times.stone_cathode", "Stone Cathode", "Cátodo de Pedra"),
				Arguments.of("item.good-old-times.stone_pointer", "Stone Pointer", "Ponteiro de Pedra"),
				Arguments.of("item.good-old-times.stone_redwire", "Stone Redwire", "Fio Vermelho de Pedra"),
				Arguments.of("item.good-old-times.plate_assembly", "Plate Assembly", "Conjunto de Placas"),
				Arguments.of("item.good-old-times.silicon_chip", "Silicon Chip", "Chip de Silício"),
				Arguments.of("item.good-old-times.tainted_silicon_chip", "Tainted Silicon Chip", "Chip de Silício Contaminado"),
				Arguments.of("item.good-old-times.stone_bundle", "Stone Bundle", "Feixe de Pedra"));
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
				Arguments.of("stone_wafer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_wire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_anode", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_cathode", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_pointer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_redwire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("plate_assembly", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silicon_chip", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("tainted_silicon_chip", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_bundle", "item", "layer0", "minecraft:item/generated"));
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
				Arguments.of("stone_wafer", "{\"result\": {\"id\": \"good-old-times:stone_wafer\", \"count\": 2}, \"type\": \"minecraft:smelting\", \"cookingtime\": 200, \"ingredient\": \"minecraft:smooth_stone\"}"),
				Arguments.of("stone_wire", "{\"result\": {\"id\": \"good-old-times:stone_wire\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"R\", \"B\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("stone_anode", "{\"result\": {\"id\": \"good-old-times:stone_anode\", \"count\": 3}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" R \", \"RRR\", \"BBB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("stone_cathode", "{\"result\": {\"id\": \"good-old-times:stone_cathode\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"T\", \"B\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"T\": \"minecraft:redstone_torch\"}}"),
				Arguments.of("stone_pointer", "{\"result\": {\"id\": \"good-old-times:stone_pointer\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"S\", \"T\", \"B\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"S\": \"minecraft:stone\", \"T\": \"minecraft:redstone_torch\"}}"),
				Arguments.of("stone_redwire", "{\"result\": {\"id\": \"good-old-times:stone_redwire\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"W\", \"B\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"W\": \"good-old-times:red_alloy_wire\"}}"),
				Arguments.of("plate_assembly", "{\"result\": {\"id\": \"good-old-times:plate_assembly\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" B \", \"SRS\", \"BCB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"C\": \"good-old-times:stone_cathode\", \"R\": \"good-old-times:red_alloy_ingot\", \"S\": \"minecraft:stick\"}}"),
				Arguments.of("silicon_chip", "{\"result\": {\"id\": \"good-old-times:silicon_chip\", \"count\": 3}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" R \", \"BBB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"R\": \"good-old-times:red_doped_wafer\"}}"),
				Arguments.of("tainted_silicon_chip", "{\"result\": {\"id\": \"good-old-times:tainted_silicon_chip\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:silicon_chip\", \"minecraft:glowstone_dust\"]}"),
				Arguments.of("stone_bundle", "{\"result\": {\"id\": \"good-old-times:stone_bundle\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"W\", \"B\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"W\": \"good-old-times:bundled_cable\"}}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	/** The original has ten recipes for these parts: eight shaped, one shapeless and one of the furnace. */
	@Test
	void oneFileForEachRecipeOfTheParts() throws IOException {
		Set<String> parts = names().map(arguments -> (String) arguments.get()[0]).map(key -> NS + key.substring(key.lastIndexOf('.') + 1))
				.collect(Collectors.toSet());
		List<String> results = recipeFiles().stream().map(RedPowerLogicPartsDataTest::result).filter(parts::contains).toList();
		assertEquals(10, results.size(), results.toString());
	}

	@Test
	void everyPartAGateRecipeTakesCanBeMade() throws IOException {
		Set<String> gates = Arrays.stream(GateKind.values()).map(kind -> NS + kind.id()).collect(Collectors.toSet());
		List<JsonObject> recipes = recipeFiles();
		Set<String> made = recipes.stream().map(RedPowerLogicPartsDataTest::result).collect(Collectors.toSet());
		Set<String> taken = recipes.stream().filter(recipe -> gates.contains(result(recipe)))
				.flatMap(recipe -> recipe.getAsJsonObject("key").asMap().values().stream()).map(JsonElement::getAsString)
				.filter(id -> id.startsWith(NS)).collect(Collectors.toCollection(TreeSet::new));
		assertFalse(taken.isEmpty(), "no gate recipe takes a part");
		taken.removeAll(made);
		assertEquals(Set.of(), taken, "taken by a gate and made by no recipe");
	}

	private static List<JsonObject> recipeFiles() throws IOException {
		List<JsonObject> recipes = new ArrayList<>();
		try (Stream<Path> files = Files.walk(DATA.resolve("good-old-times/recipe"))) {
			for (Path file : files.filter(one -> one.toString().endsWith(".json")).toList()) {
				recipes.add(read(file));
			}
		}
		return recipes;
	}

	/** The id of what a recipe makes; empty for a recipe that says it in another way. */
	private static String result(JsonObject recipe) {
		return recipe.get("result") instanceof JsonObject result && result.has("id") ? result.get("id").getAsString() : "";
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
