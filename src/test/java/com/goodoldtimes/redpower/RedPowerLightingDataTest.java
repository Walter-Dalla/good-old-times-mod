package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the data of RedPower 2's lamps written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class RedPowerLightingDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Colour, English name, Portuguese name. */
	static Stream<Arguments> lamps() {
		return Stream.of(
				Arguments.of("white", "White Lamp", "Lâmpada Branca"),
				Arguments.of("orange", "Orange Lamp", "Lâmpada Laranja"),
				Arguments.of("magenta", "Magenta Lamp", "Lâmpada Magenta"),
				Arguments.of("light_blue", "Light Blue Lamp", "Lâmpada Azul-Clara"),
				Arguments.of("yellow", "Yellow Lamp", "Lâmpada Amarela"),
				Arguments.of("lime", "Lime Lamp", "Lâmpada Verde-Limão"),
				Arguments.of("pink", "Pink Lamp", "Lâmpada Rosa"),
				Arguments.of("gray", "Gray Lamp", "Lâmpada Cinza"),
				Arguments.of("light_gray", "Light Gray Lamp", "Lâmpada Cinza-Clara"),
				Arguments.of("cyan", "Cyan Lamp", "Lâmpada Ciano"),
				Arguments.of("purple", "Purple Lamp", "Lâmpada Roxa"),
				Arguments.of("blue", "Blue Lamp", "Lâmpada Azul"),
				Arguments.of("brown", "Brown Lamp", "Lâmpada Marrom"),
				Arguments.of("green", "Green Lamp", "Lâmpada Verde"),
				Arguments.of("red", "Red Lamp", "Lâmpada Vermelha"),
				Arguments.of("black", "Black Lamp", "Lâmpada Preta"));
	}

	private static Stream<String> colours() {
		return lamps().map(row -> (String) row.get()[0]);
	}

	@Test
	void thereAreSixteenLamps() throws IOException {
		try (Stream<Path> files = Files.list(DATA.resolve("recipe"))) {
			assertEquals(16, files.filter(file -> file.getFileName().toString().endsWith("_lamp.json")).count());
		}
		assertEquals(16, colours().distinct().count());
	}

	@ParameterizedTest
	@MethodSource("lamps")
	void bothLanguagesHaveTheName(String colour, String english, String portuguese) throws IOException {
		String key = "block.good-old-times." + colour + "_lamp";
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	@ParameterizedTest
	@MethodSource("colours")
	void recipeIsGlassLumarAndRedstone(String colour) throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + colour + "_lamp.json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(JsonParser.parseString("[\"GLG\", \"GLG\", \"GRG\"]"), recipe.get("pattern"));
		assertEquals(JsonParser.parseString("{\"G\": \"minecraft:glass\", \"L\": \"" + NS + colour + "_lumar\", \"R\": \"minecraft:redstone\"}"),
				recipe.get("key"));
		assertEquals(JsonParser.parseString("{\"id\": \"" + NS + colour + "_lamp\"}"), recipe.get("result"));
	}

	@ParameterizedTest
	@MethodSource("colours")
	void blockStateHasOneModelUnlitAndOneLit(String colour) throws IOException {
		String model = NS + "block/" + colour + "_lamp";
		JsonObject variants = read(ASSETS.resolve("blockstates/" + colour + "_lamp.json")).getAsJsonObject("variants");
		assertEquals(Set.of("lit=false", "lit=true"), variants.keySet());
		assertEquals(model, variants.getAsJsonObject("lit=false").get("model").getAsString());
		assertEquals(model + "_lit", variants.getAsJsonObject("lit=true").get("model").getAsString());
		assertEquals(model, read(ASSETS.resolve("models/block/" + colour + "_lamp.json")).getAsJsonObject("textures").get("all").getAsString());
		assertEquals(model, read(ASSETS.resolve("items/" + colour + "_lamp.json")).getAsJsonObject("model").get("model").getAsString());
	}

	/** The lamp inside its glow, which stands 0.8 out on each side; both at full brightness, no face darker than another. */
	@ParameterizedTest
	@MethodSource("colours")
	void litModelIsABrightCubeInsideItsGlow(String colour) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/" + colour + "_lamp_lit.json"));
		JsonObject textures = model.getAsJsonObject("textures");
		assertEquals(NS + "block/" + colour + "_lamp_lit", textures.get("lamp").getAsString());
		assertEquals(NS + "block/" + colour + "_lamp_glow", textures.get("glow").getAsString());
		assertFalse(model.get("ambientocclusion").getAsBoolean());
		JsonArray elements = model.getAsJsonArray("elements");
		assertEquals(2, elements.size());
		assertBrightBox(elements.get(0).getAsJsonObject(), "#lamp", 0.0, 16.0);
		assertBrightBox(elements.get(1).getAsJsonObject(), "#glow", -0.8, 16.8);
	}

	private static void assertBrightBox(JsonObject box, String texture, double from, double to) {
		for (int axis = 0; axis < 3; axis++) {
			assertEquals(from, box.getAsJsonArray("from").get(axis).getAsDouble(), 1.0E-9);
			assertEquals(to, box.getAsJsonArray("to").get(axis).getAsDouble(), 1.0E-9);
		}
		assertEquals(15, box.get("light_emission").getAsInt());
		assertEquals("up", box.get("shade_direction_override").getAsString());
		JsonObject faces = box.getAsJsonObject("faces");
		assertEquals(Set.of("down", "up", "north", "south", "west", "east"), faces.keySet());
		for (JsonElement face : faces.asMap().values()) {
			assertEquals(texture, face.getAsJsonObject().get("texture").getAsString());
		}
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
