package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Compares the id table of {@code docs/modpack/ids.md} with what {@code runDatagen} wrote
 * (core-foundation-6): a run that registers an id and forgets its row turns this red. No game
 * class is loaded.
 */
class IdsDocTest {
	private static final Path DOC = Path.of("docs/modpack/ids.md");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final String NAMESPACE = "good-old-times:";
	/** Rows written before their lane registers them, so that lanes do not all edit the table; ignored only until generated. */
	private static final Set<String> ROWS_AHEAD_OF_THEIR_REGISTRATION = Set.of(
			"microblock", "screwdriver", "project_table",
			"iron_handsaw", "ruby_handsaw", "emerald_handsaw", "sapphire_handsaw", "diamond_handsaw",
			"obsidian_stick", "stone_bowl", "rether_pearl", "wireless_transceiver", "blaze_transceiver",
			"receiver_dish", "blaze_receiver_dish",
			"wireless_triangulator", "wireless_remote", "wireless_sniffer", "private_sniffer", "wireless_map",
			"wireless_tracker", "rep");

	private record Row(String id, String type) {
	}

	/** The rows of the table: lines {@code | `good-old-times:<path>` | <type> | ... |}. */
	private static List<Row> rows() throws IOException {
		List<Row> rows = new ArrayList<>();
		for (String line : Files.readAllLines(DOC)) {
			if (!line.startsWith("| `" + NAMESPACE)) {
				continue;
			}
			String[] cells = line.split("\\|");
			String id = cells[1].trim().replace("`", "");
			rows.add(new Row(id.substring(NAMESPACE.length()), cells[2].trim()));
		}
		return rows;
	}

	private static Set<String> documented(String type) throws IOException {
		Set<String> ids = new TreeSet<>();
		rows().stream().filter(row -> row.type().equals(type)).forEach(row -> ids.add(row.id()));
		return ids;
	}

	/** File names without {@code .json} in {@code folder}; empty when the folder does not exist. */
	private static Set<String> generated(Path folder) throws IOException {
		Set<String> ids = new TreeSet<>();
		if (!Files.isDirectory(folder)) {
			return ids;
		}
		try (Stream<Path> files = Files.list(folder)) {
			files.map(file -> file.getFileName().toString())
					.filter(name -> name.endsWith(".json"))
					.forEach(name -> ids.add(name.substring(0, name.length() - ".json".length())));
		}
		return ids;
	}

	@ParameterizedTest
	@CsvSource({
		"item, assets, items",
		"bloco, assets, blockstates",
		"feature, data, worldgen/feature",
		"placed feature, data, worldgen/placed_feature",
		"modificador de bioma, data, fabric/biome_modifier"})
	void rowsOfTheTypeAreExactlyTheGeneratedFiles(String type, String root, String folder) throws IOException {
		Path base = root.equals("assets") ? ASSETS : DATA;
		Set<String> files = generated(base.resolve(folder));
		assertFalse(files.isEmpty(), "nothing generated in " + base.resolve(folder));
		Set<String> documented = documented(type);
		documented.removeIf(id -> ROWS_AHEAD_OF_THEIR_REGISTRATION.contains(id) && !files.contains(id));
		assertEquals(files, documented, "rows of type '" + type + "' in " + DOC + " vs " + base.resolve(folder));
	}

	@Test
	void noIdRepeatsWithinAType() throws IOException {
		Map<String, Set<String>> seen = new LinkedHashMap<>();
		List<String> repeated = new ArrayList<>();
		for (Row row : rows()) {
			if (!seen.computeIfAbsent(row.type(), type -> new HashSet<>()).add(row.id())) {
				repeated.add(row.type() + " " + row.id());
			}
		}
		assertFalse(seen.isEmpty(), "no row found in " + DOC);
		assertEquals(List.of(), repeated);
	}

	@Test
	void everyTypeIsKnown() throws IOException {
		Set<String> known = Set.of("item", "bloco", "entidade de bloco", "menu", "aba criativa", "feature", "placed feature",
				"modificador de bioma", "tipo de dano", "tipo de receita", "fluido", "tipo de ticket", "encantamento");
		List<String> unknown = rows().stream().map(Row::type).filter(type -> !known.contains(type)).toList();
		assertEquals(List.of(), unknown);
	}
}
