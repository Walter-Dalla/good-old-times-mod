package com.goodoldtimes.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of Wireless Redstone items written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class WirelessItemsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.obsidian_stick", "Obsidian Stick", "Bastão de Obsidiana"),
				Arguments.of("item.good-old-times.stone_bowl", "Stone Bowl", "Tigela de Pedra"),
				Arguments.of("item.good-old-times.rether_pearl", "Rether Pearl", "Pérola de Réter"),
				Arguments.of("item.good-old-times.wireless_transceiver", "Wireless Transceiver", "Transceptor Sem Fio"),
				Arguments.of("item.good-old-times.blaze_transceiver", "Blaze Transceiver", "Transceptor de Blaze"),
				Arguments.of("item.good-old-times.receiver_dish", "Receiver Dish", "Antena Receptora"),
				Arguments.of("item.good-old-times.blaze_receiver_dish", "Blaze Receiver Dish", "Antena Receptora de Blaze"),
				Arguments.of("tag.item.c.rods.obsidian", "Obsidian Rods", "Bastões de Obsidiana"));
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
				Arguments.of("obsidian_stick", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_bowl", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("rether_pearl", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("wireless_transceiver", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("blaze_transceiver", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("receiver_dish", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("blaze_receiver_dish", "item", "layer0", "minecraft:item/generated"));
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
				Arguments.of("c/tags/item/rods/obsidian", "obsidian_stick"));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsTheId(String tag, String id) throws IOException {
		assertTrue(tagged(tag, id), tag + " without " + id);
	}

	/** Recipe file, pattern, what each letter stands for, id and count made. */
	static Stream<Arguments> recipes() {
		Map<String, String> pearl = Map.of("r", "minecraft:redstone", "g", "minecraft:glowstone_dust", "p", "minecraft:ender_pearl");
		return Stream.of(
				Arguments.of("obsidian_stick", List.of("O", "O"), Map.of("O", "minecraft:obsidian"), "obsidian_stick", 2),
				Arguments.of("stone_bowl", List.of("S S", " S "), Map.of("S", "minecraft:stone"), "stone_bowl", 1),
				Arguments.of("rether_pearl", List.of("rgr", "gpg", "rgr"), pearl, "rether_pearl", 1),
				Arguments.of("rether_pearl_from_glowstone_corners", List.of("grg", "rpr", "grg"), pearl, "rether_pearl", 1),
				Arguments.of("wireless_transceiver", List.of("r", "o"), Map.of("r", NS + "rether_pearl", "o", "#c:rods/obsidian"),
						"wireless_transceiver", 1),
				Arguments.of("blaze_transceiver", List.of("t", "b"), Map.of("t", NS + "rether_pearl", "b", "minecraft:blaze_rod"),
						"blaze_transceiver", 1),
				Arguments.of("receiver_dish", List.of("t", "b"), Map.of("t", NS + "wireless_transceiver", "b", NS + "stone_bowl"),
						"receiver_dish", 1),
				Arguments.of("blaze_receiver_dish", List.of("t", "b"), Map.of("t", NS + "blaze_transceiver", "b", NS + "stone_bowl"),
						"blaze_receiver_dish", 1));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void theRecipeIsTheOriginalOne(String file, List<String> pattern, Map<String, String> key, String made, int count) throws IOException {
		JsonObject recipe = read(DATA.resolve("good-old-times/recipe/" + file + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), file);
		assertEquals(pattern, recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), file);
		assertEquals(key, recipe.getAsJsonObject("key").entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getAsString())), file);
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + made, result.get("id").getAsString(), file);
		assertEquals(count, result.has("count") ? result.get("count").getAsInt() : 1, file);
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
