package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the Philosopher's Stone of Equivalent Exchange 2 written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2StoneDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English text, Portuguese text. */
	static Stream<Arguments> texts() {
		return Stream.of(
				Arguments.of("item.good-old-times.philosophers_stone", "Philosopher's Stone", "Pedra Filosofal"),
				Arguments.of("message.good-old-times.ee2.stone_mode.cube", "Philosopher's Stone: cube mode", "Pedra Filosofal: modo cubo"),
				Arguments.of("message.good-old-times.ee2.stone_mode.line", "Philosopher's Stone: line mode", "Pedra Filosofal: modo linha"),
				Arguments.of("message.good-old-times.ee2.stone_mode.panel", "Philosopher's Stone: panel mode", "Pedra Filosofal: modo painel"),
				Arguments.of("entity.good-old-times.philosopher_essence", "Philosopher's Essence", "Essência Filosofal"),
				Arguments.of("container.good-old-times.ee2.portable_crafting", "Portable Crafting", "Bancada Portátil"),
				Arguments.of("message.good-old-times.ee2.klein_points", "Klein Star: %s EMC", "Estrela de Klein: %s EMC"));
	}

	@ParameterizedTest
	@MethodSource("texts")
	void bothLanguagesHaveTheText(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	@Test
	void theModelShowsTheStonesTexture() throws IOException {
		String path = NS + "item/philosophers_stone";
		JsonObject model = read(ASSETS.resolve("models/item/philosophers_stone.json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString());
		assertEquals(path, model.getAsJsonObject("textures").get("layer0").getAsString());
		assertEquals(path, read(ASSETS.resolve("items/philosophers_stone.json")).getAsJsonObject("model").get("model").getAsString());
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("philosophers_stone", "{\"result\": {\"id\": \"good-old-times:philosophers_stone\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LRL\", \"RXR\", \"LRL\"], \"key\": {\"L\": \"minecraft:glowstone_dust\", \"R\": \"minecraft:redstone\", \"X\": \"minecraft:diamond\"}}"),
				Arguments.of("philosophers_stone_alt", "{\"result\": {\"id\": \"good-old-times:philosophers_stone\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"RLR\", \"LXL\", \"RLR\"], \"key\": {\"L\": \"minecraft:glowstone_dust\", \"R\": \"minecraft:redstone\", \"X\": \"minecraft:diamond\"}}"));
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
