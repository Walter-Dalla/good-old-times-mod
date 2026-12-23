package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the terraformer data written by {@code runDatagen}, the textures and the lang files as
 * plain files: the recipes of the terraformer and of the blueprints, its drop, block state and
 * models, and the names in both languages ({@code docs/modpack/industrialcraft-2-terraformador.md}).
 * No game class is loaded.
 */
class Ic2TerraformerDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");
	private static final String NS = "good-old-times:";
	private static final String TERRAFORMER = "terraformer";
	private static final String BLANK = "terraformer_blueprint";
	/** The programmed blueprints and what rings the blank one in each recipe (the mushroom one has its own). */
	private static final Map<String, String> RINGS = Map.of(
			"cultivation_blueprint", "minecraft:wheat_seeds",
			"desertification_blueprint", "minecraft:sand",
			"irrigation_blueprint", "minecraft:water_bucket",
			"chilling_blueprint", "minecraft:snowball",
			"flatification_blueprint", "minecraft:dirt");
	private static final List<String> PROGRAMMED = List.of("cultivation_blueprint", "irrigation_blueprint", "chilling_blueprint",
			"desertification_blueprint", "flatification_blueprint", "mushroom_blueprint");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String text(String key, String lang) throws IOException {
		JsonElement value = read(RESOURCES.resolve("lang/" + lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	private static Map<String, String> keys(JsonObject recipe) {
		JsonObject key = recipe.getAsJsonObject("key");
		return key.keySet().stream().collect(Collectors.toMap(k -> k, k -> key.get(k).getAsString()));
	}

	private static List<String> pattern(JsonObject recipe) {
		return recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList();
	}

	private static String result(JsonObject recipe) {
		JsonObject result = recipe.getAsJsonObject("result");
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, "count " + result.get("count"));
		return result.get("id").getAsString();
	}

	@Test
	void terraformerRecipeIsGlowstoneBlankBlueprintDirtAndAdvancedCasing() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + TERRAFORMER + ".json"));
		assertEquals(List.of("GTG", "DMD", "GDG"), pattern(recipe));
		assertEquals(Map.of(
				"G", "#c:dusts/glowstone",
				"T", NS + BLANK,
				"D", "minecraft:dirt",
				"M", NS + "advanced_machine_block"), keys(recipe));
		assertEquals(NS + TERRAFORMER, result(recipe));
	}

	@Test
	void blankBlueprintRecipeIsTwoCircuitsOverTwoRedstone() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + BLANK + ".json"));
		assertEquals(List.of(" C ", " A ", "R R"), pattern(recipe));
		assertEquals(Map.of("C", NS + "electronic_circuit", "A", NS + "advanced_circuit", "R", "#c:dusts/redstone"), keys(recipe));
		assertEquals(NS + BLANK, result(recipe));
	}

	@Test
	void fiveProgramsRingTheBlankBlueprintWithFourOfTheirIngredient() throws IOException {
		for (Map.Entry<String, String> ring : RINGS.entrySet()) {
			JsonObject recipe = read(DATA.resolve("recipe/" + ring.getKey() + ".json"));
			assertEquals(List.of(" S ", "S#S", " S "), pattern(recipe), ring.getKey());
			assertEquals(Map.of("#", NS + BLANK, "S", ring.getValue()), keys(recipe), ring.getKey());
			assertEquals(NS + ring.getKey(), result(recipe));
		}
	}

	@Test
	void mushroomProgramIsTheBlankBlueprintInBrownMushroomsAndMycelium() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/mushroom_blueprint.json"));
		assertEquals(List.of("mMm", "M#M", "mMm"), pattern(recipe));
		assertEquals(Map.of("#", NS + BLANK, "M", "minecraft:brown_mushroom", "m", "minecraft:mycelium"), keys(recipe));
		assertEquals(NS + "mushroom_blueprint", result(recipe));
	}

	@Test
	void everyProgramButTheMushroomOneWipesBackToBlank() throws IOException {
		for (String program : RINGS.keySet()) {
			JsonObject recipe = read(DATA.resolve("recipe/" + BLANK + "_from_" + program + ".json"));
			assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString(), program);
			assertEquals(List.of(NS + program),
					recipe.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsString).toList(), program);
			assertEquals(NS + BLANK, result(recipe));
		}
		assertFalse(Files.exists(DATA.resolve("recipe/" + BLANK + "_from_mushroom_blueprint.json")));
	}

	@Test
	void terraformerDropsAnAdvancedMachineCasing() throws IOException {
		JsonArray pools = read(DATA.resolve("loot_table/blocks/" + TERRAFORMER + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + "advanced_machine_block", entries.get(0).getAsJsonObject().get("name").getAsString());
	}

	@Test
	void terraformerHasIdleAndActiveModelsWithTheirTextures() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + TERRAFORMER + ".json")).getAsJsonObject("variants");
		assertEquals(2, variants.size(), "variants");
		assertEquals(NS + "block/" + TERRAFORMER, variants.getAsJsonObject("active=false").get("model").getAsString());
		assertEquals(NS + "block/" + TERRAFORMER + "_active", variants.getAsJsonObject("active=true").get("model").getAsString());
		for (String look : List.of("", "_active")) {
			JsonObject textures = read(ASSETS.resolve("models/block/" + TERRAFORMER + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "block/" + TERRAFORMER + "_side" + look, textures.get("side").getAsString(), look);
			assertEquals(NS + "block/" + TERRAFORMER + "_top" + look, textures.get("top").getAsString(), look);
			assertEquals(NS + "block/" + TERRAFORMER + "_bottom", textures.get("bottom").getAsString(), look);
			assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/block/" + TERRAFORMER + "_bottom.png")), "_bottom");
			for (String face : List.of("_side", "_top")) {
				assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/block/" + TERRAFORMER + face + look + ".png")), face + look);
			}
		}
		assertEquals(NS + "block/" + TERRAFORMER,
				read(ASSETS.resolve("items/" + TERRAFORMER + ".json")).getAsJsonObject("model").get("model").getAsString());
	}

	@Test
	void blueprintsAreFlatItemsWithTheirTextures() throws IOException {
		for (String blueprint : concat(BLANK, PROGRAMMED)) {
			assertEquals(NS + "item/" + blueprint,
					read(ASSETS.resolve("items/" + blueprint + ".json")).getAsJsonObject("model").get("model").getAsString(), blueprint);
			JsonObject model = read(ASSETS.resolve("models/item/" + blueprint + ".json"));
			assertEquals("minecraft:item/generated", model.get("parent").getAsString(), blueprint);
			assertEquals(NS + "item/" + blueprint, model.getAsJsonObject("textures").get("layer0").getAsString(), blueprint);
			assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/item/" + blueprint + ".png")), blueprint);
		}
	}

	@Test
	void namesInBothLanguages() throws IOException {
		assertEquals("Terraformer", text("block.good-old-times." + TERRAFORMER, "en_us"));
		assertEquals("Terraformador", text("block.good-old-times." + TERRAFORMER, "pt_br"));
		Map<String, List<String>> names = Map.of(
				BLANK, List.of("TFBP - Empty", "TFBP - Vazia"),
				"cultivation_blueprint", List.of("TFBP - Cultivation", "TFBP - Cultivo"),
				"irrigation_blueprint", List.of("TFBP - Irrigation", "TFBP - Irrigação"),
				"chilling_blueprint", List.of("TFBP - Chilling", "TFBP - Resfriamento"),
				"desertification_blueprint", List.of("TFBP - Desertification", "TFBP - Desertificação"),
				"flatification_blueprint", List.of("TFBP - Flatification", "TFBP - Nivelamento"),
				"mushroom_blueprint", List.of("TFBP - Mushroom", "TFBP - Cogumelos"));
		for (Map.Entry<String, List<String>> name : names.entrySet()) {
			String key = "item.good-old-times." + name.getKey();
			assertEquals(name.getValue().get(0), text(key, "en_us"), key);
			assertEquals(name.getValue().get(1), text(key, "pt_br"), key);
		}
	}

	private static List<String> concat(String first, List<String> rest) {
		return java.util.stream.Stream.concat(java.util.stream.Stream.of(first), rest.stream()).toList();
	}
}
