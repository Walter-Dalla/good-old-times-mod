package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the reactor's data written by {@code runDatagen} and the lang files as plain files: the
 * flat model and texture of each part of the grid and the names in both languages. No game class
 * is loaded.
 */
class Ic2ReactorDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Lang key, English text, Portuguese text. */
	static Stream<Arguments> names() {
		String item = "item.good-old-times.";
		return Stream.of(
				Arguments.of(item + "uranium_cell", "Uranium Cell", "Célula de Urânio"),
				Arguments.of(item + "reactor_plating", "Reactor Plating", "Placa de Reator"),
				Arguments.of(item + "heat_disperser", "Heat Disperser", "Dissipador de Calor"),
				Arguments.of(item + "depleted_isotope_cell", "Depleted Isotope Cell", "Célula de Isótopo Esgotado"),
				Arguments.of(item + "re_enriched_uranium_cell", "Re-Enriched Uranium Cell", "Célula de Urânio Reenriquecido"),
				Arguments.of(item + "near_depleted_uranium_cell", "Near-Depleted Uranium Cell", "Célula de Urânio Quase Esgotado"));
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

	@ParameterizedTest
	@ValueSource(strings = {"uranium_cell", "reactor_plating", "heat_disperser", "depleted_isotope_cell", "re_enriched_uranium_cell",
			"near_depleted_uranium_cell"})
	void partHasFlatModelAndTexture(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "item/" + id, model.get("model").getAsString());
		JsonObject flat = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString());
		assertEquals(NS + "item/" + id, flat.getAsJsonObject("textures").get("layer0").getAsString());
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + id + ".png"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void partIsNamedInBothLanguages(String key, String english, String portuguese) throws IOException {
		assertEquals(english, name(key, "en_us"), "en_us " + key);
		assertEquals(portuguese, name(key, "pt_br"), "pt_br " + key);
	}
}
