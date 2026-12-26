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
 * Reads the data of RedPower control written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerControlDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.redpower_cpu", "Central Processing Unit", "Unidade Central de Processamento"),
				Arguments.of("block.good-old-times.backplane", "Backplane", "Painel Traseiro"),
				Arguments.of("item.good-old-times.ram_module", "8K RAM Module", "Módulo de RAM 8K"),
				Arguments.of("block.good-old-times.redpower_monitor", "Monitor", "Monitor"),
				Arguments.of("block.good-old-times.io_expander", "IO Expander", "Expansor de E/S"));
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
				Arguments.of("redpower_cpu", List.of(NS + "redpower_cpu"), "pickaxe", "any"),
				Arguments.of("backplane", List.of(NS + "backplane", NS + "ram_module"), "none", "any"),
				Arguments.of("redpower_monitor", List.of(NS + "redpower_monitor"), "pickaxe", "any"),
				Arguments.of("io_expander", List.of(NS + "io_expander"), "none", "any"));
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
				Arguments.of("redpower_cpu", "{\"result\": {\"id\": \"good-old-times:redpower_cpu\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WWW\", \"RDR\", \"WBW\"], \"key\": {\"B\": \"good-old-times:ribbon_cable\", \"W\": \"#minecraft:planks\", \"R\": \"good-old-times:red_doped_wafer\", \"D\": \"minecraft:diamond_block\"}}"),
				Arguments.of("backplane", "{\"result\": {\"id\": \"good-old-times:backplane\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ICI\", \"IGI\", \"ICI\"], \"key\": {\"C\": \"good-old-times:fine_copper_wire\", \"I\": \"minecraft:iron_bars\", \"G\": \"minecraft:gold_ingot\"}}"),
				Arguments.of("ram_module", "{\"result\": {\"id\": \"good-old-times:ram_module\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"IRI\", \"RDR\", \"IRI\"], \"key\": {\"R\": \"good-old-times:red_doped_wafer\", \"I\": \"minecraft:iron_bars\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("redpower_monitor", "{\"result\": {\"id\": \"good-old-times:redpower_monitor\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GWW\", \"GPR\", \"GBW\"], \"key\": {\"B\": \"good-old-times:ribbon_cable\", \"G\": \"minecraft:glass\", \"P\": \"good-old-times:lime_lumar\", \"R\": \"good-old-times:red_doped_wafer\", \"W\": \"#minecraft:planks\"}}"),
				Arguments.of("io_expander", "{\"result\": {\"id\": \"good-old-times:io_expander\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WCW\", \"WRW\", \"WBW\"], \"key\": {\"B\": \"good-old-times:ribbon_cable\", \"C\": \"good-old-times:bundled_cable\", \"R\": \"good-old-times:red_doped_wafer\", \"W\": \"#minecraft:planks\"}}"));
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
