package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower wires written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerWiresDataTest {
	private static final Path ITEMS = Path.of("src/main/generated/assets/good-old-times/items");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.red_alloy_wire", "Red Alloy Wire", "Fio de Liga Vermelha"),
				Arguments.of("item.good-old-times.white_insulated_wire", "White Insulated Wire", "Fio Isolado Branco"),
				Arguments.of("item.good-old-times.orange_insulated_wire", "Orange Insulated Wire", "Fio Isolado Laranja"),
				Arguments.of("item.good-old-times.magenta_insulated_wire", "Magenta Insulated Wire", "Fio Isolado Magenta"),
				Arguments.of("item.good-old-times.light_blue_insulated_wire", "Light Blue Insulated Wire", "Fio Isolado Azul-Claro"),
				Arguments.of("item.good-old-times.yellow_insulated_wire", "Yellow Insulated Wire", "Fio Isolado Amarelo"),
				Arguments.of("item.good-old-times.lime_insulated_wire", "Lime Insulated Wire", "Fio Isolado Verde-Limão"),
				Arguments.of("item.good-old-times.pink_insulated_wire", "Pink Insulated Wire", "Fio Isolado Rosa"),
				Arguments.of("item.good-old-times.gray_insulated_wire", "Gray Insulated Wire", "Fio Isolado Cinza"),
				Arguments.of("item.good-old-times.light_gray_insulated_wire", "Light Gray Insulated Wire", "Fio Isolado Cinza-Claro"),
				Arguments.of("item.good-old-times.cyan_insulated_wire", "Cyan Insulated Wire", "Fio Isolado Ciano"),
				Arguments.of("item.good-old-times.purple_insulated_wire", "Purple Insulated Wire", "Fio Isolado Roxo"),
				Arguments.of("item.good-old-times.blue_insulated_wire", "Blue Insulated Wire", "Fio Isolado Azul"),
				Arguments.of("item.good-old-times.brown_insulated_wire", "Brown Insulated Wire", "Fio Isolado Marrom"),
				Arguments.of("item.good-old-times.green_insulated_wire", "Green Insulated Wire", "Fio Isolado Verde"),
				Arguments.of("item.good-old-times.red_insulated_wire", "Red Insulated Wire", "Fio Isolado Vermelho"),
				Arguments.of("item.good-old-times.black_insulated_wire", "Black Insulated Wire", "Fio Isolado Preto"),
				Arguments.of("item.good-old-times.bundled_cable", "Bundled Cable", "Cabo Agrupado"),
				Arguments.of("item.good-old-times.white_bundled_cable", "White Bundled Cable", "Cabo Agrupado Branco"),
				Arguments.of("item.good-old-times.orange_bundled_cable", "Orange Bundled Cable", "Cabo Agrupado Laranja"),
				Arguments.of("item.good-old-times.magenta_bundled_cable", "Magenta Bundled Cable", "Cabo Agrupado Magenta"),
				Arguments.of("item.good-old-times.light_blue_bundled_cable", "Light Blue Bundled Cable", "Cabo Agrupado Azul-Claro"),
				Arguments.of("item.good-old-times.yellow_bundled_cable", "Yellow Bundled Cable", "Cabo Agrupado Amarelo"),
				Arguments.of("item.good-old-times.lime_bundled_cable", "Lime Bundled Cable", "Cabo Agrupado Verde-Limão"),
				Arguments.of("item.good-old-times.pink_bundled_cable", "Pink Bundled Cable", "Cabo Agrupado Rosa"),
				Arguments.of("item.good-old-times.gray_bundled_cable", "Gray Bundled Cable", "Cabo Agrupado Cinza"),
				Arguments.of("item.good-old-times.light_gray_bundled_cable", "Light Gray Bundled Cable", "Cabo Agrupado Cinza-Claro"),
				Arguments.of("item.good-old-times.cyan_bundled_cable", "Cyan Bundled Cable", "Cabo Agrupado Ciano"),
				Arguments.of("item.good-old-times.purple_bundled_cable", "Purple Bundled Cable", "Cabo Agrupado Roxo"),
				Arguments.of("item.good-old-times.blue_bundled_cable", "Blue Bundled Cable", "Cabo Agrupado Azul"),
				Arguments.of("item.good-old-times.brown_bundled_cable", "Brown Bundled Cable", "Cabo Agrupado Marrom"),
				Arguments.of("item.good-old-times.green_bundled_cable", "Green Bundled Cable", "Cabo Agrupado Verde"),
				Arguments.of("item.good-old-times.red_bundled_cable", "Red Bundled Cable", "Cabo Agrupado Vermelho"),
				Arguments.of("item.good-old-times.black_bundled_cable", "Black Bundled Cable", "Cabo Agrupado Preto"),
				Arguments.of("item.good-old-times.blue_alloy_wire", "Blue Alloy Wire", "Fio de Liga Azul"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Every item names only the type of the model that the client draws in code. */
	@ParameterizedTest
	@MethodSource("names")
	void theItemNamesTheModelOfTheWires(String key, String english, String portuguese) throws IOException {
		String id = key.substring(key.lastIndexOf('.') + 1);
		assertEquals(JsonParser.parseString("{\"model\": {\"type\": \"good-old-times:redpower_wire\"}}"), read(ITEMS.resolve(id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
