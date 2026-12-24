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
 * Reads the data of RedPower saws written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerSawsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.iron_handsaw", "Iron Handsaw", "Serra de Ferro"),
				Arguments.of("item.good-old-times.ruby_handsaw", "Ruby Handsaw", "Serra de Rubi"),
				Arguments.of("item.good-old-times.emerald_handsaw", "Emerald Handsaw", "Serra de Esmeralda"),
				Arguments.of("item.good-old-times.sapphire_handsaw", "Sapphire Handsaw", "Serra de Safira"),
				Arguments.of("item.good-old-times.diamond_handsaw", "Diamond Handsaw", "Serra de Diamante"));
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
				Arguments.of("iron_handsaw", "item", "layer0", "minecraft:item/handheld_rod"),
				Arguments.of("ruby_handsaw", "item", "layer0", "minecraft:item/handheld_rod"),
				Arguments.of("emerald_handsaw", "item", "layer0", "minecraft:item/handheld_rod"),
				Arguments.of("sapphire_handsaw", "item", "layer0", "minecraft:item/handheld_rod"),
				Arguments.of("diamond_handsaw", "item", "layer0", "minecraft:item/handheld_rod"));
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
