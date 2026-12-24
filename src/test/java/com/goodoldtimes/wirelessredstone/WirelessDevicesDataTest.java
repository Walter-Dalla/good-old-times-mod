package com.goodoldtimes.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.wirelessredstone.ether.NeedleRule;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the remote and the triangulator written by {@code runDatagen}, the lang files and
 * the textures as plain files. No game class is loaded.
 */
class WirelessDevicesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.wireless_remote", "Wireless Remote", "Controle Remoto Sem Fio"),
				Arguments.of("item.good-old-times.wireless_triangulator", "Wireless Triangulator", "Triangulador Sem Fio"),
				Arguments.of("item.good-old-times.wireless_device.tuned", "%s %s", "%s %s"),
				Arguments.of("item.good-old-times.wireless_device.coloured", "%1$s %2$s %3$s", "%2$s %1$s %3$s"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** The colour comes before the name in English and after it in Portuguese; the number is always the last. */
	@Test
	void aTunedDeviceIsNamedInTheOrderOfTheLanguage() throws IOException {
		assertEquals("Red Wireless Remote 12", coloured("en_us", "Red", "Wireless Remote"));
		assertEquals("Controle Remoto Sem Fio Vermelho 12", coloured("pt_br", "Vermelho", "Controle Remoto Sem Fio"));
	}

	private static String coloured(String language, String colour, String name) throws IOException {
		return read(LANG.resolve(language + ".json")).get("item.good-old-times.wireless_device.coloured").getAsString()
				.formatted(colour, name, "12");
	}

	/** Recipe, which is also the item made, pattern and what each letter stands for. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("wireless_remote", List.of("t", "b"), Map.of("t", NS + "wireless_transceiver", "b", "minecraft:stone_button")),
				Arguments.of("wireless_triangulator", List.of(" i ", "iti", " i "),
						Map.of("i", "minecraft:iron_ingot", "t", NS + "wireless_transceiver")));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void theRecipeIsTheOriginalOne(String made, List<String> pattern, Map<String, String> key) throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + made + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), made);
		assertEquals(pattern, recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), made);
		assertEquals(key, recipe.getAsJsonObject("key").entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getAsString())), made);
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + made, result.get("id").getAsString(), made);
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1, made);
	}

	/** In use the remote shows its lit picture; in both states the frequency tints the second layer, and nothing the first. */
	@Test
	void theRemoteIsLitWhileOnAndTintedByItsFrequency() throws IOException {
		JsonObject model = read(ASSETS.resolve("items/wireless_remote.json")).getAsJsonObject("model");
		assertEquals("minecraft:condition", model.get("type").getAsString());
		assertEquals("minecraft:has_component", model.get("property").getAsString());
		assertEquals(NS + "wireless_remote_on", model.get("component").getAsString());
		assertTinted(model.getAsJsonObject("on_true"), "wireless_remote_on", "wireless_remote_tint");
		assertTinted(model.getAsJsonObject("on_false"), "wireless_remote", "wireless_remote_tint");
	}

	/** The frequency tints the gradient, and the needle over it, when there is one, is one of the drawings of the rule. */
	@Test
	void theTriangulatorIsTheTintedDialUnderTheNeedle() throws IOException {
		JsonArray layers = triangulator();
		assertEquals(2, layers.size());
		assertTinted(layers.get(0).getAsJsonObject(), "wireless_triangulator", "wireless_triangulator_tint");
		JsonObject needle = layers.get(1).getAsJsonObject();
		assertEquals("minecraft:range_dispatch", needle.get("type").getAsString());
		assertEquals(NS + "wireless_needle", needle.get("property").getAsString());
		assertEquals("minecraft:empty", needle.getAsJsonObject("fallback").get("type").getAsString());
	}

	/** Each drawing is two white pictures, with a pixel exactly where the rule paints that part, and the model shows the pair at its number. */
	@Test
	void everyNeedleFrameMatchesTheRule() throws IOException {
		JsonArray entries = triangulator().get(1).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(104, NeedleRule.FRAMES);
		assertEquals(NeedleRule.FRAMES, entries.size());
		for (int frame = 0; frame < NeedleRule.FRAMES; frame++) {
			String tip = "wireless_triangulator_needle_tip_" + frame;
			String side = "wireless_triangulator_needle_side_" + frame;
			byte[] pixels = NeedleRule.pixels(frame);
			assertPaints(tip, pixels, NeedleRule.TIP);
			assertPaints(side, pixels, NeedleRule.SIDE);
			JsonObject entry = entries.get(frame).getAsJsonObject();
			assertEquals(frame, entry.get("threshold").getAsDouble());
			JsonObject model = entry.getAsJsonObject("model");
			String name = "wireless_triangulator_needle_" + frame;
			assertEquals(NS + "item/" + name, model.get("model").getAsString());
			assertLayers(name, tip, side);
			JsonArray tints = model.getAsJsonArray("tints");
			assertEquals(2, tints.size(), name);
			for (int layer = 0; layer < 2; layer++) {
				JsonObject tint = tints.get(layer).getAsJsonObject();
				assertEquals(NS + "wireless_needle", tint.get("type").getAsString(), name);
				assertEquals(layer == 0, tint.get("tip").getAsBoolean(), name);
			}
		}
	}

	private static JsonArray triangulator() throws IOException {
		JsonObject model = read(ASSETS.resolve("items/wireless_triangulator.json")).getAsJsonObject("model");
		assertEquals("minecraft:composite", model.get("type").getAsString());
		return model.getAsJsonArray("models");
	}

	private static void assertPaints(String texture, byte[] pixels, byte part) throws IOException {
		BufferedImage image = ImageIO.read(TEXTURES.resolve("item/" + texture + ".png").toFile());
		assertEquals(NeedleRule.SIZE, image.getWidth(), texture);
		assertEquals(NeedleRule.SIZE, image.getHeight(), texture);
		for (int i = 0; i < pixels.length; i++) {
			int x = i % NeedleRule.SIZE;
			int y = i / NeedleRule.SIZE;
			assertEquals(pixels[i] == part ? 0xFFFFFFFF : 0, image.getRGB(x, y), texture + " at " + x + ", " + y);
		}
	}

	private static void assertTinted(JsonObject model, String texture, String tint) throws IOException {
		assertEquals(NS + "item/" + texture, model.get("model").getAsString());
		JsonArray tints = model.getAsJsonArray("tints");
		assertEquals(2, tints.size(), texture);
		assertEquals("minecraft:constant", tints.get(0).getAsJsonObject().get("type").getAsString(), texture);
		assertEquals(-1, tints.get(0).getAsJsonObject().get("value").getAsInt(), texture);
		assertEquals(NS + "wireless_frequency", tints.get(1).getAsJsonObject().get("type").getAsString(), texture);
		assertLayers(texture, texture, tint);
	}

	/** The flat model {@code item/<name>} shows these textures, in this order, and each is a file. */
	private static void assertLayers(String name, String... textures) throws IOException {
		JsonObject layers = read(ASSETS.resolve("models/item/" + name + ".json")).getAsJsonObject("textures");
		assertEquals(textures.length, layers.size(), name);
		for (int layer = 0; layer < textures.length; layer++) {
			assertEquals(NS + "item/" + textures[layer], layers.get("layer" + layer).getAsString(), name);
			assertTrue(Files.isRegularFile(TEXTURES.resolve("item/" + textures[layer] + ".png")), textures[layer]);
		}
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
