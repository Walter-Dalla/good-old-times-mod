package com.goodoldtimes.ic2;

import static com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.shaped;
import static com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.shapeless;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.Crafting;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the brewing data written by {@code runDatagen} and the lang files as plain JSON: the
 * barrel's models (plain and tapped on each side), the mugs' and coffee items' models, every
 * recipe of the table of {@code docs/modpack/industrialcraft-2-bebidas.md} whole, and the names in
 * both languages. No game class is loaded.
 */
class Ic2BrewingDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path RECIPES = Ic2MaterialCraftingDataTest.RECIPES;
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";
	private static final List<String> COFFEES = List.of("cold_coffee_mug", "dark_coffee_mug", "coffee_mug");

	static Stream<Crafting> table() {
		return Stream.of(
				shaped("booze_barrel", "booze_barrel", 1, "P/W/P", "P", "#minecraft:planks", "W", "rubber_wood"),
				shapeless("booze_barrel_emptied", "booze_barrel", 1, "booze_barrel"),
				shaped("empty_mug", "empty_mug", 1, "SS /SSS/SS ", "S", "minecraft:stone"),
				shapeless("empty_mug_from_booze_mug", "empty_mug", 1, "booze_mug"),
				shapeless("coffee_powder", "coffee_powder", 1, "coffee_beans"),
				shapeless("cold_coffee_mug", "cold_coffee_mug", 1, "empty_mug", "coffee_powder", "water_cell"),
				shapeless("cold_coffee_mug_from_water_bucket", "cold_coffee_mug", 1, "empty_mug", "coffee_powder", "minecraft:water_bucket"),
				shapeless("coffee_mug", "coffee_mug", 1, "dark_coffee_mug", "minecraft:sugar", "minecraft:milk_bucket"));
	}

	@ParameterizedTest
	@MethodSource("table")
	void craftingRecipeMatchesTheTable(Crafting expected) throws IOException {
		Ic2MaterialCraftingDataTest.assertWritten(expected);
	}

	@Test
	void noOtherCraftingRecipeMakesABrewingItem() throws IOException {
		Set<String> results = new TreeSet<>();
		for (String id : List.of("booze_barrel", "empty_mug", "booze_mug", "coffee_powder", "cold_coffee_mug", "dark_coffee_mug", "coffee_mug")) {
			results.add(NS + id);
		}
		Set<String> expected = new TreeSet<>();
		table().forEach(recipe -> expected.add(recipe.file()));
		assertEquals(expected, Ic2MaterialCraftingDataTest.craftingRecipesMaking(results));
	}

	@Test
	void everyCoffeeSmeltsIntoDarkCoffee() throws IOException {
		for (String coffee : COFFEES) {
			JsonObject recipe = Ic2MaterialCraftingDataTest.read(RECIPES.resolve("dark_coffee_mug_from_" + coffee + ".json"));
			assertEquals("minecraft:smelting", recipe.get("type").getAsString(), coffee);
			assertEquals(NS + coffee, recipe.get("ingredient").getAsString(), coffee);
			assertEquals(200, recipe.get("cookingtime").getAsInt(), coffee);
			assertFalse(recipe.has("experience") && recipe.get("experience").getAsFloat() != 0.0F, coffee + " gives experience");
			JsonObject result = recipe.getAsJsonObject("result");
			assertEquals(NS + "dark_coffee_mug", result.get("id").getAsString(), coffee);
			assertFalse(result.has("count"), coffee + " count");
		}
	}

	@Test
	void maceratorMakesThreePowderFromABean() throws IOException {
		JsonObject recipe = Ic2MaterialCraftingDataTest.read(RECIPES.resolve("macerating/coffee_beans.json"));
		assertEquals(NS + "macerating", recipe.get("type").getAsString());
		assertEquals(NS + "coffee_beans", recipe.get("ingredient").getAsString());
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + "coffee_powder", result.get("id").getAsString());
		assertEquals(3, result.get("count").getAsInt());
	}

	@Test
	void barrelShowsTheTreetapOnItsFace() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/booze_barrel.json")).getAsJsonObject("variants");
		Map<String, Integer> turns = new LinkedHashMap<>();
		turns.put("north", 0);
		turns.put("east", 90);
		turns.put("south", 180);
		turns.put("west", 270);
		assertEquals(5, variants.size());
		JsonObject none = variants.getAsJsonObject("treetap=none");
		assertEquals(NS + "block/booze_barrel", none.get("model").getAsString());
		assertFalse(none.has("y"));
		for (Map.Entry<String, Integer> turn : turns.entrySet()) {
			JsonObject variant = variants.getAsJsonObject("treetap=" + turn.getKey());
			assertEquals(NS + "block/booze_barrel_tapped", variant.get("model").getAsString(), turn.getKey());
			int y = variant.has("y") ? variant.get("y").getAsInt() : 0;
			assertEquals(turn.getValue(), y, turn.getKey());
		}
		JsonObject plain = read(ASSETS.resolve("models/block/booze_barrel.json"));
		assertEquals("minecraft:block/cube_column", plain.get("parent").getAsString());
		assertEquals(NS + "block/booze_barrel_top", plain.getAsJsonObject("textures").get("end").getAsString());
		assertEquals(NS + "block/booze_barrel_side", plain.getAsJsonObject("textures").get("side").getAsString());
		JsonObject tapped = read(ASSETS.resolve("models/block/booze_barrel_tapped.json")).getAsJsonObject("textures");
		assertEquals(NS + "block/booze_barrel_tapped", tapped.get("north").getAsString());
		for (String face : List.of("south", "east", "west")) {
			assertEquals(NS + "block/booze_barrel_side", tapped.get(face).getAsString(), face);
		}
		for (String face : List.of("up", "down")) {
			assertEquals(NS + "block/booze_barrel_top", tapped.get(face).getAsString(), face);
		}
	}

	@Test
	void flatItemsUseTheirOwnTexture() throws IOException {
		for (String item : List.of("booze_barrel", "empty_mug", "coffee_powder", "cold_coffee_mug", "dark_coffee_mug", "coffee_mug")) {
			assertEquals(NS + "item/" + item,
					read(ASSETS.resolve("items/" + item + ".json")).getAsJsonObject("model").get("model").getAsString(), item);
			JsonObject model = read(ASSETS.resolve("models/item/" + item + ".json"));
			assertEquals("minecraft:item/generated", model.get("parent").getAsString(), item);
			assertEquals(NS + "item/" + item, model.getAsJsonObject("textures").get("layer0").getAsString(), item);
		}
	}

	@Test
	void boozeMugLooksFollowTheDrink() throws IOException {
		JsonObject model = read(ASSETS.resolve("items/booze_mug.json")).getAsJsonObject("model");
		assertEquals("minecraft:select", model.get("type").getAsString());
		assertEquals("minecraft:custom_model_data", model.get("property").getAsString());
		assertEquals(NS + "item/booze_mug_brew", model.getAsJsonObject("fallback").get("model").getAsString());
		List<String> looks = List.of("brew", "youngster", "beer", "ale", "dragonblood", "black_stuff", "rum");
		JsonArray cases = model.getAsJsonArray("cases");
		assertEquals(looks.size(), cases.size());
		for (int i = 0; i < looks.size(); i++) {
			JsonObject entry = cases.get(i).getAsJsonObject();
			String look = looks.get(i);
			assertEquals(look, entry.get("when").getAsString());
			assertEquals(NS + "item/booze_mug_" + look, entry.getAsJsonObject("model").get("model").getAsString(), look);
			assertEquals(NS + "item/booze_mug_" + look, read(ASSETS.resolve("models/item/booze_mug_" + look + ".json"))
					.getAsJsonObject("textures").get("layer0").getAsString(), look);
		}
	}

	@Test
	void namesInBothLanguages() throws IOException {
		Map<String, List<String>> names = new LinkedHashMap<>();
		names.put("block.good-old-times.booze_barrel", List.of("Booze Barrel", "Barril de bebida"));
		names.put("item.good-old-times.booze_barrel", List.of("Empty Booze Barrel", "Barril de bebida vazio"));
		names.put("item.good-old-times.booze_barrel.filled", List.of("%sL Booze Barrel", "Barril de bebida (%s L)"));
		names.put("item.good-old-times.empty_mug", List.of("Stone Mug", "Caneca de pedra"));
		names.put("item.good-old-times.booze_mug", List.of("Booze Mug", "Caneca de bebida"));
		names.put("item.good-old-times.coffee_powder", List.of("Coffee Powder", "Pó de café"));
		names.put("item.good-old-times.cold_coffee_mug", List.of("Cold Coffee", "Café frio"));
		names.put("item.good-old-times.dark_coffee_mug", List.of("Dark Coffee", "Café escuro"));
		names.put("item.good-old-times.coffee_mug", List.of("Coffee", "Café"));
		JsonObject english = read(LANG.resolve("en_us.json"));
		JsonObject portuguese = read(LANG.resolve("pt_br.json"));
		for (Map.Entry<String, List<String>> name : names.entrySet()) {
			assertEquals(name.getValue().get(0), text(english, name.getKey()), name.getKey());
			assertEquals(name.getValue().get(1), text(portuguese, name.getKey()), name.getKey());
		}
	}

	private static String text(JsonObject lang, String key) {
		JsonElement value = lang.get(key);
		assertNotNull(value, "missing " + key);
		return value.getAsString();
	}

	private static JsonObject read(Path file) throws IOException {
		return Ic2MaterialCraftingDataTest.read(file);
	}
}
