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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the IC2 cells and tin cans written by {@code runDatagen}, the lang files and the
 * textures as plain files (ic2-machines-4): flat model, texture and both names of each id. No
 * game class is loaded.
 */
class Ic2CellsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> items() {
		return Stream.of(
				Arguments.of("empty_cell", "Empty Cell", "Célula Vazia"),
				Arguments.of("water_cell", "Water Cell", "Célula de Água"),
				Arguments.of("lava_cell", "Lava Cell", "Célula de Lava"),
				Arguments.of("hydrated_coal_cell", "H. Coal Cell", "Célula de Carvão H."),
				Arguments.of("bio_cell", "Bio Cell", "Célula Bio"),
				Arguments.of("coalfuel_cell", "Coalfuel Cell", "Célula de Combustível de Carvão"),
				Arguments.of("biofuel_cell", "Biofuel Cell", "Célula de Biocombustível"),
				Arguments.of("electrolyzed_water_cell", "Electrolyzed Water Cell", "Célula de Água Eletrolisada"),
				Arguments.of("coolant_cell", "Coolant Cell", "Célula de Refrigerante"),
				Arguments.of("tin_can", "Tin Can", "Lata de Estanho"),
				Arguments.of("filled_tin_can", "Filled Tin Can", "Lata de Estanho Cheia"));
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
	@MethodSource("items")
	void itemHasFlatModelTextureAndNames(String id, String english, String portuguese) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "item/" + id, model.get("model").getAsString(), id);
		JsonObject flat = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, flat.getAsJsonObject("textures").get("layer0").getAsString(), id);
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + id + ".png"));
		assertEquals(english, name("item.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("item.good-old-times." + id, "pt_br"), "pt_br " + id);
	}
}
