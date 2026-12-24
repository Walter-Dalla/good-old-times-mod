package com.goodoldtimes.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the data of the sniffers written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class WirelessSniffersDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");
	private static final String NS = "good-old-times:";

	@ParameterizedTest
	@CsvSource({"wireless_sniffer, Wireless Sniffer, Farejador Sem Fio", "private_sniffer, Private Sniffer, Farejador Privado"})
	void bothLanguagesHaveTheName(String id, String english, String portuguese) throws IOException {
		String key = "item.good-old-times." + id;
		assertEquals(english, read(RESOURCES.resolve("lang/en_us.json")).get(key).getAsString());
		assertEquals(portuguese, read(RESOURCES.resolve("lang/pt_br.json")).get(key).getAsString());
	}

	@ParameterizedTest
	@CsvSource({"wireless_sniffer", "private_sniffer"})
	void theModelIsItsFlatTexture(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString());
		assertEquals(NS + "item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString());
		assertEquals(NS + "item/" + id, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString());
		assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/item/" + id + ".png")), "no texture");
	}

	@ParameterizedTest
	@CsvSource({"wireless_sniffer, receiver_dish, wireless_transceiver", "private_sniffer, blaze_receiver_dish, blaze_transceiver"})
	void theRecipeIsTheOriginalOne(String id, String dish, String transceiver) throws IOException {
		JsonObject recipe = read(RECIPES.resolve(id + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(List.of("dtd", "rBr", "SSS"), recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		assertEquals(Map.of("d", NS + dish, "t", NS + transceiver, "r", "minecraft:redstone", "B", "minecraft:stone_button", "S", "minecraft:stone"),
				recipe.getAsJsonObject("key").entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getAsString())));
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + id, result.get("id").getAsString());
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
