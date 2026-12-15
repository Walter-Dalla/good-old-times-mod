package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower paint written by {@code runDatagen} and the lang files as plain files.
 * No game class is loaded.
 */
class RedPowerPaintDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final String NS = "good-old-times:";

	@Test
	void theDrawplateDrawsCopperAndIronIntoOneWire() throws IOException {
		assertShapeless("fine_copper_wire", NS + "fine_copper_wire", 1, "#c:ingots/copper", NS + "diamond_drawplate");
		assertShapeless("fine_iron_wire", NS + "fine_iron_wire", 1, "minecraft:iron_ingot", NS + "diamond_drawplate");
	}

	@Test
	void theWoolCardTurnsAnyWoolIntoFourString() throws IOException {
		assertShapeless("string_from_wool", "minecraft:string", 4, NS + "wool_card", "#minecraft:wool");
	}

	@Test
	void theWoolCardIsAColumnOfWirePlanksAndStick() throws IOException {
		assertShaped("wool_card", List.of("W", "P", "S"),
				Map.of("W", NS + "fine_iron_wire", "P", "#minecraft:planks", "S", "minecraft:stick"));
	}

	/** Its recipe takes microblocks, which are not here yet. */
	@Test
	void theDrawplateHasNoRecipe() {
		assertFalse(Files.exists(RECIPES.resolve("diamond_drawplate.json")));
	}

	@ParameterizedTest
	@CsvSource({"diamond_drawplate, Diamond Drawplate, Trefila de Diamante", "wool_card, Wool Card, Carda de Lã"})
	void bothLanguagesHaveTheName(String id, String english, String portuguese) throws IOException {
		assertNames(id, english, portuguese);
	}

	@Test
	void theEmptyCanIsSevenTinplate() throws IOException {
		assertShaped("paint_can", List.of("T T", "T T", "TTT"), Map.of("T", NS + "tinplate"));
	}

	@Test
	void theDryBrushIsWoolOverAStickOnTheDiagonal() throws IOException {
		assertShaped("paint_brush", List.of("W ", " S"), Map.of("W", "#minecraft:wool", "S", "minecraft:stick"));
	}

	@Test
	void cansAndBrushesAreSeventeenRecipesEachAndThirtyFourItemModels() throws IOException {
		assertEquals(17, filesEndingIn(RECIPES, "paint_can.json"));
		assertEquals(17, filesEndingIn(RECIPES, "paint_brush.json"));
		assertEquals(17, filesEndingIn(ASSETS.resolve("items"), "paint_can.json"));
		assertEquals(17, filesEndingIn(ASSETS.resolve("items"), "paint_brush.json"));
	}

	/** Colour, English adjective, Portuguese feminine adjective. */
	@ParameterizedTest
	@CsvSource({"white, White, Branca", "orange, Orange, Laranja", "magenta, Magenta, Magenta", "light_blue, Light Blue, Azul-Clara",
			"yellow, Yellow, Amarela", "lime, Lime, Verde-Limão", "pink, Pink, Rosa", "gray, Gray, Cinza",
			"light_gray, Light Gray, Cinza-Clara", "cyan, Cyan, Ciano", "purple, Purple, Roxa", "blue, Blue, Azul",
			"brown, Brown, Marrom", "green, Green, Verde", "red, Red, Vermelha", "black, Black, Preta"})
	void everyColourHasItsCanAndBrush(String colour, String english, String portuguese) throws IOException {
		assertShapeless(colour + "_paint_can", NS + colour + "_paint_can", 1, NS + "paint_can", "#c:dyes/" + colour,
				NS + "flax_seeds", NS + "flax_seeds");
		assertShapeless(colour + "_paint_brush", NS + colour + "_paint_brush", 1, NS + colour + "_paint_can", NS + "paint_brush");
		assertNames(colour + "_paint_can", english + " Paint", "Tinta " + portuguese);
		assertNames(colour + "_paint_brush", english + " Paint Brush", "Pincel com Tinta " + portuguese);
		assertModel(colour + "_paint_can", "minecraft:item/generated");
		assertModel(colour + "_paint_brush", "minecraft:item/generated");
	}

	@ParameterizedTest
	@CsvSource({"paint_can, Paint Can, Lata de Tinta", "paint_brush, Paint Brush, Pincel"})
	void theEmptyCanAndTheDryBrushHaveNameAndModel(String id, String english, String portuguese) throws IOException {
		assertNames(id, english, portuguese);
		assertModel(id, "minecraft:item/generated");
	}

	@ParameterizedTest
	@ValueSource(strings = {"diamond_drawplate", "wool_card"})
	void toolsAreHeldLikeTools(String id) throws IOException {
		assertModel(id, "minecraft:item/handheld");
	}

	private static long filesEndingIn(Path folder, String end) throws IOException {
		try (Stream<Path> files = Files.list(folder)) {
			return files.filter(file -> file.getFileName().toString().endsWith(end)).count();
		}
	}

	private static void assertNames(String id, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get("item.good-old-times." + id).getAsString(), id);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get("item.good-old-times." + id).getAsString(), id);
	}

	private static void assertModel(String id, String parent) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals(parent, model.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString(), id);
		assertEquals(NS + "item/" + id,
				read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	private static void assertShapeless(String file, String result, int count, String... ingredients) throws IOException {
		JsonObject recipe = read(RECIPES.resolve(file + ".json"));
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString(), file);
		assertEquals(List.of(ingredients), strings(recipe.getAsJsonArray("ingredients")), file);
		assertResult(recipe, result, count, file);
	}

	/** A shaped recipe that makes one of the item its file is named after. */
	private static void assertShaped(String id, List<String> pattern, Map<String, String> key) throws IOException {
		JsonObject recipe = read(RECIPES.resolve(id + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), id);
		assertEquals(pattern, strings(recipe.getAsJsonArray("pattern")), id);
		assertEquals(key.keySet(), recipe.getAsJsonObject("key").keySet(), id);
		for (Map.Entry<String, String> entry : key.entrySet()) {
			assertEquals(entry.getValue(), recipe.getAsJsonObject("key").get(entry.getKey()).getAsString(), id);
		}
		assertResult(recipe, NS + id, 1, id);
	}

	private static void assertResult(JsonObject recipe, String id, int count, String file) {
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(id, result.get("id").getAsString(), file);
		assertEquals(count, result.has("count") ? result.get("count").getAsInt() : 1, file);
	}

	private static List<String> strings(Iterable<JsonElement> array) {
		List<String> strings = new ArrayList<>();
		array.forEach(element -> strings.add(element.getAsString()));
		return strings;
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
