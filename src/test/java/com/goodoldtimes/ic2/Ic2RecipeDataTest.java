package com.goodoldtimes.ic2;

import static com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.shaped;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.Crafting;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.energy.TransformerTier;
import com.google.gson.JsonObject;

/**
 * Reads the recipes written by {@code runDatagen} as plain JSON: the four cable recipes of
 * ic2-energy and the cable and transformer recipes of ic2-machines ({@link Ic2CableCraftingDataTest})
 * and the storage and HV transformer recipes ({@link Ic2DeferredRecipesDataTest#storage()}) are
 * there, one file each, and no other recipe makes one of the EU network's blocks. No game class is loaded.
 */
class Ic2RecipeDataTest {
	private static final Path GENERATED = Ic2MaterialCraftingDataTest.GENERATED;
	private static final Path RECIPES = Ic2MaterialCraftingDataTest.RECIPES;
	private static final String NAMESPACE = Ic2MaterialCraftingDataTest.NS;

	static Stream<Crafting> table() {
		return Stream.concat(Stream.of(
				shaped("uninsulated_copper_cable", "uninsulated_copper_cable", 6, "III", "I", "#c:ingots/copper"),
				shaped("gold_cable", "gold_cable", 12, "III", "I", "#c:ingots/gold"),
				shaped("ultra_low_current_cable", "ultra_low_current_cable", 9, "III", "I", "#c:ingots/tin"),
				shaped("glass_fibre_cable", "glass_fibre_cable", 4, "GGG/RDR/GGG",
						"G", "minecraft:glass", "R", "minecraft:redstone", "D", "minecraft:diamond")),
				Stream.concat(Ic2CableCraftingDataTest.table(), Ic2DeferredRecipesDataTest.storage()));
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeMatchesTheTable(Crafting expected) throws IOException {
		Ic2MaterialCraftingDataTest.assertWritten(expected);
	}

	/**
	 * Every generated recipe, of any type and in any namespace, whose result is a block of the EU
	 * network is a file of the table (a result with several recipes has one file each).
	 */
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
		table().forEach(recipe -> expected.add(RECIPES.resolve(recipe.file() + ".json").toString()));
		List<Path> files = new ArrayList<>();
		try (Stream<Path> all = Files.walk(GENERATED)) {
			// <namespace>/recipe/<path>.json, sub-folders included.
			all.filter(path -> GENERATED.relativize(path).getNameCount() > 2
					&& GENERATED.relativize(path).getName(1).toString().equals("recipe") && path.toString().endsWith(".json"))
					.forEach(files::add);
		}
		Set<String> making = new TreeSet<>();
		for (Path file : files) {
			JsonObject result = Ic2MaterialCraftingDataTest.read(file).get("result") instanceof JsonObject object ? object : null;
			if (result != null && result.has("id") && runIds.contains(result.get("id").getAsString())) {
				making.add(file.toString());
			}
		}
		assertEquals(expected, making);
	}
}
