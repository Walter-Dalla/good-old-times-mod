package com.goodoldtimes.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads what {@code runDatagen} wrote for the pipes, and the two language files, as plain JSON.
 * No game class is loaded.
 */
class BuildCraftTransportDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	/** The 17 pipes, in creative-tab order. */
	private static final List<String> PIPES = List.of(
			"wooden_transport_pipe", "cobblestone_transport_pipe", "stone_transport_pipe", "iron_transport_pipe",
			"golden_transport_pipe", "diamond_transport_pipe", "obsidian_transport_pipe", "stripes_transport_pipe",
			"wooden_waterproof_pipe", "cobblestone_waterproof_pipe", "stone_waterproof_pipe", "iron_waterproof_pipe",
			"golden_waterproof_pipe", "wooden_conductive_pipe", "stone_conductive_pipe", "golden_conductive_pipe",
			"cobblestone_structure_pipe");

	private static final List<String> ENGLISH = List.of(
			"Wooden Transport Pipe", "Cobblestone Transport Pipe", "Stone Transport Pipe", "Iron Transport Pipe",
			"Golden Transport Pipe", "Diamond Transport Pipe", "Obsidian Transport Pipe", "Stripes Transport Pipe",
			"Wooden Waterproof Pipe", "Cobblestone Waterproof Pipe", "Stone Waterproof Pipe", "Iron Waterproof Pipe",
			"Golden Waterproof Pipe", "Wooden Conductive Pipe", "Stone Conductive Pipe", "Golden Conductive Pipe",
			"Cobblestone Structure Pipe", "Pipe Waterproof", "Diamond Transport Pipe");

	private static final List<String> PORTUGUESE = List.of(
			"Cano de Transporte de Madeira", "Cano de Transporte de Pedregulho", "Cano de Transporte de Pedra",
			"Cano de Transporte de Ferro", "Cano de Transporte de Ouro", "Cano de Transporte de Diamante",
			"Cano de Transporte de Obsidiana", "Cano de Transporte Listrado", "Cano Impermeável de Madeira",
			"Cano Impermeável de Pedregulho", "Cano Impermeável de Pedra", "Cano Impermeável de Ferro",
			"Cano Impermeável de Ouro", "Cano Condutor de Madeira", "Cano Condutor de Pedra", "Cano Condutor de Ouro",
			"Cano de Estrutura de Pedregulho", "Impermeabilizante de Cano", "Cano de Transporte de Diamante");

	private static JsonObject read(Path path) throws IOException {
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** The kinds of BuildCraft pipe: another mod's pipe (the IC2 mining pipe) ends in {@code _pipe} too. */
	private static final List<String> PIPE_KINDS = List.of("_transport_pipe.json", "_waterproof_pipe.json", "_conductive_pipe.json",
			"_structure_pipe.json");

	/** Names without {@code .json} of the files in {@code folder} whose name ends in a BuildCraft pipe kind. */
	private static TreeSet<String> pipeFiles(Path folder) throws IOException {
		TreeSet<String> names = new TreeSet<>();
		try (Stream<Path> files = Files.list(folder)) {
			files.map(file -> file.getFileName().toString())
					.filter(name -> PIPE_KINDS.stream().anyMatch(name::endsWith))
					.forEach(name -> names.add(name.substring(0, name.length() - ".json".length())));
		}
		return names;
	}

	@Test
	void everyPipeHasAMultipartBlockStateAndAnItem() throws IOException {
		assertEquals(new TreeSet<>(PIPES), pipeFiles(ASSETS.resolve("blockstates")));
		assertEquals(new TreeSet<>(PIPES), pipeFiles(ASSETS.resolve("items")));
		for (String pipe : PIPES) {
			assertTrue(read(ASSETS.resolve("blockstates/" + pipe + ".json")).has("multipart"), pipe + " is not multipart");
		}
	}

	@Test
	void pipeWaterproofHasAnItem() throws IOException {
		read(ASSETS.resolve("items/pipe_waterproof.json"));
	}

	@Test
	void namesInEnglish() throws IOException {
		assertEquals(expected(ENGLISH), names("en_us.json"));
	}

	@Test
	void namesInPortuguese() throws IOException {
		assertEquals(expected(PORTUGUESE), names("pt_br.json"));
	}

	/** A shaped recipe, read whole: its pattern rows, its key (item or tag by symbol), its result and count. */
	private static void assertShaped(String id, List<String> pattern, Map<String, String> key, int count) throws IOException {
		JsonObject json = read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), id);
		assertEquals(pattern, json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), id);
		Map<String, String> keys = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> keys.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(new TreeMap<>(key), keys, id);
		JsonObject result = json.getAsJsonObject("result");
		assertEquals("good-old-times:" + id, result.get("id").getAsString(), id);
		assertEquals(count, result.has("count") ? result.get("count").getAsInt() : 1, id + " count");
	}

	/**
	 * Eight transport pipes from material, glass, material in one row; the pipe waterproof from a
	 * green dye; the waterproof, conductive and structure pipes from one item above a transport pipe.
	 */
	@Test
	void pipeRecipes() throws IOException {
		List<String> row = List.of("MGM");
		String glass = "minecraft:glass";
		assertShaped("wooden_transport_pipe", row, Map.of("M", "#minecraft:planks", "G", glass), 8);
		assertShaped("cobblestone_transport_pipe", row, Map.of("M", "minecraft:cobblestone", "G", glass), 8);
		assertShaped("stone_transport_pipe", row, Map.of("M", "minecraft:stone", "G", glass), 8);
		assertShaped("iron_transport_pipe", row, Map.of("M", "minecraft:iron_ingot", "G", glass), 8);
		assertShaped("golden_transport_pipe", row, Map.of("M", "minecraft:gold_ingot", "G", glass), 8);
		assertShaped("diamond_transport_pipe", row, Map.of("M", "minecraft:diamond", "G", glass), 8);
		assertShaped("obsidian_transport_pipe", row, Map.of("M", "minecraft:obsidian", "G", glass), 8);
		assertShaped("stripes_transport_pipe", List.of("IGY"),
				Map.of("I", "minecraft:ink_sac", "G", glass, "Y", "minecraft:yellow_dye"), 8);
		assertShaped("pipe_waterproof", List.of("D"), Map.of("D", "minecraft:green_dye"), 1);
		String waterproof = "good-old-times:pipe_waterproof";
		for (String material : List.of("wooden", "cobblestone", "stone", "iron", "golden")) {
			assertShaped(material + "_waterproof_pipe", List.of("W", "P"),
					Map.of("W", waterproof, "P", "good-old-times:" + material + "_transport_pipe"), 1);
		}
		for (String material : List.of("wooden", "stone", "golden")) {
			assertShaped(material + "_conductive_pipe", List.of("R", "P"),
					Map.of("R", "minecraft:redstone", "P", "good-old-times:" + material + "_transport_pipe"), 1);
		}
		assertShaped("cobblestone_structure_pipe", List.of("G", "P"),
				Map.of("G", "minecraft:gravel", "P", "good-old-times:cobblestone_transport_pipe"), 1);
	}

	/** Each pipe drops itself, with no tool condition. */
	@Test
	void pipeLootDropsItself() throws IOException {
		for (String pipe : PIPES) {
			JsonObject json = read(DATA.resolve("loot_table/blocks/" + pipe + ".json"));
			assertEquals("minecraft:block", json.get("type").getAsString(), pipe);
			assertEquals(1, json.getAsJsonArray("pools").size(), pipe);
			JsonObject pool = json.getAsJsonArray("pools").get(0).getAsJsonObject();
			assertEquals(1, pool.getAsJsonArray("entries").size(), pipe);
			assertEquals("good-old-times:" + pipe, pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString(), pipe);
			assertEquals("minecraft:survives_explosion", pool.getAsJsonObject("condition").get("type").getAsString(), pipe);
		}
	}

	/** The 19 keys in order: the 17 blocks, the pipe waterproof, the diamond pipe's screen. */
	private static List<String> keys() {
		List<String> keys = new ArrayList<>();
		PIPES.forEach(pipe -> keys.add("block.good-old-times." + pipe));
		keys.add("item.good-old-times.pipe_waterproof");
		keys.add("container.good-old-times.diamond_transport_pipe");
		return keys;
	}

	private static Map<String, String> expected(List<String> names) {
		Map<String, String> map = new LinkedHashMap<>();
		List<String> keys = keys();
		for (int i = 0; i < keys.size(); i++) {
			map.put(keys.get(i), names.get(i));
		}
		return map;
	}

	/** What the language file holds under the 19 keys; a missing key reads null. */
	private static Map<String, String> names(String file) throws IOException {
		JsonObject json = read(LANG.resolve(file));
		Map<String, String> map = new LinkedHashMap<>();
		for (String key : keys()) {
			map.put(key, json.has(key) ? json.get(key).getAsString() : null);
		}
		return map;
	}
}
