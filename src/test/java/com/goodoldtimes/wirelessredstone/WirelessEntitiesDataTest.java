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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the thrown devices of Wireless Redstone written by {@code runDatagen} and the lang
 * files as plain files. No game class is loaded.
 */
class WirelessEntitiesDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.wireless_tracker", "Wireless Tracker", "Rastreador Sem Fio"),
				Arguments.of("item.good-old-times.wireless_tracker.tuned", "Wireless Tracker %s", "Rastreador Sem Fio %s"),
				Arguments.of("entity.good-old-times.wireless_tracker", "Wireless Tracker", "Rastreador Sem Fio"),
				Arguments.of("item.good-old-times.rep", "REP", "REP"),
				Arguments.of("entity.good-old-times.rep", "REP", "REP"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Recipe file, pattern, what each letter stands for. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("wireless_tracker", List.of(" p ", "OOO", " s "),
						Map.of("p", NS + "rether_pearl", "O", "minecraft:obsidian", "s", "minecraft:slime_ball")),
				Arguments.of("rep", List.of(" Ot", "OpO", "tO "),
						Map.of("O", "minecraft:obsidian", "t", NS + "blaze_transceiver", "p", NS + "rether_pearl")));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void theRecipeIsTheOriginalOne(String id, List<String> pattern, Map<String, String> key) throws IOException {
		JsonObject recipe = read(RECIPES.resolve(id + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), id);
		assertEquals(pattern, recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), id);
		assertEquals(key, recipe.getAsJsonObject("key").entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getAsString())), id);
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + id, result.get("id").getAsString(), id);
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1, id);
	}

	/** The tracker has no flat picture: its item is drawn by code, moving, in the three placements of the original. */
	@Test
	void theTrackerItemIsDrawnByCode() throws IOException {
		JsonObject moving = read(ASSETS.resolve("items/wireless_tracker.json")).getAsJsonObject("model");
		assertEquals(NS + "moving", moving.get("type").getAsString());
		JsonObject special = moving.getAsJsonObject("model");
		assertEquals("minecraft:special", special.get("type").getAsString());
		assertEquals(NS + "wireless_tracker", special.getAsJsonObject("model").get("type").getAsString());
		assertEquals(NS + "item/wireless_tracker", special.get("base").getAsString());
		JsonObject base = read(ASSETS.resolve("models/item/wireless_tracker.json"));
		assertTrue(base.getAsJsonObject("display").keySet().containsAll(List.of("gui", "ground", "firstperson_righthand", "thirdperson_righthand")));
		assertEquals("minecraft:block/obsidian", base.getAsJsonObject("textures").get("particle").getAsString());
	}

	@Test
	void theRepItemShowsItsOwnTexture() throws IOException {
		assertEquals(NS + "item/rep", read(ASSETS.resolve("items/rep.json")).getAsJsonObject("model").get("model").getAsString());
		assertEquals(NS + "item/rep", read(ASSETS.resolve("models/item/rep.json")).getAsJsonObject("textures").get("layer0").getAsString());
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
