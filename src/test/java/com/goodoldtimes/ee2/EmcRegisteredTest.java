package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/**
 * Every item of the mod that the value table or the list without values names is registered: it has its item model
 * file. The reverse is {@link EmcCoverageTest}.
 */
class EmcRegisteredTest {
	private static final Path ITEMS = Path.of("src/main/generated/assets/good-old-times/items");
	private static final Path DATA = Path.of("src/main/resources/data/good-old-times/ee2");
	private static final String NS = "good-old-times:";

	@Test
	void everyIdOfTheModIsAnItem() throws IOException {
		Set<String> ids = new TreeSet<>(read("emc.json").getAsJsonObject().keySet());
		read("no_emc.json").getAsJsonArray().forEach(id -> ids.add(id.getAsString()));
		ids.removeIf(id -> !id.startsWith(NS));
		assertFalse(ids.isEmpty(), "no item of the mod in the tables");
		ids.removeIf(id -> Files.exists(ITEMS.resolve(id.substring(NS.length()) + ".json")));
		assertEquals(Set.of(), ids, "in emc.json or no_emc.json, but no item: " + ids);
	}

	private static JsonElement read(String file) throws IOException {
		try (Reader reader = Files.newBufferedReader(DATA.resolve(file))) {
			return JsonParser.parseReader(reader);
		}
	}
}
