package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the devices data written by {@code runDatagen} and the lang files as plain JSON: the
 * teleporter's recipe, drop, block state and models, the frequency transmitter's recipe, and the
 * names and the transmitter's five messages in both languages; the recipes, drops and models of the
 * Tesla coil, magnetizer and luminator
 * ({@code docs/modpack/industrialcraft-2-aparelhos.md}). No game class is loaded.
 */
class Ic2DevicesDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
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

	/** The model's texture per slot, {@code block/<id><suffix>}, and each file 16x16. */
	private static void assertTextures(String id, String look, Map<String, String> suffixes) throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/" + id + look + ".json")).getAsJsonObject("textures");
		for (Map.Entry<String, String> slot : suffixes.entrySet()) {
			String name = "block/" + id + slot.getValue();
			assertEquals(NS + name, textures.get(slot.getKey()).getAsString(), id + look + " " + slot.getKey());
			BufferedImage image = ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
			assertEquals("16x16", image.getWidth() + "x" + image.getHeight(), name);
		}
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
			assertTextures(TELEPORTER, look, Map.of("side", "_side" + look, "top", "_top" + look, "bottom", "_bottom"));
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
	void transmitterHasItsFiveMessagesInEnglish() throws IOException {
		assertEquals("The transmitter now points at this teleporter.", text(MESSAGE + "linked", "en_us"));
		assertEquals("A teleporter cannot be its own target.", text(MESSAGE + "self", "en_us"));
		assertEquals("Teleportation link unchanged.", text(MESSAGE + "unchanged", "en_us"));
		assertEquals("Teleportation link established.", text(MESSAGE + "established", "en_us"));
		assertEquals("Frequency Transmitter unlinked", text(MESSAGE + "unlinked", "en_us"));
	}

	/**
	 * The Tesla coil, magnetizer and luminator: their 1.95b recipes, the coil's casing drop, the
	 * magnetizer dropping itself, the luminator dropping nothing, its 24 block states over its box
	 * models, and the three names in both languages.
	 */
	@Test
	void smallDevicesRecipesAndModelsAreWritten() throws IOException {
		JsonObject tesla = read(DATA.resolve("recipe/tesla_coil.json"));
		assertEquals(List.of("RRR", "RMR", "ICI"), pattern(tesla));
		assertEquals(Map.of(
				"R", "minecraft:redstone",
				"M", NS + "mv_transformer",
				"I", "#c:ingots/refined_iron",
				"C", NS + "electronic_circuit"), keys(tesla));
		JsonObject magnetizer = read(DATA.resolve("recipe/magnetizer.json"));
		assertEquals(List.of("RFR", "RMR", "RFR"), pattern(magnetizer));
		assertEquals(Map.of("R", "minecraft:redstone", "F", NS + "iron_fence", "M", NS + "machine_block"), keys(magnetizer));
		JsonObject luminator = read(DATA.resolve("recipe/luminator.json"));
		assertEquals(List.of("ICI", "GTG", "GGG"), pattern(luminator));
		assertEquals(Map.of(
				"I", "#c:ingots/refined_iron",
				"C", NS + "copper_cable",
				"G", "minecraft:glass",
				"T", NS + "ultra_low_current_cable"), keys(luminator));
		assertEquals(8, luminator.getAsJsonObject("result").get("count").getAsInt());

		assertEquals(NS + "machine_block", onlyDrop("tesla_coil"));
		assertEquals(NS + "magnetizer", onlyDrop("magnetizer"));
		assertTrue(!Files.exists(DATA.resolve("loot_table/blocks/luminator.json")), "the luminator has a drop");

		assertTextures("tesla_coil", "", Map.of("side", "_side", "end", "_top"));
		assertTextures("magnetizer", "", Map.of("side", "_side", "top", "_top", "bottom", "_bottom"));
		JsonObject variants = read(ASSETS.resolve("blockstates/luminator.json")).getAsJsonObject("variants");
		assertEquals(24, variants.size(), "variants");
		assertEquals(NS + "block/luminator_north_small_lit",
				variants.getAsJsonObject("facing=north,full_cover=false,lit=true").get("model").getAsString());
		assertEquals(NS + "block/luminator_up", variants.getAsJsonObject("facing=up,full_cover=false,lit=false").get("model").getAsString());
		JsonObject wall = read(ASSETS.resolve("models/block/luminator_north_small_lit.json"));
		assertEquals(NS + "block/luminator_lit", wall.getAsJsonObject("textures").get("lamp").getAsString());
		JsonObject box = wall.getAsJsonArray("elements").get(0).getAsJsonObject();
		assertEquals(List.of(6, 3, 14), box.getAsJsonArray("from").asList().stream().map(JsonElement::getAsInt).toList());
		assertEquals(List.of(10, 13, 16), box.getAsJsonArray("to").asList().stream().map(JsonElement::getAsInt).toList());
		assertEquals(NS + "block/luminator_inventory",
				read(ASSETS.resolve("items/luminator.json")).getAsJsonObject("model").get("model").getAsString());

		assertEquals("Tesla Coil", text("block.good-old-times.tesla_coil", "en_us"));
		assertEquals("Bobina de Tesla", text("block.good-old-times.tesla_coil", "pt_br"));
		assertEquals("Magnetizer", text("block.good-old-times.magnetizer", "en_us"));
		assertEquals("Magnetizador", text("block.good-old-times.magnetizer", "pt_br"));
		assertEquals("Luminator", text("block.good-old-times.luminator", "en_us"));
		assertEquals("Luminador", text("block.good-old-times.luminator", "pt_br"));
	}

	private static String onlyDrop(String block) throws IOException {
		JsonArray pools = read(DATA.resolve("loot_table/blocks/" + block + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size(), block);
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size(), block);
		return entries.get(0).getAsJsonObject().get("name").getAsString();
	}

	@Test
	void transmitterMessagesInPortuguese() throws IOException {
		assertEquals("O transmissor agora aponta para este teletransportador.", text(MESSAGE + "linked", "pt_br"));
		assertEquals("Um teletransportador não pode ser o próprio destino.", text(MESSAGE + "self", "pt_br"));
		assertEquals("Ligação de teletransporte inalterada.", text(MESSAGE + "unchanged", "pt_br"));
		assertEquals("Ligação de teletransporte estabelecida.", text(MESSAGE + "established", "pt_br"));
		assertEquals("Transmissor de Frequência desligado", text(MESSAGE + "unlinked", "pt_br"));
	}
}
