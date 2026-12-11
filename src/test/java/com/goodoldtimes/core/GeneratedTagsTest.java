package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/**
 * Reads the tag files written by {@code runDatagen} as plain JSON: the core is their only writer,
 * so the mining tags and the shared item tags hold every expected entry once. No game class is loaded.
 */
class GeneratedTagsTest {
	private static final Path GENERATED = Path.of("src/main/generated/data");

	@Test
	void pickaxeTagHoldsTheFiveChestsInOrder() throws IOException {
		List<String> values = values(GENERATED.resolve("minecraft/tags/block/mineable/pickaxe.json"));
		List<String> chests = List.of("good-old-times:iron_chest", "good-old-times:gold_chest",
				"good-old-times:diamond_chest", "good-old-times:silver_chest", "good-old-times:crystal_chest");
		assertTrue(values.containsAll(chests), "pickaxe tag holds " + values);
		assertEquals(chests, values.stream().filter(chests::contains).toList());
	}

	@Test
	void silverIngotTagHoldsTheSilverIngot() throws IOException {
		assertTrue(values(GENERATED.resolve("c/tags/item/ingots/silver.json")).contains("good-old-times:silver_ingot"));
	}

	@Test
	void noValueRepeatsInsideATagFile() throws IOException {
		List<Path> files;
		try (Stream<Path> walk = Files.walk(GENERATED)) {
			files = walk.filter(path -> path.toString().endsWith(".json"))
					.filter(path -> GENERATED.relativize(path).getName(1).toString().equals("tags"))
					.sorted()
					.toList();
		}
		assertTrue(!files.isEmpty(), "no tag file under " + GENERATED);
		for (Path file : files) {
			List<String> values = values(file);
			Set<String> seen = new HashSet<>();
			List<String> repeated = new ArrayList<>();
			for (String value : values) {
				if (!seen.add(value)) {
					repeated.add(value);
				}
			}
			assertEquals(List.of(), repeated, file + " repeats values");
		}
	}

	private static List<String> values(Path file) throws IOException {
		List<String> values = new ArrayList<>();
		try (Reader reader = Files.newBufferedReader(file)) {
			for (JsonElement value : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values")) {
				values.add(value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString());
			}
		}
		return values;
	}
}
