package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the machines outside the common cycle written by {@code runDatagen} and the
 * lang files as plain JSON (ic2-machines-32 to 35): what each drops (the drop table of
 * {@code docs/modpack/industrialcraft-2-maquinas.md}), its crafting recipe, its block state and
 * models, and both names. No game class is loaded.
 */
class Ic2SpecialMachinesDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Id, what it drops, English name, Portuguese name. */
	static Stream<Arguments> machines() {
		return Stream.of(
				Arguments.of("induction_furnace", "advanced_machine_block", "Induction Furnace", "Forno de Indução"),
				Arguments.of("canning_machine", "machine_block", "Canning Machine", "Enlatadora"),
				Arguments.of("electrolyzer", "machine_block", "Electrolyzer", "Eletrolisador"));
	}

	/** Result id, pattern rows, keys (symbol to item id or {@code #tag}). */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("induction_furnace", List.of("CCC", "CFC", "CMC"),
						Map.of("C", "#c:ingots/copper", "F", NS + "electric_furnace", "M", NS + "advanced_machine_block")),
				Arguments.of("canning_machine", List.of("TCT", "TMT", "TTT"),
						Map.of("T", "#c:ingots/tin", "C", NS + "electronic_circuit", "M", NS + "machine_block")),
				Arguments.of("electrolyzer", List.of("c c", "cCc", "EME"),
						Map.of("c", NS + "copper_cable", "C", NS + "electronic_circuit", "E", NS + "empty_cell", "M", NS + "machine_block")));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	@ParameterizedTest
	@MethodSource("machines")
	void machineDropsWhatTheDocSays(String id, String drop, String english, String portuguese) throws IOException {
		var pools = read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size(), id);
		var entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size(), id);
		assertEquals(NS + drop, entries.get(0).getAsJsonObject().get("name").getAsString(), id);
	}

	@ParameterizedTest
	@MethodSource("machines")
	void machineHasFacingModelsAndNames(String id, String drop, String english, String portuguese) throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(NS + "block/" + id, variants.getAsJsonObject("active=false,facing=north").get("model").getAsString(), id);
		assertEquals(NS + "block/" + id + "_active", variants.getAsJsonObject("active=true,facing=south").get("model").getAsString(), id);
		assertEquals(180, variants.getAsJsonObject("active=true,facing=south").get("y").getAsInt(), id);
		for (String look : List.of("", "_active")) {
			JsonObject textures = read(ASSETS.resolve("models/block/" + id + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "block/" + id + "_front" + look, textures.get("north").getAsString(), id + look);
			assertEquals(NS + "block/" + id + "_side" + look, textures.get("east").getAsString(), id + look);
		}
		JsonObject item = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString(), id);
		assertEquals(english, name("block.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("block.good-old-times." + id, "pt_br"), "pt_br " + id);
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void machineIsCraftedAsIn125(String id, List<String> pattern, Map<String, String> keys) throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), id);
		List<String> rows = new ArrayList<>();
		recipe.getAsJsonArray("pattern").forEach(row -> rows.add(row.getAsString()));
		assertEquals(pattern, rows, id);
		JsonObject key = recipe.getAsJsonObject("key");
		assertEquals(keys.keySet(), key.keySet(), id);
		keys.forEach((symbol, item) -> assertEquals(item, key.get(symbol).getAsString(), id + " " + symbol));
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + id, result.get("id").getAsString(), id);
		assertTrue(!result.has("count") || result.get("count").getAsInt() == 1, id + " makes more than one");
	}
}
