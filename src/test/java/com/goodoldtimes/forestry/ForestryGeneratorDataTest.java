package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the data of Forestry's bio generator written by {@code runDatagen} and the lang files as
 * plain JSON: the recipe, the models, the loot and the names. No game class is loaded.
 */
class ForestryGeneratorDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** One shaped recipe as written: pattern rows, key symbol to ingredient, result and count. */
	private record Shaped(List<String> pattern, Map<String, String> key, String result, int count) {
	}

	/** Gold down both side columns, glass at the top and bottom centre, a sturdy machine in the middle. */
	@Test
	void generatorRecipe() throws IOException {
		Shaped expected = new Shaped(List.of("X#X", "XYX", "X#X"),
				new TreeMap<>(Map.of("#", "minecraft:glass", "X", "minecraft:gold_ingot", "Y", NS + "sturdy_machine")),
				NS + "bio_generator", 1);
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/bio_generator.json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(pair -> key.put(pair.getKey(), pair.getValue().getAsString()));
		JsonObject result = json.getAsJsonObject("result");
		Shaped written = new Shaped(json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), key,
				result.get("id").getAsString(), result.has("count") ? result.get("count").getAsInt() : 1);
		assertEquals(expected, written);
	}

	/**
	 * The block uses one model with no elements (its renderer draws the machine) for every facing;
	 * the item shows the upright machine: two plates and two empty tanks.
	 */
	@Test
	void generatorModels() throws IOException {
		JsonObject variants = ForestryDataTest.read(ASSETS.resolve("blockstates/bio_generator.json")).getAsJsonObject("variants");
		assertEquals(1, variants.size());
		for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
			assertEquals(NS + "block/bio_generator_particle", variant.getValue().getAsJsonObject().get("model").getAsString());
		}
		JsonObject particle = ForestryDataTest.read(ASSETS.resolve("models/block/bio_generator_particle.json"));
		assertEquals(NS + "block/bio_generator_base", particle.getAsJsonObject("textures").get("particle").getAsString());
		assertFalse(particle.has("elements"));

		JsonObject item = ForestryDataTest.read(ASSETS.resolve("items/bio_generator.json")).getAsJsonObject("model");
		assertEquals(NS + "block/bio_generator", item.get("model").getAsString());
		JsonObject whole = ForestryDataTest.read(ASSETS.resolve("models/block/bio_generator.json"));
		JsonObject textures = whole.getAsJsonObject("textures");
		assertEquals(NS + "block/bio_generator_base", textures.get("base").getAsString());
		assertEquals(NS + "block/bio_generator_tank_empty", textures.get("resource").getAsString());
		assertEquals(NS + "block/bio_generator_tank_product_empty", textures.get("product").getAsString());
		assertEquals(4, whole.getAsJsonArray("elements").size(), "two plates and two tanks");
	}

	/** The generator drops itself, one item. */
	@Test
	void generatorDropsItself() throws IOException {
		JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/bio_generator.json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + "bio_generator", entries.get(0).getAsJsonObject().get("name").getAsString());
	}

	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.bio_generator", "Bio Generator", "Gerador Biológico"),
				Arguments.of("container.good-old-times.bio_generator", "Bio Generator", "Gerador Biológico"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		assertEquals(english, ForestryDataTest.read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(portuguese, ForestryDataTest.read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}
}
