package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the devices data written by {@code runDatagen} and the lang files as plain JSON: the
 * teleporter's recipe, drop, block state and models, the frequency transmitter's recipe, and the
 * names and the transmitter's five messages in both languages
 * ({@code docs/modpack/industrialcraft-2-aparelhos.md}). No game class is loaded.
 */
class Ic2DevicesDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";
	private static final String TELEPORTER = "teleporter";
	private static final String MESSAGE = "message.good-old-times.frequency_transmitter.";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String text(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	private static Map<String, String> keys(JsonObject recipe) {
		JsonObject key = recipe.getAsJsonObject("key");
		return key.keySet().stream().collect(Collectors.toMap(k -> k, k -> key.get(k).getAsString()));
	}

	private static List<String> pattern(JsonObject recipe) {
		return recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList();
	}

	@Test
	void teleporterRecipeIsGlowstoneTransmitterCablesCasingAndDiamond() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + TELEPORTER + ".json"));
		assertEquals(List.of("GFG", "CMC", "GDG"), pattern(recipe));
		assertEquals(Map.of(
				"G", "#c:dusts/glowstone",
				"F", NS + "frequency_transmitter",
				"C", NS + "copper_cable",
				"M", NS + "advanced_machine_block",
				"D", "#c:gems/diamond"), keys(recipe));
		assertEquals(NS + TELEPORTER, recipe.getAsJsonObject("result").get("id").getAsString());
	}

	@Test
	void transmitterRecipeIsACableOverTwoCircuits() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/frequency_transmitter.json"));
		assertEquals(List.of("c", "C", "C"), pattern(recipe));
		assertEquals(Map.of("c", NS + "copper_cable", "C", NS + "electronic_circuit"), keys(recipe));
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + "frequency_transmitter", result.get("id").getAsString());
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, "count " + result.get("count"));
	}

	@Test
	void teleporterDropsAnAdvancedMachineCasing() throws IOException {
		JsonArray pools = read(DATA.resolve("loot_table/blocks/" + TELEPORTER + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + "advanced_machine_block", entries.get(0).getAsJsonObject().get("name").getAsString());
	}

	@Test
	void teleporterHasIdleAndActiveModels() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + TELEPORTER + ".json")).getAsJsonObject("variants");
		assertEquals(2, variants.size(), "variants");
		assertEquals(NS + "block/" + TELEPORTER, variants.getAsJsonObject("active=false").get("model").getAsString());
		assertEquals(NS + "block/" + TELEPORTER + "_active", variants.getAsJsonObject("active=true").get("model").getAsString());
		for (String look : List.of("", "_active")) {
			JsonObject textures = read(ASSETS.resolve("models/block/" + TELEPORTER + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "block/" + TELEPORTER + "_side" + look, textures.get("side").getAsString(), look);
			assertEquals(NS + "block/" + TELEPORTER + "_top" + look, textures.get("end").getAsString(), look);
		}
		assertEquals(NS + "block/" + TELEPORTER,
				read(ASSETS.resolve("items/" + TELEPORTER + ".json")).getAsJsonObject("model").get("model").getAsString());
		assertEquals(NS + "item/frequency_transmitter",
				read(ASSETS.resolve("items/frequency_transmitter.json")).getAsJsonObject("model").get("model").getAsString());
	}

	@Test
	void namesInBothLanguages() throws IOException {
		assertEquals("Teleporter", text("block.good-old-times." + TELEPORTER, "en_us"));
		assertEquals("Teletransportador", text("block.good-old-times." + TELEPORTER, "pt_br"));
		assertEquals("Frequency Transmitter", text("item.good-old-times.frequency_transmitter", "en_us"));
		assertEquals("Transmissor de Frequência", text("item.good-old-times.frequency_transmitter", "pt_br"));
	}

	@Test
	void transmitterMessagesInEnglishAreTheFiveLinesOf195b() throws IOException {
		assertEquals("Frequency Transmitter linked to Teleporter.", text(MESSAGE + "linked", "en_us"));
		assertEquals("Can't link Teleporter to itself.", text(MESSAGE + "self", "en_us"));
		assertEquals("Teleportation link unchanged.", text(MESSAGE + "unchanged", "en_us"));
		assertEquals("Teleportation link established.", text(MESSAGE + "established", "en_us"));
		assertEquals("Frequency Transmitter unlinked", text(MESSAGE + "unlinked", "en_us"));
	}

	@Test
	void transmitterMessagesInPortuguese() throws IOException {
		assertEquals("Transmissor de Frequência ligado ao Teletransportador.", text(MESSAGE + "linked", "pt_br"));
		assertEquals("Não dá para ligar o Teletransportador a ele mesmo.", text(MESSAGE + "self", "pt_br"));
		assertEquals("Ligação de teletransporte inalterada.", text(MESSAGE + "unchanged", "pt_br"));
		assertEquals("Ligação de teletransporte estabelecida.", text(MESSAGE + "established", "pt_br"));
		assertEquals("Transmissor de Frequência desligado", text(MESSAGE + "unlinked", "pt_br"));
	}
}
