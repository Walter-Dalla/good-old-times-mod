package com.goodoldtimes.compactsolars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
 * Reads the Compact Solars data written by {@code runDatagen} and the lang files as plain files:
 * models, loot, mining tag and names. No game class is loaded.
 */
class CompactSolarsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> arrays() {
		return Stream.of(
				Arguments.of("lv_solar_array", "Low Voltage Solar Array", "Painel Solar Compacto de Baixa Tensão"),
				Arguments.of("mv_solar_array", "Medium Voltage Solar Array", "Painel Solar Compacto de Média Tensão"),
				Arguments.of("hv_solar_array", "High Voltage Solar Array", "Painel Solar Compacto de Alta Tensão"));
	}

	static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	/** A cube with the array's own top, bottom and side; one plain block state; the item shows the cube. */
	@ParameterizedTest
	@MethodSource("arrays")
	void modelsNameTheThreeTextures(String id, String english, String portuguese) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/" + id + ".json"));
		assertEquals("minecraft:block/cube_bottom_top", model.get("parent").getAsString(), id);
		JsonObject textures = model.getAsJsonObject("textures");
		assertEquals(NS + "block/" + id + "_top", textures.get("top").getAsString(), id);
		assertEquals(NS + "block/" + id + "_bottom", textures.get("bottom").getAsString(), id);
		assertEquals(NS + "block/" + id + "_side", textures.get("side").getAsString(), id);
		JsonObject variants = read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(1, variants.size(), id);
		assertEquals(NS + "block/" + id, variants.getAsJsonObject("").get("model").getAsString(), id);
		JsonObject item = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString(), id);
	}

	@ParameterizedTest
	@MethodSource("arrays")
	void lootTableDropsTheBlockItself(String id, String english, String portuguese) throws IOException {
		JsonObject json = read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json"));
		assertEquals("minecraft:block", json.get("type").getAsString());
		JsonArray pools = json.getAsJsonArray("pools");
		assertEquals(1, pools.size(), id);
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size(), id);
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("minecraft:item", entry.get("type").getAsString(), id);
		assertEquals(NS + id, entry.get("name").getAsString(), id);
		assertFalse(entry.has("functions"), "the drop is one plain item");
	}

	@ParameterizedTest
	@MethodSource("arrays")
	void blockHasNames(String id, String english, String portuguese) throws IOException {
		assertEquals(english, name("block.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("block.good-old-times." + id, "pt_br"), "pt_br " + id);
	}

	/** Any pickaxe mines them: in {@code mineable/pickaxe}, in no {@code needs_*_tool}. */
	@Test
	void arraysAreMinedWithAnyPickaxe() throws IOException {
		List<String> pickaxe = values(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json"));
		List<String> needs = new ArrayList<>();
		for (String tier : List.of("stone", "iron", "diamond")) {
			Path file = DATA.resolve("minecraft/tags/block/needs_" + tier + "_tool.json");
			if (Files.isRegularFile(file)) {
				needs.addAll(values(file));
			}
		}
		arrays().forEach(arguments -> {
			String id = NS + arguments.get()[0];
			assertTrue(pickaxe.contains(id), id + " is not in mineable/pickaxe");
			assertFalse(needs.contains(id), id + " needs a tool tier");
		});
	}

	/** Result, the ring ingredient S and the middle X of {@code SSS / SXS / SSS}, one of each result. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("lv_solar_array", "ic2_solar_panel", "lv_transformer"),
				Arguments.of("mv_solar_array", "lv_solar_array", "mv_transformer"),
				Arguments.of("hv_solar_array", "mv_solar_array", "hv_transformer"));
	}

	/** {@code docs/modpack/compact-solars.md} § Receitas: the file named after the result, its pattern, keys and one result. */
	@Test
	void recipesMatchTheTable() throws IOException {
		for (Arguments arguments : recipes().toList()) {
			Object[] row = arguments.get();
			String result = (String) row[0];
			JsonObject json = read(DATA.resolve("good-old-times/recipe/" + result + ".json"));
			assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), result);
			List<String> pattern = new ArrayList<>();
			json.getAsJsonArray("pattern").forEach(line -> pattern.add(line.getAsString()));
			assertEquals(List.of("SSS", "SXS", "SSS"), pattern, result);
			JsonObject key = json.getAsJsonObject("key");
			assertEquals(2, key.size(), result);
			assertEquals(NS + row[1], key.get("S").getAsString(), result + " S");
			assertEquals(NS + row[2], key.get("X").getAsString(), result + " X");
			JsonObject made = json.getAsJsonObject("result");
			assertEquals(NS + result, made.get("id").getAsString(), result);
			assertEquals(1, made.has("count") ? made.get("count").getAsInt() : 1, result + " count");
		}
	}

	/** No generated recipe but the three above makes an array. */
	@Test
	void noOtherRecipeMakesAnArray() throws IOException {
		List<String> arrays = recipes().map(arguments -> NS + arguments.get()[0]).toList();
		List<Path> files;
		try (Stream<Path> walk = Files.walk(DATA)) {
			files = walk.filter(path -> path.toString().endsWith(".json") && path.getParent().toString().contains("recipe"))
					.filter(path -> !path.toString().contains("advancement")).toList();
		}
		List<String> makers = new ArrayList<>();
		for (Path file : files) {
			JsonObject json = read(file);
			if (json.get("result") instanceof JsonObject made && made.has("id") && arrays.contains(made.get("id").getAsString())) {
				makers.add(DATA.relativize(file).toString().replace('\\', '/'));
			}
		}
		makers.sort(null);
		assertEquals(List.of("good-old-times/recipe/hv_solar_array.json", "good-old-times/recipe/lv_solar_array.json",
				"good-old-times/recipe/mv_solar_array.json"), makers);
	}

	private static List<String> values(Path tag) throws IOException {
		List<String> values = new ArrayList<>();
		read(tag).getAsJsonArray("values").forEach(value -> values.add(value.getAsString()));
		return values;
	}
}
