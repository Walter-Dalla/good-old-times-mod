package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/**
 * Every item of the project is either in the value table or in the list of items without a value, so an
 * item registered later cannot be forgotten. The reverse is not asked: the tables may name items that a
 * later step registers.
 */
class EmcCoverageTest {
	private static final Path ITEMS = Path.of("src/main/generated/assets/good-old-times/items");
	private static final Path DATA = Path.of("src/main/resources/data/good-old-times/ee2");
	private static final String FIX = "; fix: python3 -I tools/ee2-emc-table.py";
	/** Items whose values one later step writes at once, so that the steps before it do not all edit the two files. */
	private static final Set<String> ITEMS_AHEAD_OF_THEIR_VALUE = Stream.of(
			"microblock", "screwdriver", "project_table",
			"iron_handsaw", "ruby_handsaw", "emerald_handsaw", "sapphire_handsaw", "diamond_handsaw",
			"obsidian_stick", "stone_bowl", "rether_pearl", "wireless_transceiver", "blaze_transceiver",
			"receiver_dish", "blaze_receiver_dish",
			"wireless_triangulator", "wireless_remote", "wireless_sniffer", "private_sniffer", "wireless_map",
			"wireless_tracker", "rep").map(id -> "good-old-times:" + id).collect(Collectors.toUnmodifiableSet());

	@Test
	void everyItemHasAValueOrIsListedWithoutOne() throws IOException {
		Set<String> missing = registered();
		assertFalse(missing.isEmpty(), "no item under " + ITEMS);
		missing.removeAll(valued());
		missing.removeAll(withoutValue());
		missing.removeAll(ITEMS_AHEAD_OF_THEIR_VALUE);
		assertEquals(Set.of(), missing, "in neither emc.json nor no_emc.json: " + missing + FIX);
	}

	@Test
	void noItemIsInBothFiles() throws IOException {
		Set<String> both = valued();
		both.retainAll(withoutValue());
		assertEquals(Set.of(), both, "in emc.json and in no_emc.json: " + both + FIX);
	}

	@Test
	void theListWithoutValueIsSortedWithNoRepeat() throws IOException {
		List<String> list = withoutValue();
		assertEquals(new ArrayList<>(new TreeSet<>(list)), list, "no_emc.json is not sorted, or repeats an id" + FIX);
	}

	private static Set<String> registered() throws IOException {
		try (Stream<Path> files = Files.list(ITEMS)) {
			return files.map(file -> file.getFileName().toString())
					.filter(name -> name.endsWith(".json"))
					.map(name -> "good-old-times:" + name.substring(0, name.length() - ".json".length()))
					.collect(Collectors.toCollection(TreeSet::new));
		}
	}

	private static Set<String> valued() throws IOException {
		return new TreeSet<>(read("emc.json").getAsJsonObject().keySet());
	}

	private static List<String> withoutValue() throws IOException {
		return read("no_emc.json").getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList();
	}

	private static JsonElement read(String file) throws IOException {
		try (Reader reader = Files.newBufferedReader(DATA.resolve(file))) {
			return JsonParser.parseReader(reader);
		}
	}
}
