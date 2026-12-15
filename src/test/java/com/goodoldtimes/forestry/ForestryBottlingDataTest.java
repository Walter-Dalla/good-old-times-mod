package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the data of Forestry's rain tank and bottler written by {@code runDatagen} and the lang files as plain
 * JSON: the recipes, the models, the loot, the tool and the names. No game class is loaded.
 */
class ForestryBottlingDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** One shaped recipe as written: pattern rows, key symbol to ingredient, result and count. */
	private record Shaped(List<String> pattern, Map<String, String> key, String result, int count) {
	}

	private static Shaped shaped(String id) throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(pair -> key.put(pair.getKey(), pair.getValue().getAsString()));
		JsonObject result = json.getAsJsonObject("result");
		return new Shaped(json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), key,
				result.get("id").getAsString(), result.has("count") ? result.get("count").getAsInt() : 1);
	}

	/** Iron down both side columns, glass at the top and bottom centre, a sturdy machine in the middle. */
	@Test
	void rainTankRecipe() throws IOException {
		assertEquals(new Shaped(List.of("X#X", "XYX", "X#X"),
				new TreeMap<>(Map.of("#", "minecraft:glass", "X", "#c:ingots/iron", "Y", NS + "sturdy_machine")),
				NS + "rain_tank", 1), shaped("rain_tank"));
	}

	/** Empty cans in the corners, glass at the centre of each side, a sturdy machine in the middle. */
	@Test
	void bottlerRecipe() throws IOException {
		assertEquals(new Shaped(List.of("X#X", "#Y#", "X#X"),
				new TreeMap<>(Map.of("#", "minecraft:glass", "X", NS + "forestry_can", "Y", NS + "sturdy_machine")),
				NS + "bottler", 1), shaped("bottler"));
	}

	/**
	 * The block uses one model with no elements (its renderer draws the machine) for every facing;
	 * the item shows the bio generator's boxes with the machine's own sheets, which exist.
	 */
	@ParameterizedTest
	@ValueSource(strings = {"rain_tank", "bottler"})
	void machineModels(String id) throws IOException {
		JsonObject variants = ForestryDataTest.read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(1, variants.size());
		for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
			assertEquals(NS + "block/" + id + "_particle", variant.getValue().getAsJsonObject().get("model").getAsString());
		}
		JsonObject particle = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + "_particle.json"));
		assertEquals(NS + "block/" + id + "_base", particle.getAsJsonObject("textures").get("particle").getAsString());
		assertFalse(particle.has("elements"));

		JsonObject item = ForestryDataTest.read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString());
		JsonObject whole = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + ".json"));
		assertEquals(NS + "block/bio_generator", whole.get("parent").getAsString());
		Map<String, String> textures = new TreeMap<>();
		whole.getAsJsonObject("textures").entrySet().forEach(pair -> textures.put(pair.getKey(), pair.getValue().getAsString()));
		String sheet = NS + "block/" + id;
		assertEquals(Map.of("particle", sheet + "_base", "base", sheet + "_base", "resource", sheet + "_tank_resource_empty",
				"product", sheet + "_tank_product_empty"), textures);
		for (String texture : textures.values()) {
			Path file = TEXTURES.resolve(texture.substring(NS.length()) + ".png");
			assertTrue(Files.isRegularFile(file), file.toString());
		}
	}

	/** The machine drops itself, one item, and a pickaxe is its tool. */
	@ParameterizedTest
	@ValueSource(strings = {"rain_tank", "bottler"})
	void machineDropsItselfToAPickaxe(String id) throws IOException {
		JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + id, entries.get(0).getAsJsonObject().get("name").getAsString());
		JsonArray mineable = ForestryDataTest.read(Path.of("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json"))
				.getAsJsonArray("values");
		assertEquals(1, mineable.asList().stream().filter(value -> value.getAsString().equals(NS + id)).count());
	}

	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.rain_tank", "Rain Tank", "Tanque de Chuva"),
				Arguments.of("container.good-old-times.rain_tank", "Rain Tank", "Tanque de Chuva"),
				Arguments.of("block.good-old-times.bottler", "Bottler", "Engarrafadora"),
				Arguments.of("container.good-old-times.bottler", "Bottler", "Engarrafadora"),
				Arguments.of("error.good-old-times.forestry.invalid_biome", "It never rains in this biome", "Nunca chove neste bioma"),
				Arguments.of("error.good-old-times.forestry.no_sky", "No open sky above", "Sem céu aberto acima"),
				Arguments.of("error.good-old-times.forestry.not_raining", "It is not raining", "Não está chovendo"),
				Arguments.of("error.good-old-times.forestry.not_gloomy", "Too bright here", "Claro demais aqui"),
				Arguments.of("error.good-old-times.forestry.no_recipe", "Nothing to moisten", "Nada para umedecer"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		assertEquals(english, ForestryDataTest.read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(portuguese, ForestryDataTest.read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}
}
