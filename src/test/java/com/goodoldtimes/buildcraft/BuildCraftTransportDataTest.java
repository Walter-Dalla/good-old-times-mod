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
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads what {@code runDatagen} wrote for the pipes, and the two language files, as plain JSON.
 * No game class is loaded.
 */
class BuildCraftTransportDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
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

	/** Names without {@code .json} of the files in {@code folder} whose name ends in {@code _pipe}. */
	private static TreeSet<String> pipeFiles(Path folder) throws IOException {
		TreeSet<String> names = new TreeSet<>();
		try (Stream<Path> files = Files.list(folder)) {
			files.map(file -> file.getFileName().toString())
					.filter(name -> name.endsWith("_pipe.json"))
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
