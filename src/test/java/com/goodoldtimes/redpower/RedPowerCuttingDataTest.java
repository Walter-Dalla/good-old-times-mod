package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.goodoldtimes.redpower.micro.Micro;

/**
 * Reads the recipes of the microblocks written by {@code runDatagen} as plain files, and checks that the
 * rule of the crafting grid gives nothing for free. No game class is loaded.
 */
class RedPowerCuttingDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final String NS = "good-old-times:";
	/** Cells of the largest crafting grid. */
	private static final int CELLS = 9;
	/** The worth of a whole block, see {@link #worth}. */
	private static final int BLOCK = 32;

	@Test
	void theRecipeOfTheGridHasOnlyItsType() throws IOException {
		assertEquals(JsonParser.parseString("{\"type\": \"" + NS + "microblock_crafting\"}"), read("microblock_crafting"));
	}

	/** Iron strips of 2 eighths around a diamond cover of 2. */
	@Test
	void theDrawplateIsAPanelOfDiamondAmongStripsOfIron() throws IOException {
		JsonObject recipe = read("diamond_drawplate");
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		List<String> pattern = new ArrayList<>();
		recipe.getAsJsonArray("pattern").forEach(row -> pattern.add(row.getAsString()));
		assertEquals(List.of(" I ", "IDI", " I "), pattern);
		assertEquals(2, recipe.getAsJsonObject("key").size());
		assertPiece("strip_2", "iron", recipe.getAsJsonObject("key").get("I"));
		assertPiece("cover_2", "diamond", recipe.getAsJsonObject("key").get("D"));
		assertResult(recipe, NS + "diamond_drawplate", 1);
	}

	/** Only the diamond saw, whatever its wear. */
	@Test
	void aBouleAndTheDiamondSawGiveSixteenWafers() throws IOException {
		JsonObject recipe = read("silicon_wafer");
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
		List<String> ingredients = new ArrayList<>();
		recipe.getAsJsonArray("ingredients").forEach(ingredient -> ingredients.add(ingredient.getAsString()));
		assertEquals(List.of(NS + "silicon_boule", NS + "diamond_handsaw"), ingredients);
		assertResult(recipe, NS + "silicon_wafer", 16);
	}

	@ParameterizedTest
	@CsvSource({"diamonds_from_panel, cover_2, diamond, minecraft:diamond, 2", "diamond_from_cover, cover_1, diamond, minecraft:diamond, 1",
			"iron_ingots_from_panel, cover_2, iron, minecraft:iron_ingot, 2", "iron_ingot_from_cover, cover_1, iron, minecraft:iron_ingot, 1"})
	void aThinPieceGivesItsMaterialBack(String file, String shape, String material, String item, int count) throws IOException {
		JsonObject recipe = read(file);
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
		assertEquals(1, recipe.getAsJsonArray("ingredients").size());
		assertPiece(shape, material, recipe.getAsJsonArray("ingredients").get(0));
		assertResult(recipe, item, count);
	}

	private static void assertPiece(String shape, String material, JsonElement ingredient) {
		assertEquals(JsonParser.parseString("""
				{"fabric:type": "fabric:components", "base": "good-old-times:microblock",
				 "components": {"good-old-times:microblock": {"shape": "%s", "material": "%s"}}}""".formatted(shape, material)), ingredient);
	}

	private static void assertResult(JsonObject recipe, String item, int count) {
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(item, result.get("id").getAsString());
		assertEquals(count, result.has("count") ? result.get("count").getAsInt() : 1);
	}

	/** Neither a cut, nor a turn, nor a join of any number of pieces gives more of the block than it took. */
	@Test
	void nothingComesOutBiggerThanItWentIn() {
		assertNoGain(BLOCK, Micro.cut(null, false), "a block cut");
		assertNoGain(BLOCK, Micro.cut(null, true), "a block cut across");
		for (Micro.Shape shape : Micro.SHAPES) {
			assertNoGain(worth(shape), Micro.cut(shape, false), shape.name() + " cut");
			assertNoGain(worth(shape), Micro.cut(shape, true), shape.name() + " cut across");
			assertNoGain(worth(shape), Micro.turn(shape), shape.name() + " turned");
			for (int count = 2; count <= CELLS; count++) {
				// The pieces with this one: any thicknesses, so any sum from one eighth each to seven each.
				for (int sum = shape.eighths() + count - 1; sum <= shape.eighths() + 7 * (count - 1); sum++) {
					int taken = worth(new Micro.Shape(shape.family(), 1)) * sum;
					String pieces = count + " pieces of " + sum + " eighths with " + shape.name();
					assertNoGain(taken, Micro.join(shape.family(), count, sum, shape.eighths(), false), pieces);
					if (count == 8 && sum == count * shape.eighths()) {
						assertNoGain(taken, Micro.join(shape.family(), count, sum, shape.eighths(), true), pieces + " in a ring");
					}
				}
			}
		}
	}

	private static void assertNoGain(int taken, Micro.@Nullable Result result, String what) {
		if (result != null) {
			int given = result.count() * worth(result.shape());
			assertTrue(given <= taken, what + " takes " + taken + "/32 of a block and gives " + given + "/32");
		}
	}

	/** How much of a block it takes to cut a piece, in 1/32: half of a cover for a strip, half of that for a corner. */
	private static int worth(Micro.@Nullable Shape shape) {
		if (shape == null) {
			return BLOCK;
		}
		return shape.eighths() * switch (shape.family()) {
			case COVER, HOLLOW, COLUMN -> 4; // a column is the strip of twice its number
			case STRIP -> 2;
			case CORNER -> 1;
		};
	}

	private static JsonObject read(String recipe) throws IOException {
		Path file = RECIPES.resolve(recipe + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
