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

	private static List<String> values(Path tag) throws IOException {
		List<String> values = new ArrayList<>();
		read(tag).getAsJsonArray("values").forEach(value -> values.add(value.getAsString()));
		return values;
	}
}
