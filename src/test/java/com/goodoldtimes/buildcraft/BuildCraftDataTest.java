package com.goodoldtimes.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the oil generation written by {@code runDatagen} as plain JSON (bc-energy-7): the placed
 * feature and the biome modifier. No game class is loaded.
 */
class BuildCraftDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");

	private static JsonObject read(String file) throws IOException {
		Path path = DATA.resolve(file);
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void oilDepositFeatureIsTheModsOwnType() throws IOException {
		assertEquals("good-old-times:oil_deposit", read("worldgen/feature/oil_deposit.json").get("type").getAsString());
	}

	/** No placement modifier: every chunk tries once at its corner, the feature rolls the chances. */
	@Test
	void oilDepositPlacedFeatureHasAnEmptyPlacement() throws IOException {
		JsonObject json = read("worldgen/placed_feature/oil_deposit.json");
		assertEquals("good-old-times:oil_deposit", json.get("feature").getAsString());
		assertTrue(json.getAsJsonArray("placement").isEmpty(), "placement: " + json.get("placement"));
	}

	@Test
	void oilDepositBiomeModifierAddsItToTheOverworldLast() throws IOException {
		JsonObject json = read("fabric/biome_modifier/add_oil_deposit.json");
		assertEquals("fabric:add_features", json.get("type").getAsString());
		assertEquals("#minecraft:is_overworld", json.get("biomes").getAsString());
		// a single placed feature is written as a plain string, several as a list
		JsonElement listed = json.get("features");
		List<String> features = listed.isJsonArray()
				? listed.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()
				: List.of(listed.getAsString());
		assertEquals(List.of("good-old-times:oil_deposit"), features);
		assertEquals("top_layer_modification", json.get("step").getAsString());
	}
}
