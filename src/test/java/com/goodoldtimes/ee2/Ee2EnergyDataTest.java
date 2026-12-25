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
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of Equivalent Exchange 2 energy written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2EnergyDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.energy_collector", "Energy Collector", "Coletor de Energia"),
				Arguments.of("block.good-old-times.energy_collector_mk2", "Collector MK2", "Coletor MK2"),
				Arguments.of("block.good-old-times.energy_collector_mk3", "Collector MK3", "Coletor MK3"),
				Arguments.of("block.good-old-times.antimatter_relay", "Anti-Matter Relay", "Relé de Antimatéria"),
				Arguments.of("block.good-old-times.antimatter_relay_mk2", "Relay MK2", "Relé MK2"),
				Arguments.of("block.good-old-times.antimatter_relay_mk3", "Relay MK3", "Relé MK3"));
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
				Arguments.of("energy_collector", List.of(NS + "energy_collector"), "pickaxe", "any"),
				Arguments.of("energy_collector_mk2", List.of(NS + "energy_collector_mk2"), "pickaxe", "any"),
				Arguments.of("energy_collector_mk3", List.of(NS + "energy_collector_mk3"), "pickaxe", "any"),
				Arguments.of("antimatter_relay", List.of(NS + "antimatter_relay"), "pickaxe", "any"),
				Arguments.of("antimatter_relay_mk2", List.of(NS + "antimatter_relay_mk2"), "pickaxe", "any"),
				Arguments.of("antimatter_relay_mk3", List.of(NS + "antimatter_relay_mk3"), "pickaxe", "any"));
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

	/** TileCollector.java:734-750 and TileRelay2.java:641-657: top, front, and the side everywhere else. */
	@ParameterizedTest
	@ValueSource(strings = {"energy_collector", "energy_collector_mk2", "energy_collector_mk3", "antimatter_relay", "antimatter_relay_mk2",
			"antimatter_relay_mk3"})
	void theBottomLooksLikeTheSides(String id) throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/" + id + ".json")).getAsJsonObject("textures");
		for (String[] face : new String[][] {{"top", "_top"}, {"front", "_front"}, {"side", "_side"}, {"bottom", "_side"}}) {
			assertEquals(NS + "block/" + id + face[1], textures.get(face[0]).getAsString(), face[0]);
			assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/good-old-times/textures/block/" + id + face[1] + ".png")), id + face[1]);
		}
		assertEquals(NS + "block/" + id, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString());
		assertEquals(4, read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants").size());
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("energy_collector", "{\"result\": {\"id\": \"good-old-times:energy_collector\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SGS\", \"SDS\", \"SFS\"], \"key\": {\"S\": \"minecraft:glowstone\", \"G\": \"minecraft:glass\", \"D\": \"minecraft:diamond_block\", \"F\": \"minecraft:furnace\"}}"),
				Arguments.of("energy_collector_mk2", "{\"result\": {\"id\": \"good-old-times:energy_collector_mk2\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SDS\", \"SCS\", \"SSS\"], \"key\": {\"S\": \"minecraft:glowstone\", \"D\": \"good-old-times:dark_matter\", \"C\": \"good-old-times:energy_collector\"}}"),
				Arguments.of("energy_collector_mk3", "{\"result\": {\"id\": \"good-old-times:energy_collector_mk3\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SDS\", \"SCS\", \"SSS\"], \"key\": {\"S\": \"minecraft:glowstone\", \"D\": \"good-old-times:red_matter\", \"C\": \"good-old-times:energy_collector_mk2\"}}"),
				Arguments.of("antimatter_relay", "{\"result\": {\"id\": \"good-old-times:antimatter_relay\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"OGO\", \"OAO\", \"OOO\"], \"key\": {\"O\": \"minecraft:obsidian\", \"G\": \"minecraft:glass\", \"A\": \"minecraft:diamond_block\"}}"),
				Arguments.of("antimatter_relay_mk2", "{\"result\": {\"id\": \"good-old-times:antimatter_relay_mk2\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ODO\", \"OAO\", \"OOO\"], \"key\": {\"O\": \"minecraft:obsidian\", \"D\": \"good-old-times:dark_matter\", \"A\": \"good-old-times:antimatter_relay\"}}"),
				Arguments.of("antimatter_relay_mk3", "{\"result\": {\"id\": \"good-old-times:antimatter_relay_mk3\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ODO\", \"OAO\", \"OOO\"], \"key\": {\"O\": \"minecraft:obsidian\", \"D\": \"good-old-times:red_matter\", \"A\": \"good-old-times:antimatter_relay_mk2\"}}"));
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
