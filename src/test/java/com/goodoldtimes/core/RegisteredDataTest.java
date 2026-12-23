package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Every block and item that {@code runDatagen} wrote has its name in both languages, and every block
 * its loot table (technical-fixes-51). The lists of exceptions are closed: an entry that no longer
 * applies is red too. No game class is loaded; a block registered with {@code runDatagen} not run is
 * caught by the gametest {@code CoreGameTests.everyRegisteredBlockAndItemHasItsGeneratedFiles}.
 */
class RegisteredDataTest {
	private static final Path GENERATED_ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path BLOCK_LOOT = Path.of("src/main/generated/data/good-old-times/loot_table/blocks");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	/** Blocks the player never sees named. */
	private static final Set<String> NO_NAME = Set.of("portal");
	/** Blocks that drop nothing, or whose drop is not a loot table. */
	private static final Set<String> NO_LOOT = Set.of("beehive_desert", "beehive_end", "beehive_forest", "beehive_jungle",
			"beehive_meadows", "beehive_snow", "construction_foam", "construction_foam_wall", "flax", "luminator", "oil", "portal");
	/** Ids whose names or loot come in a later lane of the same run. It must be empty in every pull request. */
	private static final Set<String> PENDING = Set.of();

	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void everyBlockHasItsName(String language) throws IOException {
		assertEquals(new TreeSet<>(NO_NAME), notPending(blocksWithoutName(language)), "blocks with no name in " + language + " vs NO_NAME");
	}

	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void everyItemHasItsName(String language) throws IOException {
		assertEquals(Set.of(), notPending(itemsWithoutName(language)), "items with no name in " + language);
	}

	@Test
	void everyBlockHasItsLootTable() throws IOException {
		assertEquals(new TreeSet<>(NO_LOOT), notPending(blocksWithoutLoot()), "blocks with no file in " + BLOCK_LOOT + " vs NO_LOOT");
	}

	@Test
	void everyPendingIdStillLacksSomething() throws IOException {
		Set<String> lacking = new TreeSet<>(blocksWithoutLoot());
		for (String language : Set.of("en_us", "pt_br")) {
			lacking.addAll(blocksWithoutName(language));
			lacking.addAll(itemsWithoutName(language));
		}
		assertEquals(Set.of(), matching(PENDING, id -> !lacking.contains(id)), "PENDING ids that lack nothing any more");
	}

	private static Set<String> blocksWithoutName(String language) throws IOException {
		JsonObject names = names(language);
		return matching(generated("blockstates"), id -> !named(names, "block.good-old-times." + id));
	}

	private static Set<String> itemsWithoutName(String language) throws IOException {
		JsonObject names = names(language);
		return matching(generated("items"), id -> !named(names, "item.good-old-times." + id) && !named(names, "block.good-old-times." + id));
	}

	/** A blank name counts as none. */
	private static boolean named(JsonObject names, String key) {
		return names.has(key) && !names.get(key).getAsString().isBlank();
	}

	private static Set<String> blocksWithoutLoot() throws IOException {
		return matching(generated("blockstates"), id -> !Files.isRegularFile(BLOCK_LOOT.resolve(id + ".json")));
	}

	private static Set<String> notPending(Set<String> ids) {
		return matching(ids, id -> !PENDING.contains(id));
	}

	private static Set<String> matching(Set<String> ids, Predicate<String> condition) {
		return ids.stream().filter(condition).collect(Collectors.toCollection(TreeSet::new));
	}

	private static JsonObject names(String language) throws IOException {
		return JsonParser.parseString(Files.readString(LANG.resolve(language + ".json"))).getAsJsonObject();
	}

	/** File names without {@code .json} in {@code folder} of the generated assets, never none. */
	private static Set<String> generated(String folder) throws IOException {
		Path path = GENERATED_ASSETS.resolve(folder);
		try (Stream<Path> files = Files.list(path)) {
			Set<String> ids = files.map(file -> file.getFileName().toString())
					.filter(name -> name.endsWith(".json"))
					.map(name -> name.substring(0, name.length() - ".json".length()))
					.collect(Collectors.toCollection(TreeSet::new));
			assertFalse(ids.isEmpty(), "nothing generated in " + path);
			return ids;
		}
	}
}
