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
 * Reads the data of RedPower logic parts written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerLogicPartsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.stone_wafer", "Stone Wafer", "Pastilha de Pedra"),
				Arguments.of("item.good-old-times.stone_wire", "Stone Wire", "Fio de Pedra"),
				Arguments.of("item.good-old-times.stone_anode", "Stone Anode", "Ânodo de Pedra"),
				Arguments.of("item.good-old-times.stone_cathode", "Stone Cathode", "Cátodo de Pedra"),
				Arguments.of("item.good-old-times.stone_pointer", "Stone Pointer", "Ponteiro de Pedra"),
				Arguments.of("item.good-old-times.stone_redwire", "Stone Redwire", "Fio Vermelho de Pedra"),
				Arguments.of("item.good-old-times.plate_assembly", "Plate Assembly", "Conjunto de Placas"),
				Arguments.of("item.good-old-times.silicon_chip", "Silicon Chip", "Chip de Silício"),
				Arguments.of("item.good-old-times.tainted_silicon_chip", "Tainted Silicon Chip", "Chip de Silício Contaminado"),
				Arguments.of("item.good-old-times.stone_bundle", "Stone Bundle", "Feixe de Pedra"));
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
				Arguments.of("stone_wafer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_wire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_anode", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_cathode", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_pointer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_redwire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("plate_assembly", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silicon_chip", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("tainted_silicon_chip", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("stone_bundle", "item", "layer0", "minecraft:item/generated"));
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

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
