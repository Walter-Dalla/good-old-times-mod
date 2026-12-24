package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the screwdriver written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerHandToolsDataTest {
	private static final Path RECIPE = Path.of("src/main/generated/data/good-old-times/recipe/screwdriver.json");
	private static final Path MODEL = Path.of("src/main/generated/assets/good-old-times/models/item/screwdriver.json");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");

	/** The iron on the left, the stick below it to the right. */
	@Test
	void recipeIsAnIngotAndAStickOnTheDiagonal() throws IOException {
		JsonObject recipe = read(RECIPE);
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(List.of("I ", " S"), recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		JsonObject key = recipe.getAsJsonObject("key");
		assertEquals(2, key.size());
		assertEquals("minecraft:iron_ingot", key.get("I").getAsString());
		assertEquals("minecraft:stick", key.get("S").getAsString());
		JsonObject made = recipe.getAsJsonObject("result");
		assertEquals("good-old-times:screwdriver", made.get("id").getAsString());
		assertEquals(1, made.has("count") ? made.get("count").getAsInt() : 1);
	}

	@Test
	void heldLikeAToolWithItsTexture() throws IOException {
		JsonObject model = read(MODEL);
		assertEquals("minecraft:item/handheld", model.get("parent").getAsString());
		assertEquals("good-old-times:item/screwdriver", model.getAsJsonObject("textures").get("layer0").getAsString());
		assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/item/screwdriver.png")));
	}

	@Test
	void bothLanguagesHaveTheName() throws IOException {
		assertEquals("Screwdriver", name("en_us"));
		assertEquals("Chave de Fenda", name("pt_br"));
	}

	private static String name(String language) throws IOException {
		return read(RESOURCES.resolve("lang/" + language + ".json")).get("item.good-old-times.screwdriver").getAsString();
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
