package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the nano saber, the scanners, the EU meter, the wrenches and the cutter as
 * plain files: each has its held model (two for the saber, picked by its on component), texture,
 * names, id row and a recipe of the § Receitas grid table of {@code industrialcraft-2-ferramentas.md}
 * written to a file; every chat line of these items has both names. No game class is loaded.
 */
class Ic2UtilityToolsDataTest {
	private static final Path IDS = Path.of("docs/modpack/ids.md");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> items() {
		return Stream.of(
				Arguments.of("nano_saber", "Nano Saber", "Sabre Nano"),
				Arguments.of("od_scanner", "OD Scanner", "Scanner OD"),
				Arguments.of("ov_scanner", "OV Scanner", "Scanner OV"),
				Arguments.of("eu_meter", "EU-Reader", "Medidor de EU"),
				Arguments.of("ic2_wrench", "Wrench", "Chave Inglesa"),
				Arguments.of("electric_wrench", "Electric Wrench", "Chave Inglesa Elétrica"),
				Arguments.of("cutter", "Insulation Cutter", "Alicate de Isolamento"));
	}

	/** The chat lines of the scanners, the meter and the electric wrench. */
	static Stream<String> messages() {
		return Stream.of("scan_density", "scan_value", "meter_start", "meter_power", "lossless_enabled", "lossless_disabled",
				"wrench_not_enough_energy");
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	/** A held model {@code item/<model>} textured by {@code item/<model>}. */
	private static void assertHeldModel(String model) throws IOException {
		JsonObject held = read(ASSETS.resolve("models/item/" + model + ".json"));
		assertEquals("minecraft:item/handheld", held.get("parent").getAsString(), model);
		assertEquals(NS + "item/" + model, held.getAsJsonObject("textures").get("layer0").getAsString(), model);
	}

	private static void assertSquareTexture(String model) throws IOException {
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + model + ".png"));
	}

	@ParameterizedTest
	@MethodSource("items")
	void itemHasModelNamesRowAndRecipe(String id, String english, String portuguese) throws IOException {
		if (!id.equals("nano_saber")) {
			JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
			assertEquals(NS + "item/" + id, model.get("model").getAsString(), id);
			assertHeldModel(id);
			assertSquareTexture(id);
		}
		assertEquals(english, name("item.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("item.good-old-times." + id, "pt_br"), "pt_br " + id);
		assertTrue(rowsUnder("### IC2: ferramentas").contains("| `" + NS + id + "` | item | `ic2` | ic2-electric-items |"), "ids.md row of " + id);
		List<Ic2ToolsDataTest.Row> recipes = Ic2ToolsDataTest.table().stream().filter(row -> row.result().equals(id)).toList();
		assertTrue(!recipes.isEmpty(), "no recipe row for " + id);
		for (Ic2ToolsDataTest.Row row : recipes) {
			assertTrue(Files.isRegularFile(RECIPES.resolve(row.file() + ".json")), "no recipe file " + row.file());
		}
	}

	/** The saber shows {@code item/nano_saber_active} while its on component is there, {@code item/nano_saber} otherwise. */
	@Test
	void saberModelFollowsItsOnComponent() throws IOException {
		JsonObject model = read(ASSETS.resolve("items/nano_saber.json")).getAsJsonObject("model");
		assertEquals("minecraft:condition", model.get("type").getAsString());
		assertEquals("minecraft:has_component", model.get("property").getAsString());
		assertEquals(NS + "saber_active", model.get("component").getAsString());
		assertEquals(NS + "item/nano_saber_active", model.getAsJsonObject("on_true").get("model").getAsString());
		assertEquals(NS + "item/nano_saber", model.getAsJsonObject("on_false").get("model").getAsString());
		assertHeldModel("nano_saber");
		assertSquareTexture("nano_saber");
		assertHeldModel("nano_saber_active");
	}

	/** The lit saber's texture is two different 16 × 16 frames, one over the other, one tick each. */
	@Test
	void litSaberAlternatesTwoFrames() throws IOException {
		BufferedImage strip = ImageIO.read(TEXTURES.resolve("item/nano_saber_active.png").toFile());
		assertEquals(16, strip.getWidth());
		assertEquals(32, strip.getHeight());
		assertFalse(Arrays.equals(strip.getRGB(0, 0, 16, 16, null, 0, 16), strip.getRGB(0, 16, 16, 16, null, 0, 16)), "the two frames are the same");
		JsonObject animation = read(TEXTURES.resolve("item/nano_saber_active.png.mcmeta")).getAsJsonObject("animation");
		assertEquals(1, animation.get("frametime").getAsInt());
	}

	@ParameterizedTest
	@MethodSource("messages")
	void chatLineHasBothNames(String message) throws IOException {
		String key = "message.good-old-times." + message;
		assertTrue(name(key, "en_us") != null, "en_us " + key);
		assertTrue(name(key, "pt_br") != null, "pt_br " + key);
	}

	/** Both value scanner recipes give the value scanner, the second with the RE battery where the first takes the density scanner. */
	@Test
	void valueScannerHasBothShapes() throws IOException {
		JsonObject first = read(RECIPES.resolve("ov_scanner.json"));
		JsonObject second = read(RECIPES.resolve("ov_scanner_alt.json"));
		assertEquals(first.get("pattern"), second.get("pattern"));
		assertEquals(NS + "od_scanner", first.getAsJsonObject("key").get("S").getAsString());
		assertEquals(NS + "re_battery", second.getAsJsonObject("key").get("S").getAsString());
		assertEquals(NS + "ov_scanner", second.getAsJsonObject("result").get("id").getAsString());
		assertEquals(NS + "electric_shaped", second.get("type").getAsString());
	}

	private static List<String> rowsUnder(String heading) throws IOException {
		List<String> rows = new ArrayList<>();
		boolean inside = false;
		for (String line : Files.readAllLines(IDS)) {
			if (line.startsWith("#")) {
				inside = line.equals(heading);
			} else if (inside && line.startsWith("| `")) {
				rows.add(line);
			}
		}
		return rows;
	}
}
