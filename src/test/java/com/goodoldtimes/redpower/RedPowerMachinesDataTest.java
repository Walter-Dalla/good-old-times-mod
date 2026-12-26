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
 * Reads the data of RedPower item machines written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerMachinesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.deployer", "Deployer", "Implantador"),
				Arguments.of("block.good-old-times.block_breaker", "Block Breaker", "Quebrador de Blocos"),
				Arguments.of("block.good-old-times.transposer", "Transposer", "Transpositor"),
				Arguments.of("block.good-old-times.redpower_filter", "Filter", "Filtro"),
				Arguments.of("block.good-old-times.item_detector", "Item Detector", "Detector de Itens"),
				Arguments.of("block.good-old-times.regulator", "Regulator", "Regulador"),
				Arguments.of("block.good-old-times.ejector", "Ejector", "Ejetor"),
				Arguments.of("block.good-old-times.redpower_relay", "Relay", "Relé"),
				Arguments.of("block.good-old-times.buffer_chest", "Buffer", "Baú Intermediário"),
				Arguments.of("block.good-old-times.igniter", "Igniter", "Acendedor"),
				Arguments.of("block.good-old-times.assembler", "Assembler", "Montador"));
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
				Arguments.of("deployer", List.of(NS + "deployer"), "pickaxe", "any"),
				Arguments.of("block_breaker", List.of(NS + "block_breaker"), "pickaxe", "any"),
				Arguments.of("transposer", List.of(NS + "transposer"), "pickaxe", "any"),
				Arguments.of("redpower_filter", List.of(NS + "redpower_filter"), "pickaxe", "any"),
				Arguments.of("item_detector", List.of(NS + "item_detector"), "pickaxe", "any"),
				Arguments.of("regulator", List.of(NS + "regulator"), "pickaxe", "any"),
				Arguments.of("ejector", List.of(NS + "ejector"), "pickaxe", "any"),
				Arguments.of("redpower_relay", List.of(NS + "redpower_relay"), "pickaxe", "any"),
				Arguments.of("buffer_chest", List.of(NS + "buffer_chest"), "pickaxe", "any"),
				Arguments.of("igniter", List.of(NS + "igniter"), "pickaxe", "any"),
				Arguments.of("assembler", List.of(NS + "assembler"), "pickaxe", "any"));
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
				Arguments.of("deployer", "{\"result\": {\"id\": \"good-old-times:deployer\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SCS\", \"SPS\", \"SRS\"], \"key\": {\"S\": \"minecraft:cobblestone\", \"C\": \"minecraft:chest\", \"P\": \"minecraft:piston\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("block_breaker", "{\"result\": {\"id\": \"good-old-times:block_breaker\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SAS\", \"SPS\", \"SRS\"], \"key\": {\"S\": \"minecraft:cobblestone\", \"A\": \"minecraft:iron_pickaxe\", \"P\": \"minecraft:piston\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("transposer", "{\"result\": {\"id\": \"good-old-times:transposer\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SSS\", \"WPW\", \"SRS\"], \"key\": {\"S\": \"minecraft:cobblestone\", \"W\": \"#minecraft:planks\", \"P\": \"minecraft:piston\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("redpower_filter", "{\"result\": {\"id\": \"good-old-times:redpower_filter\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SSS\", \"GPG\", \"SRS\"], \"key\": {\"S\": \"minecraft:cobblestone\", \"G\": \"minecraft:gold_ingot\", \"P\": \"minecraft:piston\", \"R\": \"good-old-times:red_doped_wafer\"}}"),
				Arguments.of("item_detector", "{\"result\": {\"id\": \"good-old-times:item_detector\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BTB\", \"RPR\", \"WTW\"], \"key\": {\"B\": \"good-old-times:brass_ingot\", \"T\": \"good-old-times:pneumatic_tube\", \"R\": \"good-old-times:red_doped_wafer\", \"W\": \"#minecraft:planks\", \"P\": \"#minecraft:wooden_pressure_plates\"}}"),
				Arguments.of("regulator", "{\"result\": {\"id\": \"good-old-times:regulator\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BCB\", \"RDR\", \"WCW\"], \"key\": {\"B\": \"good-old-times:brass_ingot\", \"C\": \"good-old-times:buffer_chest\", \"R\": \"good-old-times:red_doped_wafer\", \"D\": \"good-old-times:item_detector\", \"W\": \"#minecraft:planks\"}}"),
				Arguments.of("ejector", "{\"result\": {\"id\": \"good-old-times:ejector\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WBW\", \"WTW\", \"SRS\"], \"key\": {\"W\": \"#minecraft:planks\", \"B\": \"good-old-times:buffer_chest\", \"T\": \"good-old-times:transposer\", \"S\": \"minecraft:cobblestone\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("redpower_relay", "{\"result\": {\"id\": \"good-old-times:redpower_relay\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WBW\", \"WTW\", \"SRS\"], \"key\": {\"W\": \"#minecraft:planks\", \"B\": \"good-old-times:buffer_chest\", \"T\": \"good-old-times:transposer\", \"S\": \"minecraft:cobblestone\", \"R\": \"good-old-times:red_doped_wafer\"}}"),
				Arguments.of("buffer_chest", "{\"result\": {\"id\": \"good-old-times:buffer_chest\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BWB\", \"W W\", \"BWB\"], \"key\": {\"B\": \"minecraft:iron_bars\", \"W\": \"#minecraft:planks\"}}"),
				Arguments.of("igniter", "{\"result\": {\"id\": \"good-old-times:igniter\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"NFN\", \"SDS\", \"SRS\"], \"key\": {\"N\": \"minecraft:netherrack\", \"F\": \"minecraft:flint_and_steel\", \"S\": \"minecraft:cobblestone\", \"D\": \"good-old-times:deployer\", \"R\": \"minecraft:redstone\"}}"),
				Arguments.of("assembler", "{\"result\": {\"id\": \"good-old-times:assembler\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BIB\", \"CDC\", \"IRI\"], \"key\": {\"B\": \"good-old-times:brass_ingot\", \"I\": \"minecraft:iron_ingot\", \"C\": \"good-old-times:bundled_cable\", \"D\": \"good-old-times:deployer\", \"R\": \"good-old-times:red_doped_wafer\"}}"));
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
