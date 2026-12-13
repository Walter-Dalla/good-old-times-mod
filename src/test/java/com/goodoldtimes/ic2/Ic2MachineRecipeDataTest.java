package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the macerator, extractor and compressor recipes written by {@code runDatagen} as plain
 * JSON (ic2-machines-20): every recipe of the table is there with its type, ingredient, count and
 * result, and the three folders hold nothing else. No game class is loaded.
 */
class Ic2MachineRecipeDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final String NS = "good-old-times:";
	private static final Set<String> FOLDERS = Set.of("macerating", "extracting", "compressing");

	/** {@code folder/name}: the file; ingredient as written (an item id, or {@code #} and a tag). */
	private record Expected(String folder, String name, String ingredient, int count, String result, int resultCount) {
	}

	private static Expected macerating(String name, String ingredient, String result, int resultCount) {
		return new Expected("macerating", name, ingredient, 1, result, resultCount);
	}

	private static Expected extracting(String name, String result) {
		return new Expected("extracting", name, NS + name, 1, result, 1);
	}

	private static Expected compressing(String name, int count, String result) {
		return new Expected("compressing", name, ingredientOf(name), count, result, 1);
	}

	private static String ingredientOf(String name) {
		return Set.of("netherrack", "sand", "snowball").contains(name) ? "minecraft:" + name : NS + name;
	}

	static Stream<Expected> table() {
		return Stream.of(
				macerating("iron_ore", "#c:ores/iron", NS + "iron_dust", 2),
				macerating("raw_iron", "#c:raw_materials/iron", NS + "iron_dust", 2),
				macerating("gold_ore", "#c:ores/gold", NS + "gold_dust", 2),
				macerating("raw_gold", "#c:raw_materials/gold", NS + "gold_dust", 2),
				macerating("copper_ore", "#c:ores/copper", NS + "copper_dust", 2),
				macerating("raw_copper", "#c:raw_materials/copper", NS + "copper_dust", 2),
				macerating("tin_ore", "#c:ores/tin", NS + "tin_dust", 2),
				macerating("silver_ore", "#c:ores/silver", NS + "silver_dust", 2),
				macerating("iron_ingot", "#c:ingots/iron", NS + "iron_dust", 1),
				macerating("refined_iron_ingot", "#c:ingots/refined_iron", NS + "iron_dust", 1),
				macerating("gold_ingot", "#c:ingots/gold", NS + "gold_dust", 1),
				macerating("copper_ingot", "#c:ingots/copper", NS + "copper_dust", 1),
				macerating("tin_ingot", "#c:ingots/tin", NS + "tin_dust", 1),
				macerating("silver_ingot", "#c:ingots/silver", NS + "silver_dust", 1),
				macerating("coal", "minecraft:coal", NS + "coal_dust", 1),
				macerating("wool", "#minecraft:wool", "minecraft:string", 1),
				macerating("gravel", "minecraft:gravel", "minecraft:flint", 1),
				macerating("stone", "minecraft:stone", "minecraft:cobblestone", 1),
				macerating("cobblestone", "minecraft:cobblestone", "minecraft:sand", 1),
				macerating("sandstone", "minecraft:sandstone", "minecraft:sand", 1),
				macerating("ice", "minecraft:ice", "minecraft:snowball", 1),
				macerating("clay", "minecraft:clay", NS + "clay_dust", 2),
				macerating("glowstone", "minecraft:glowstone", "minecraft:glowstone_dust", 4),
				macerating("bone", "minecraft:bone", "minecraft:bone_meal", 5),
				macerating("plantball", NS + "plantball", "minecraft:dirt", 8),
				macerating("blaze_rod", "minecraft:blaze_rod", "minecraft:blaze_powder", 5),
				extracting("bio_cell", NS + "biofuel_cell"),
				extracting("hydrated_coal_cell", NS + "coalfuel_cell"),
				extracting("water_cell", NS + "coolant_cell"),
				extracting("coolant_cell", NS + "hydration_cell"),
				macerating("spider_eye", "minecraft:spider_eye", NS + "grin_powder", 2),
				macerating("coffee_beans", NS + "coffee_beans", NS + "coffee_powder", 3),
				compressing("plantball", 1, NS + "compressed_plants"),
				compressing("hydrated_coal_dust", 1, NS + "hydrated_coal"),
				compressing("netherrack", 3, "minecraft:nether_bricks"),
				compressing("sand", 1, "minecraft:sandstone"),
				compressing("snowball", 1, "minecraft:ice"),
				compressing("water_cell", 1, "minecraft:snowball"),
				compressing("mixed_metal_ingot", 1, NS + "advanced_alloy"),
				compressing("carbon_mesh", 1, NS + "carbon_plate"),
				compressing("coal_ball", 1, NS + "compressed_coal_ball"),
				compressing("coal_chunk", 1, "minecraft:diamond"),
				// ic2-machines-38, over the resources of the run.
				new Expected("extracting", "sticky_resin", NS + "sticky_resin", 1, NS + "rubber", 3),
				new Expected("extracting", "rubber_sapling", NS + "rubber_sapling", 1, NS + "rubber", 1),
				new Expected("extracting", "rubber_wood", NS + "rubber_wood", 1, NS + "rubber", 1),
				new Expected("compressing", "uranium_drop", "#c:raw_materials/uranium", 1, NS + "uranium_ingot", 1),
				new Expected("compressing", "uranium_ore", "#c:ores/uranium", 1, NS + "uranium_ingot", 1),
				// The construction foam's pellet.
				compressing("construction_foam", 1, NS + "cf_pellet"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static int countOr1(JsonObject object) {
		JsonElement count = object.get("count");
		return count == null ? 1 : count.getAsInt();
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeIsWrittenAsTheTableSays(Expected expected) throws IOException {
		String where = expected.folder() + "/" + expected.name();
		JsonObject recipe = read(RECIPES.resolve(where + ".json"));
		assertEquals(NS + expected.folder(), recipe.get("type").getAsString(), where);
		assertEquals(expected.ingredient(), recipe.get("ingredient").getAsString(), where);
		assertEquals(expected.count(), countOr1(recipe), where);
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(expected.result(), result.get("id").getAsString(), where);
		assertEquals(expected.resultCount(), countOr1(result), where);
	}

	@Test
	void theFoldersHoldOnlyTheTable() throws IOException {
		Set<String> written = new TreeSet<>();
		for (String folder : FOLDERS) {
			try (Stream<Path> files = Files.list(RECIPES.resolve(folder))) {
				files.forEach(file -> written.add(folder + "/" + file.getFileName()));
			}
		}
		Set<String> expected = new TreeSet<>();
		table().forEach(row -> expected.add(row.folder() + "/" + row.name() + ".json"));
		assertEquals(expected, written);
	}

	@Test
	void silverOreTagExistsForTheRecipeToLoad() throws IOException {
		JsonObject tag = read(Path.of("src/main/generated/data/c/tags/item/ores/silver.json"));
		assertTrue(tag.has("values"), "c:ores/silver has no values list");
	}
}
