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
 * Reads the data of RedPower tubes written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerTubesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.pneumatic_tube", "Pneumatic Tube", "Tubo Pneumático"),
				Arguments.of("item.good-old-times.redstone_tube", "Redstone Tube", "Tubo de Redstone"),
				Arguments.of("item.good-old-times.restriction_tube", "Restriction Tube", "Tubo de Restrição"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("pneumatic_tube", "{\"result\": {\"id\": \"good-old-times:pneumatic_tube\", \"count\": 8}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BGB\"], \"key\": {\"B\": \"good-old-times:brass_ingot\", \"G\": \"minecraft:glass\"}}"),
				Arguments.of("redstone_tube", "{\"result\": {\"id\": \"good-old-times:redstone_tube\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:pneumatic_tube\", \"minecraft:redstone\"]}"),
				Arguments.of("restriction_tube", "{\"result\": {\"id\": \"good-old-times:restriction_tube\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:pneumatic_tube\", \"minecraft:iron_ingot\"]}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
