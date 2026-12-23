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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the machines outside the common cycle written by {@code runDatagen} and the
 * lang files as plain JSON (ic2-machines-32 to 35): what each drops (the drop table of
 * {@code docs/modpack/industrialcraft-2-maquinas.md}), its crafting recipe, its block state and
 * models, both names, and that the mass fabricator has its one recipe and no other. No game class
 * is loaded.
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
				Arguments.of("electrolyzer", "machine_block", "Electrolyzer", "Eletrolisador"),
				Arguments.of("mass_fabricator", "advanced_machine_block", "Mass Fabricator", "Fabricador de Massa"));
	}

	/** The machines with the two looks of the electric machines (the mass fabricator has three). */
	static Stream<String> twoLooks() {
		return Stream.of("induction_furnace", "canning_machine", "electrolyzer");
	}

	/** Result id, pattern rows, keys (symbol to item id or {@code #tag}). */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("induction_furnace", List.of("CCC", "CFC", "CMC"),
						Map.of("C", "#c:ingots/copper", "F", NS + "electric_furnace", "M", NS + "advanced_machine_block")),
				Arguments.of("canning_machine", List.of("TCT", "TMT", "TTT"),
						Map.of("T", "#c:ingots/tin", "C", NS + "electronic_circuit", "M", NS + "machine_block")),
				Arguments.of("electrolyzer", List.of("c c", "cCc", "EME"),
						Map.of("c", NS + "copper_cable", "C", NS + "electronic_circuit", "E", NS + "empty_cell", "M", NS + "machine_block")),
				Arguments.of("mass_fabricator", List.of("GCG", "ALA", "GCG"),
						Map.of("G", "#c:dusts/glowstone", "C", NS + "advanced_circuit", "A", NS + "advanced_machine_block", "L", NS + "lapotron_crystal")));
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
	void machineHasItsNames(String id, String drop, String english, String portuguese) throws IOException {
		JsonObject item = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString(), id);
		assertEquals(english, name("block.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("block.good-old-times." + id, "pt_br"), "pt_br " + id);
	}

	/** Asserts the texture of each face of a model whose front looks north; {@code faces} as down, up, south, north, west, east. */
	private static void assertFaces(String id, String look, String faces) throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/" + id + look + ".json")).getAsJsonObject("textures");
		String[] names = faces.split(" ");
		List<String> sides = List.of("down", "up", "south", "north", "west", "east");
		assertEquals(sides.size(), names.length, faces);
		for (int i = 0; i < names.length; i++) {
			assertEquals(NS + "block/" + id + "_" + names[i], textures.get(sides.get(i)).getAsString(), id + look + " " + sides.get(i));
		}
	}

	/** The tiles of the original sheet, one per face (down, up, south, north, west, east), idle and working. */
	@ParameterizedTest
	@CsvSource({
		"induction_furnace, bottom top side front side side, bottom top side front_on side side",
		"canning_machine, bottom top side front side side, bottom top side front_on side side",
		"electrolyzer, bottom top side side side side, bottom top side_on side_on side_on side_on",
		"mass_fabricator, bottom top side front side side, bottom top side_on front side_on side_on"})
	void machineHasATextureForEachFace(String id, String idle, String working) throws IOException {
		assertFaces(id, "", idle);
		assertFaces(id, "_active", working);
	}

	@ParameterizedTest
	@MethodSource("twoLooks")
	void machineHasFacingModels(String id) throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(NS + "block/" + id, variants.getAsJsonObject("active=false,facing=north").get("model").getAsString(), id);
		assertEquals(NS + "block/" + id + "_active", variants.getAsJsonObject("active=true,facing=south").get("model").getAsString(), id);
		assertEquals(180, variants.getAsJsonObject("active=true,facing=south").get("y").getAsInt(), id);
		variants.asMap().forEach((state, variant) ->
				assertTrue(variant.getAsJsonObject().get("uvlock").getAsBoolean(), id + " " + state + " turns its top"));
	}

	/**
	 * Idle, running and running with scrap: 16 variants over {@code active}, {@code facing} and
	 * {@code scrap}; idle whenever {@code active} is false.
	 */
	@Test
	void massFabricatorHasThreeLooks() throws IOException {
		String id = "mass_fabricator";
		JsonObject variants = read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(16, variants.size(), "variants");
		assertEquals(NS + "block/" + id, variants.getAsJsonObject("active=false,facing=north,scrap=false").get("model").getAsString());
		assertEquals(NS + "block/" + id, variants.getAsJsonObject("active=false,facing=north,scrap=true").get("model").getAsString());
		assertEquals(NS + "block/" + id + "_active",
				variants.getAsJsonObject("active=true,facing=north,scrap=false").get("model").getAsString());
		JsonObject amplified = variants.getAsJsonObject("active=true,facing=south,scrap=true");
		assertEquals(NS + "block/" + id + "_scrap", amplified.get("model").getAsString());
		assertEquals(180, amplified.get("y").getAsInt());
		variants.asMap().forEach((state, variant) ->
				assertTrue(variant.getAsJsonObject().get("uvlock").getAsBoolean(), id + " " + state + " turns its top"));
		// 1.95b has no picture of its own for running with amplifier.
		assertEquals(read(ASSETS.resolve("models/block/" + id + "_active.json")), read(ASSETS.resolve("models/block/" + id + "_scrap.json")));
	}

	/** The mass fabricator has a single recipe in 1.95b: no other recipe of the mod names it. */
	@Test
	void onlyItsOwnRecipeMakesTheMassFabricator() throws IOException {
		List<Path> makers = new ArrayList<>();
		try (Stream<Path> files = Files.walk(DATA.resolve("recipe"))) {
			for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
				if (Files.readString(file).contains("\"" + NS + "mass_fabricator\"")) {
					makers.add(file);
				}
			}
		}
		assertEquals(List.of(DATA.resolve("recipe/mass_fabricator.json")), makers);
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
