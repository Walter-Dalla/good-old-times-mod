package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower plants written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerPlantsDataTest {
	private static final Path GENERATED = Path.of("src/main/generated");
	private static final Path DATA = GENERATED.resolve("data/good-old-times");
	private static final Path ASSETS = GENERATED.resolve("assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";
	private static final String INDIGO = NS + "indigo_dye";

	/** Recipe id, its ingredients in order, result, count. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("indigo_dye", List.of(NS + "indigo_flower"), INDIGO, 2),
				Arguments.of("blue_wool_from_indigo_dye", List.of(INDIGO, "#minecraft:wool"), "minecraft:blue_wool", 1),
				Arguments.of("light_blue_dye_from_indigo_dye", List.of(INDIGO, "minecraft:white_dye"), "minecraft:light_blue_dye", 2),
				Arguments.of("cyan_dye_from_indigo_dye", List.of(INDIGO, "minecraft:green_dye"), "minecraft:cyan_dye", 2),
				Arguments.of("purple_dye_from_indigo_dye", List.of(INDIGO, "minecraft:red_dye"), "minecraft:purple_dye", 2),
				Arguments.of("magenta_dye_from_indigo_dye_and_pink", List.of(INDIGO, "minecraft:red_dye", "minecraft:pink_dye"),
						"minecraft:magenta_dye", 3),
				Arguments.of("magenta_dye_from_indigo_dye_and_white",
						List.of(INDIGO, "minecraft:red_dye", "minecraft:red_dye", "minecraft:white_dye"), "minecraft:magenta_dye", 4));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeTakesItsIngredientsInAnyShape(String id, List<String> ingredients, String result, int count) throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString(), id);
		assertEquals(ingredients, strings(recipe.getAsJsonArray("ingredients")), id);
		JsonObject made = recipe.getAsJsonObject("result");
		assertEquals(result, made.get("id").getAsString(), id);
		assertEquals(count, made.has("count") ? made.get("count").getAsInt() : 1, id);
	}

	/** Tag file under {@code data}, the id it must list. */
	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("minecraft/tags/block/small_flowers.json", NS + "indigo_flower"),
				Arguments.of("minecraft/tags/item/small_flowers.json", NS + "indigo_flower"),
				Arguments.of("minecraft/tags/item/sheep_wool_dyes.json", INDIGO),
				Arguments.of("c/tags/item/dyes/blue.json", INDIGO),
				Arguments.of("c/tags/item/dyes.json", INDIGO));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagListsThePlantOrItsDye(String file, String id) throws IOException {
		List<String> values = strings(read(GENERATED.resolve("data").resolve(file)).getAsJsonArray("values"));
		assertTrue(values.contains(id), file + " " + values);
	}

	@Test
	void indigoFlowerIsACrossOfItsTexture() throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/indigo_flower.json"));
		assertEquals("minecraft:block/cross", model.get("parent").getAsString());
		assertEquals(NS + "block/indigo_flower", model.getAsJsonObject("textures").get("cross").getAsString());
		assertEquals(NS + "block/indigo_flower",
				read(ASSETS.resolve("models/item/indigo_flower.json")).getAsJsonObject("textures").get("layer0").getAsString());
	}

	@Test
	void eachAgeOfFlaxHasTheCropModelOfItsTexture() throws IOException {
		List<String> looks = List.of("flax_stage0", "flax_stage1", "flax_stage2", "flax_stage3", "flax_bottom", "flax_top");
		JsonObject variants = read(ASSETS.resolve("blockstates/flax.json")).getAsJsonObject("variants");
		assertEquals(looks.size(), variants.size());
		for (int age = 0; age < looks.size(); age++) {
			String path = NS + "block/" + looks.get(age);
			assertEquals(path, variants.getAsJsonObject("age=" + age).get("model").getAsString(), "age " + age);
			JsonObject model = read(ASSETS.resolve("models/block/" + looks.get(age) + ".json"));
			assertEquals("minecraft:block/crop", model.get("parent").getAsString(), path);
			assertEquals(path, model.getAsJsonObject("textures").get("crop").getAsString(), path);
		}
	}

	@Test
	void indigoFlowerFeaturePlacesTheFlower() throws IOException {
		JsonObject feature = read(DATA.resolve("worldgen/feature/indigo_flower.json"));
		assertEquals("minecraft:simple_block", feature.get("type").getAsString());
		assertEquals(NS + "indigo_flower", feature.getAsJsonObject("to_place").get("id").getAsString());
	}

	/** Added to the game's own list, which stays. */
	@Test
	void boneMealOnGrassMayPlantTheIndigoFlower() throws IOException {
		JsonObject tag = read(GENERATED.resolve("data/minecraft/tags/worldgen/feature/can_spawn_from_bone_meal.json"));
		assertEquals(List.of(NS + "indigo_flower"), strings(tag.getAsJsonArray("values")));
		assertTrue(!tag.has("replace") || !tag.get("replace").getAsBoolean(), "replaces the game's list");
	}

	/** Placed feature id, how many patches a chunk tries. */
	static Stream<Arguments> patches() {
		return Stream.of(Arguments.of("indigo_flower_plains", 4), Arguments.of("indigo_flower_woods", 1));
	}

	@ParameterizedTest
	@MethodSource("patches")
	void patchesStartAtAnyHeightUpTo127AndTry64Places(String id, int count) throws IOException {
		JsonObject placed = read(DATA.resolve("worldgen/placed_feature/" + id + ".json"));
		assertEquals(NS + "indigo_flower", placed.get("feature").getAsString(), id);
		List<JsonObject> steps = placed.getAsJsonArray("placement").asList().stream().map(JsonElement::getAsJsonObject).toList();
		assertEquals(List.of("minecraft:count", "minecraft:in_square", "minecraft:height_range", "minecraft:biome", "minecraft:count",
				"minecraft:offset", "minecraft:block_predicate_filter"), steps.stream().map(step -> step.get("type").getAsString()).toList(), id);
		assertEquals(count, steps.get(0).get("count").getAsInt(), id);
		JsonObject height = steps.get(2).getAsJsonObject("height");
		assertEquals("minecraft:uniform", height.get("type").getAsString(), id);
		assertEquals(0, height.getAsJsonObject("min_inclusive").get("absolute").getAsInt(), id);
		assertEquals(127, height.getAsJsonObject("max_inclusive").get("absolute").getAsInt(), id);
		assertEquals(64, steps.get(4).get("count").getAsInt(), id);
		assertSpread(7, steps.get(5).getAsJsonObject("x"));
		assertSpread(3, steps.get(5).getAsJsonObject("y"));
		assertSpread(7, steps.get(5).getAsJsonObject("z"));
	}

	/** Up to {@code reach} blocks each way, denser near the middle. */
	private static void assertSpread(int reach, JsonObject offset) {
		assertEquals("minecraft:trapezoid", offset.get("type").getAsString());
		assertEquals(-reach, offset.get("min").getAsInt());
		assertEquals(reach, offset.get("max").getAsInt());
		assertEquals(0, offset.get("plateau").getAsInt());
	}

	/** Biome modifier id, the placed feature it adds, its biomes. */
	static Stream<Arguments> modifiers() {
		return Stream.of(
				Arguments.of("add_indigo_flower_plains", "indigo_flower_plains", List.of("minecraft:plains")),
				Arguments.of("add_indigo_flower_woods", "indigo_flower_woods", List.of("minecraft:forest", "minecraft:jungle")));
	}

	@ParameterizedTest
	@MethodSource("modifiers")
	void modifierAddsThePatchesToItsBiomes(String id, String placed, List<String> biomes) throws IOException {
		JsonObject modifier = read(DATA.resolve("fabric/biome_modifier/" + id + ".json"));
		assertEquals("fabric:add_features", modifier.get("type").getAsString(), id);
		assertEquals(NS + placed, modifier.get("features").getAsString(), id);
		assertEquals("vegetal_decoration", modifier.get("step").getAsString(), id);
		JsonElement written = modifier.get("biomes");
		assertEquals(biomes, written.isJsonArray() ? strings(written.getAsJsonArray()) : List.of(written.getAsString()), id);
	}

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.indigo_flower", "Indigo Flower", "Flor Índigo"),
				Arguments.of("item.good-old-times.indigo_dye", "Indigo Dye", "Corante Índigo"),
				Arguments.of("block.good-old-times.flax", "Flax", "Linho"),
				Arguments.of("item.good-old-times.flax_seeds", "Flax Seeds", "Sementes de Linho"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	private static List<String> strings(JsonArray values) {
		return values.asList().stream().map(JsonElement::getAsString).toList();
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
