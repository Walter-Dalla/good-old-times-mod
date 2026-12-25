package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the alloy furnace's recipes and advancements written by {@code runDatagen} as plain files, against the table
 * of {@code docs/modpack/redpower-2-fornalha-de-liga.md}. No game class is loaded.
 */
class RedPowerAlloyRecipeDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe/alloy_smelting");
	private static final Path ADVANCEMENTS = Path.of("src/main/generated/data/good-old-times/advancement/redpower");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";
	private static final String IRON = "minecraft:iron_ingot";
	private static final String GOLD = "minecraft:gold_ingot";
	private static final String REDSTONE = "4 minecraft:redstone";
	private static final String NIKOLITE = "4 " + NS + "nikolite";

	/** Ingredients and result, each as "count id". */
	private record Row(List<String> ingredients, String result) {
	}

	/** Every recipe of the furnace by file name, without the wires melted back; one more or one less file fails. */
	private static Map<String, Row> table() {
		Map<String, Row> table = new TreeMap<>();
		row(table, "red_alloy_ingot_from_iron_ingot", 1, NS + "red_alloy_ingot", REDSTONE, "1 " + IRON);
		row(table, "red_alloy_ingot_with_copper_ingot", 1, NS + "red_alloy_ingot", REDSTONE, "1 #c:ingots/copper");
		row(table, "brass_ingot", 4, NS + "brass_ingot", "1 #c:ingots/tin", "3 #c:ingots/copper");
		row(table, "tinplate", 4, NS + "tinplate", "1 #c:ingots/tin", "2 " + IRON);
		row(table, "blue_alloy_ingot", 1, NS + "blue_alloy_ingot", "1 #c:ingots/silver", NIKOLITE);

		row(table, "iron_ingot_from_rail", 3, IRON, "8 minecraft:rail");
		row(table, "iron_ingot_from_bucket", 3, IRON, "1 minecraft:bucket");
		row(table, "iron_ingot_from_minecart", 5, IRON, "1 minecraft:minecart");
		row(table, "iron_ingot_from_iron_door", 2, IRON, "1 minecraft:iron_door");
		row(table, "iron_ingot_from_iron_bars", 3, IRON, "8 minecraft:iron_bars");
		row(table, "iron_ingot_from_iron_sword", 2, IRON, "1 minecraft:iron_sword");
		row(table, "iron_ingot_from_iron_pickaxe", 3, IRON, "1 minecraft:iron_pickaxe");
		row(table, "iron_ingot_from_iron_axe", 3, IRON, "1 minecraft:iron_axe");
		row(table, "iron_ingot_from_iron_shovel", 1, IRON, "1 minecraft:iron_shovel");
		row(table, "iron_ingot_from_iron_hoe", 2, IRON, "1 minecraft:iron_hoe");
		row(table, "iron_ingot_from_iron_helmet", 5, IRON, "1 minecraft:iron_helmet");
		row(table, "iron_ingot_from_iron_chestplate", 8, IRON, "1 minecraft:iron_chestplate");
		row(table, "iron_ingot_from_iron_leggings", 7, IRON, "1 minecraft:iron_leggings");
		row(table, "iron_ingot_from_iron_boots", 4, IRON, "1 minecraft:iron_boots");
		row(table, "gold_ingot_from_golden_sword", 2, GOLD, "1 minecraft:golden_sword");
		row(table, "gold_ingot_from_golden_pickaxe", 3, GOLD, "1 minecraft:golden_pickaxe");
		row(table, "gold_ingot_from_golden_axe", 3, GOLD, "1 minecraft:golden_axe");
		row(table, "gold_ingot_from_golden_shovel", 1, GOLD, "1 minecraft:golden_shovel");
		row(table, "gold_ingot_from_golden_hoe", 2, GOLD, "1 minecraft:golden_hoe");
		row(table, "gold_ingot_from_golden_helmet", 5, GOLD, "1 minecraft:golden_helmet");
		row(table, "gold_ingot_from_golden_chestplate", 8, GOLD, "1 minecraft:golden_chestplate");
		row(table, "gold_ingot_from_golden_leggings", 7, GOLD, "1 minecraft:golden_leggings");
		row(table, "gold_ingot_from_golden_boots", 4, GOLD, "1 minecraft:golden_boots");

		row(table, "gold_ingot_from_gold_nugget", 1, GOLD, "9 #c:nuggets/gold");
		row(table, "iron_ingot_from_iron_nugget", 1, IRON, "9 #c:nuggets/iron");
		row(table, "silver_ingot_from_silver_nugget", 1, NS + "silver_ingot", "9 #c:nuggets/silver");
		row(table, "copper_ingot_from_copper_nugget", 1, "minecraft:copper_ingot", "9 #c:nuggets/copper");
		row(table, "tin_ingot_from_tin_nugget", 1, NS + "tin_ingot", "9 #c:nuggets/tin");
		row(table, "copper_ingot_from_fine_copper_wire", 1, "minecraft:copper_ingot", "1 " + NS + "fine_copper_wire");
		row(table, "iron_ingot_from_fine_iron_wire", 1, IRON, "1 " + NS + "fine_iron_wire");

		row(table, "silicon_boule_from_coal", 1, NS + "silicon_boule", "8 minecraft:coal", "8 minecraft:sand");
		row(table, "silicon_boule_from_charcoal", 1, NS + "silicon_boule", "8 minecraft:charcoal", "8 minecraft:sand");
		row(table, "blue_doped_wafer", 1, NS + "blue_doped_wafer", "1 " + NS + "silicon_wafer", NIKOLITE);
		row(table, "red_doped_wafer", 1, NS + "red_doped_wafer", "1 " + NS + "silicon_wafer", REDSTONE);
		return table;
	}

	private static void row(Map<String, Row> table, String id, int count, String result, String... ingredients) {
		table.put(id, new Row(List.of(ingredients), count + " " + result));
	}

	@Test
	void theFolderHoldsExactlyThe39RecipesBesideTheWires() throws IOException {
		assertEquals(39, table().size());
		Map<String, Row> written = new TreeMap<>();
		try (Stream<Path> files = Files.list(RECIPES)) {
			// The wires melted back are in RedPowerWiresDataTest, which counts them too.
			for (Path file : files.filter(one -> !one.getFileName().toString().startsWith("wire_melt_")).toList()) {
				JsonObject recipe = read(file);
				assertEquals(NS + "alloy_smelting", recipe.get("type").getAsString(), file.toString());
				List<String> ingredients = recipe.getAsJsonArray("ingredients").asList().stream()
						.map(JsonElement::getAsJsonObject)
						.map(part -> count(part) + " " + part.get("ingredient").getAsString())
						.toList();
				JsonObject result = recipe.getAsJsonObject("result");
				written.put(file.getFileName().toString().replace(".json", ""),
						new Row(ingredients, count(result) + " " + result.get("id").getAsString()));
			}
		}
		assertEquals(table(), written);
	}

	/** The furnace makes the matching recipe with the lowest id, and iron goes before copper. */
	@Test
	void theIronRecipeOfTheRedAlloySortsBeforeTheCopperOne() {
		List<String> redAlloy = table().keySet().stream().filter(id -> id.startsWith("red_alloy_ingot")).sorted().toList();
		assertEquals(List.of("red_alloy_ingot_from_iron_ingot", "red_alloy_ingot_with_copper_ingot"), redAlloy);
	}

	/** Name, parent, icon and the item that earns it, of every advancement of the furnace. */
	static Stream<Arguments> advancements() {
		return Stream.of(
				Arguments.of("root", null, "alloy_furnace", "minecraft:bricks"),
				Arguments.of("alloy_furnace", "root", "alloy_furnace", NS + "alloy_furnace"),
				Arguments.of("red_alloy", "alloy_furnace", "red_alloy_ingot", NS + "red_alloy_ingot"),
				Arguments.of("blue_alloy", "alloy_furnace", "blue_alloy_ingot", NS + "blue_alloy_ingot"),
				Arguments.of("brass", "alloy_furnace", "brass_ingot", NS + "brass_ingot"));
	}

	@ParameterizedTest
	@MethodSource("advancements")
	void advancementHasItsParentIconItemAndNames(String name, String parent, String icon, String item) throws IOException {
		JsonObject advancement = read(ADVANCEMENTS.resolve(name + ".json"));
		assertEquals(parent == null ? null : NS + "redpower/" + parent,
				advancement.has("parent") ? advancement.get("parent").getAsString() : null, name);
		JsonObject display = advancement.getAsJsonObject("display");
		assertEquals(NS + icon, display.getAsJsonObject("icon").get("id").getAsString(), name);
		JsonObject criteria = advancement.getAsJsonObject("criteria");
		assertEquals(Set.of("has"), criteria.keySet(), name);
		JsonObject has = criteria.getAsJsonObject("has");
		assertEquals("minecraft:inventory_changed", has.get("trigger").getAsString(), name);
		assertEquals(item, has.getAsJsonObject("conditions").getAsJsonArray("items").get(0).getAsJsonObject().get("items").getAsString(), name);
		for (String part : List.of("title", "description")) {
			String key = "advancements.good-old-times.redpower." + name + "." + part;
			assertEquals(key, display.getAsJsonObject(part).get("translate").getAsString(), name);
			assertTrue(read(LANG.resolve("en_us.json")).has(key), key);
			assertTrue(read(LANG.resolve("pt_br.json")).has(key), key);
		}
	}

	/** A count left out is 1. */
	private static int count(JsonObject object) {
		return object.has("count") ? object.get("count").getAsInt() : 1;
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.exists(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
