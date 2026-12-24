package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the Klein stars of Equivalent Exchange 2 written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2KleinDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.klein_star_ein", "Klein Star Ein", "Estrela de Klein Ein"),
				Arguments.of("item.good-old-times.klein_star_zwei", "Klein Star Zwei", "Estrela de Klein Zwei"),
				Arguments.of("item.good-old-times.klein_star_drei", "Klein Star Drei", "Estrela de Klein Drei"),
				Arguments.of("item.good-old-times.klein_star_vier", "Klein Star Vier", "Estrela de Klein Vier"),
				Arguments.of("item.good-old-times.klein_star_sphere", "Klein Star Sphere", "Estrela de Klein Sphere"),
				Arguments.of("item.good-old-times.klein_star_omega", "Klein Star Omega", "Estrela de Klein Omega"));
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
				Arguments.of("klein_star_ein", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("klein_star_zwei", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("klein_star_drei", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("klein_star_vier", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("klein_star_sphere", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("klein_star_omega", "item", "layer0", "minecraft:item/generated"));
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

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("klein_star_ein", "{\"result\": {\"id\": \"good-old-times:klein_star_ein\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"FFF\", \"FDF\", \"FFF\"], \"key\": {\"F\": \"good-old-times:mobius_fuel\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("ee2_klein_merge", "{\"type\": \"good-old-times:ee2_klein_merge\"}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	/** Merging four empty stars neither makes nor loses EMC; the merge recipe's file does not say what it gives. */
	@Test
	void aStarIsWorthFourOfTheLevelBefore() {
		List<String> stars = List.of("ein", "zwei", "drei", "vier", "sphere", "omega");
		for (int at = 1; at < stars.size(); at++) {
			int before = EmcTable.get().base(NS + "klein_star_" + stars.get(at - 1));
			assertTrue(before > 0, stars.get(at - 1));
			assertEquals(4 * before, EmcTable.get().base(NS + "klein_star_" + stars.get(at)), stars.get(at));
		}
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
