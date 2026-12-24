package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the data of Forestry's engines written by {@code runDatagen} and the lang files as plain
 * JSON: the recipes, the models, the loot and the names. No game class is loaded.
 */
class ForestryEnergyDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** One shaped recipe as written: pattern rows, key symbol to ingredient, result and count. */
	private record Shaped(List<String> pattern, Map<String, String> key, String result, int count) {
	}

	/** An engine: three of {@code metal} on top, glass in the middle, a piston between two {@code gear}s. */
	private static Shaped engine(String id, String metal, String gear) {
		Map<String, String> key = new TreeMap<>(Map.of("#", metal, "X", "minecraft:glass", "Y", NS + gear, "V", "minecraft:piston"));
		return new Shaped(List.of("###", " X ", "YVY"), key, NS + id, 1);
	}

	@Test
	void engineRecipes() throws IOException {
		Map<String, Shaped> expected = Map.of(
				"biogas_engine", engine("biogas_engine", "#c:ingots/bronze", "bronze_gear"),
				"peat_fired_engine", engine("peat_fired_engine", "#c:ingots/copper", "copper_gear"),
				"electrical_engine", engine("electrical_engine", "#c:ingots/tin", "tin_gear"));
		for (Map.Entry<String, Shaped> entry : expected.entrySet()) {
			JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/" + entry.getKey() + ".json"));
			assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), entry.getKey());
			Map<String, String> key = new TreeMap<>();
			json.getAsJsonObject("key").entrySet().forEach(pair -> key.put(pair.getKey(), pair.getValue().getAsString()));
			JsonObject result = json.getAsJsonObject("result");
			Shaped written = new Shaped(json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), key,
					result.get("id").getAsString(), result.has("count") ? result.get("count").getAsInt() : 1);
			assertEquals(entry.getValue(), written, entry.getKey());
		}
	}

	/**
	 * The block shows its boiler from its own sheet, turned by its facing; the item shows the whole
	 * engine (boiler, piston, three bellows slices, cool trunk).
	 */
	@ParameterizedTest
	@ValueSource(strings = {"peat_fired_engine", "biogas_engine", "electrical_engine"})
	void engineModels(String id) throws IOException {
		JsonObject variants = ForestryDataTest.read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(6, variants.size(), id + " facings");
		for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
			assertEquals(NS + "block/" + id + "_base", variant.getValue().getAsJsonObject().get("model").getAsString(), variant.getKey());
		}
		JsonObject base = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + "_base.json"));
		assertEquals(NS + "block/" + id + "_base", base.getAsJsonObject("textures").get("base").getAsString());
		assertEquals(1, base.getAsJsonArray("elements").size(), id + " boiler only");
		JsonObject item = ForestryDataTest.read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString());
		JsonObject whole = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + ".json"));
		JsonObject textures = whole.getAsJsonObject("textures");
		assertEquals(NS + "block/forestry_engine_trunk_low", textures.get("trunk").getAsString());
		assertEquals(NS + "block/" + id + "_piston", textures.get("piston").getAsString());
		assertEquals(NS + "block/" + id + "_extension", textures.get("extension").getAsString());
		assertEquals(6, whole.getAsJsonArray("elements").size(), id + " boiler, piston, three bellows slices and trunk");
	}

	/** Each engine drops itself, one item, unless blown up. */
	@ParameterizedTest
	@ValueSource(strings = {"peat_fired_engine", "biogas_engine", "electrical_engine"})
	void engineDropsItself(String id) throws IOException {
		JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + id, entries.get(0).getAsJsonObject().get("name").getAsString());
	}

	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.peat_fired_engine", "Peat-Fired Engine", "Motor a Turfa"),
				Arguments.of("block.good-old-times.biogas_engine", "Biogas Engine", "Motor a Biogás"),
				Arguments.of("block.good-old-times.electrical_engine", "Electrical Engine", "Motor Elétrico"),
				Arguments.of("container.good-old-times.peat_fired_engine", "Peat-Fired Engine", "Motor a Turfa"),
				Arguments.of("container.good-old-times.biogas_engine", "Biogas Engine", "Motor a Biogás"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		assertEquals(english, ForestryDataTest.read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(portuguese, ForestryDataTest.read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}
}
