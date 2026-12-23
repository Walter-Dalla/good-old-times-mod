package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the data of the bees written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class ForestryBeesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	@ParameterizedTest
	@CsvSource({
		"item.good-old-times.bee_queen, Queen, Rainha",
		"item.good-old-times.bee_princess, Princess, Princesa",
		"item.good-old-times.bee_drone, Drone, Zangão",
		"item.good-old-times.scoop, Scoop, Coletor de Abelhas"})
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, lang("en_us").get(key).getAsString(), key);
		assertEquals(portuguese, lang("pt_br").get(key).getAsString(), key);
	}

	@ParameterizedTest
	@ValueSource(strings = {"bee_queen", "bee_princess", "bee_drone"})
	void eachKindHasItsThreePictures(String id) throws IOException {
		for (String look : new String[] {"", "_leporine", "_dark"}) {
			JsonObject textures = read(ASSETS.resolve("models/item/" + id + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "item/bee_outline", textures.get("layer0").getAsString());
			assertEquals(NS + "item/" + id + "_body" + look, textures.get("layer1").getAsString());
		}
	}

	@Test
	void theTagHasTheThreeKinds() throws IOException {
		assertEquals("[\"good-old-times:bee_queen\",\"good-old-times:bee_princess\",\"good-old-times:bee_drone\"]",
				read(DATA.resolve("tags/item/bees.json")).getAsJsonArray("values").toString());
	}

	@Test
	void theScoopIsSticksAroundWool() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/scoop.json"));
		assertEquals("[\"SWS\",\"SSS\",\" S \"]", recipe.getAsJsonArray("pattern").toString());
		assertEquals("minecraft:stick", recipe.getAsJsonObject("key").get("S").getAsString());
		assertEquals("#minecraft:wool", recipe.getAsJsonObject("key").get("W").getAsString());
		assertEquals(NS + "scoop", recipe.getAsJsonObject("result").get("id").getAsString());
	}

	private static JsonObject lang(String language) throws IOException {
		return read(LANG.resolve(language + ".json"));
	}

	private static JsonObject read(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
