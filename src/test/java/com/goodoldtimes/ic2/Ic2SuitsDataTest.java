package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the jetpacks, fuel cans and quantum suit as plain files: each of the eight
 * items has its model, texture, names and id row; every row of the armour doc's recipe table
 * that makes one of them is written; the quantum helmet has no recipe; the hover lines are named.
 * No game class is loaded.
 */
class Ic2SuitsDataTest {
	private static final Path IDS = Path.of("docs/modpack/ids.md");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	private static final Set<String> IDS_OF_LANE = Set.of("fuel_can", "filled_fuel_can", "jetpack", "electric_jetpack", "quantum_helmet",
			"quantum_chestplate", "quantum_leggings", "quantum_boots");

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> items() {
		return Stream.of(
				Arguments.of("fuel_can", "(Empty) Fuel Can", "Lata de Combustível (Vazia)"),
				Arguments.of("filled_fuel_can", "Filled Fuel Can", "Lata de Combustível Cheia"),
				Arguments.of("jetpack", "Jetpack", "Jetpack"),
				Arguments.of("electric_jetpack", "Electric Jetpack", "Jetpack Elétrico"),
				Arguments.of("quantum_helmet", "QuantumSuit Helmet", "Capacete Quântico"),
				Arguments.of("quantum_chestplate", "QuantumSuit Bodyarmor", "Peitoral Quântico"),
				Arguments.of("quantum_leggings", "QuantumSuit Leggings", "Calças Quânticas"),
				Arguments.of("quantum_boots", "QuantumSuit Boots", "Botas Quânticas"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	@ParameterizedTest
	@MethodSource("items")
	void itemHasModelTextureNamesAndRow(String id, String english, String portuguese) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "item/" + id, model.get("model").getAsString(), id);
		JsonObject flat = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, flat.getAsJsonObject("textures").get("layer0").getAsString(), id);
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + id + ".png"));
		assertEquals(english, name("item.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("item.good-old-times." + id, "pt_br"), "pt_br " + id);
		assertTrue(Files.readAllLines(IDS).contains("| `" + NS + id + "` | item | `ic2` | ic2-electric-items |"), "ids.md row of " + id);
	}

	/** The rows of the doc's recipe table that make this lane's items, each written as a recipe file. */
	@Test
	void everyRecipeRowOfTheLaneIsWritten() throws IOException {
		List<Ic2ArmorDataTest.Row> rows = Ic2ArmorDataTest.table().stream().filter(row -> IDS_OF_LANE.contains(row.result())).toList();
		assertEquals(List.of("fuel_can", "jetpack", "electric_jetpack", "quantum_chestplate", "quantum_leggings", "quantum_boots"),
				rows.stream().map(Ic2ArmorDataTest.Row::file).toList());
		for (Ic2ArmorDataTest.Row row : rows) {
			JsonObject recipe = read(RECIPES.resolve(row.file() + ".json"));
			assertEquals(NS + row.result(), recipe.getAsJsonObject("result").get("id").getAsString(), row.file());
		}
	}

	/** The quantum helmet needs reinforced glass, which does not exist yet. */
	@Test
	void quantumHelmetHasNoRecipe() {
		assertFalse(Files.exists(RECIPES.resolve("quantum_helmet.json")));
	}

	@ParameterizedTest
	@ValueSource(strings = {"hover_mode_enabled", "hover_mode_disabled"})
	void hoverLinesAreNamed(String line) throws IOException {
		assertNotNull(name("message.good-old-times." + line, "en_us"), "en_us " + line);
		assertNotNull(name("message.good-old-times." + line, "pt_br"), "pt_br " + line);
	}

	@Test
	void hoverLinesAreTheOriginalOnes() throws IOException {
		assertEquals("Hover Mode enabled.", name("message.good-old-times.hover_mode_enabled", "en_us"));
		assertEquals("Hover Mode disabled.", name("message.good-old-times.hover_mode_disabled", "en_us"));
	}
}
