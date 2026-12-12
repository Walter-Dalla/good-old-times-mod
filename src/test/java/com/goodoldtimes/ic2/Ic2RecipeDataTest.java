package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.energy.TransformerTier;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the recipes written by {@code runDatagen} as plain JSON: the four cable recipes of this
 * run are there, and no other recipe makes one of the run's blocks. No game class is loaded.
 */
class Ic2RecipeDataTest {
	private static final Path GENERATED = Path.of("src/main/generated/data");
	private static final Path RECIPES = GENERATED.resolve("good-old-times/recipe");
	private static final String NAMESPACE = "good-old-times:";

	private record Expected(CableType result, int count, List<String> rows, Map<String, String> key) {
	}

	private static Expected recipe(CableType result, int count, String rows, String... symbolsAndIngredients) {
		Map<String, String> key = new TreeMap<>();
		for (int i = 0; i < symbolsAndIngredients.length; i += 2) {
			key.put(symbolsAndIngredients[i], symbolsAndIngredients[i + 1]);
		}
		return new Expected(result, count, List.of(rows.split(" / ")), key);
	}

	static Stream<Expected> table() {
		return Stream.of(
				recipe(CableType.UNINSULATED_COPPER_CABLE, 6, "III", "I", "#c:ingots/copper"),
				recipe(CableType.GOLD_CABLE, 12, "III", "I", "#c:ingots/gold"),
				recipe(CableType.ULTRA_LOW_CURRENT_CABLE, 9, "III", "I", "#c:ingots/tin"),
				recipe(CableType.GLASS_FIBRE_CABLE, 4, "GGG / RDR / GGG",
						"G", "minecraft:glass", "R", "minecraft:redstone", "D", "minecraft:diamond"));
	}

	private static JsonObject read(Path file) throws IOException {
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeMatchesTheTable(Expected expected) throws IOException {
		Path file = RECIPES.resolve(expected.result().id() + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		JsonObject json = read(file);

		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		assertEquals(expected.rows(), json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(expected.key(), key);

		JsonObject result = json.getAsJsonObject("result");
		assertEquals(NAMESPACE + expected.result().id(), result.get("id").getAsString());
		assertEquals(expected.count(), result.get("count").getAsInt());
	}

	/** Every generated recipe, in any namespace, whose result is a block of this run is one of the four. */
	@Test
	void noOtherRecipeMakesABlockOfTheRun() throws IOException {
		Set<String> runIds = new TreeSet<>();
		for (CableType type : CableType.values()) {
			runIds.add(NAMESPACE + type.id());
		}
		for (StorageTier tier : StorageTier.values()) {
			runIds.add(NAMESPACE + tier.id());
		}
		for (TransformerTier tier : TransformerTier.values()) {
			runIds.add(NAMESPACE + tier.id());
		}
		assertEquals(19, runIds.size());

		Set<String> expected = new TreeSet<>();
		table().forEach(recipe -> expected.add(RECIPES.resolve(recipe.result().id() + ".json").toString()));
		List<Path> files = new ArrayList<>();
		try (Stream<Path> all = Files.walk(GENERATED)) {
			// <namespace>/recipe/<path>.json, sub-folders included.
			all.filter(path -> GENERATED.relativize(path).getNameCount() > 2
					&& GENERATED.relativize(path).getName(1).toString().equals("recipe") && path.toString().endsWith(".json"))
					.forEach(files::add);
		}
		Set<String> making = new TreeSet<>();
		for (Path file : files) {
			JsonObject result = read(file).getAsJsonObject("result");
			if (result != null && result.has("id") && runIds.contains(result.get("id").getAsString())) {
				making.add(file.toString());
			}
		}
		assertEquals(expected, making);
	}
}
