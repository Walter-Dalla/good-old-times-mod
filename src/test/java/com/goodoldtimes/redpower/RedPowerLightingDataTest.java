package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the blockstates and models of RedPower 2's lamps written by {@code runDatagen} as plain files; names, recipes
 * and loot are in {@link RedPowerLampsDataTest}. No game class is loaded.
 */
class RedPowerLightingDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final String NS = "good-old-times:";

	static Stream<String> colours() {
		return Stream.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue",
				"brown", "green", "red", "black");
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
