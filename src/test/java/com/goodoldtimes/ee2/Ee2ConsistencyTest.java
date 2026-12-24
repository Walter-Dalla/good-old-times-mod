package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The files of Equivalent Exchange 2 written by different hands agree with each other. No game class is loaded: what
 * needs the registry is in {@code Ee2FlowGameTests}.
 */
class Ee2ConsistencyTest {
	private static final Path FUELS = Path.of("src/main/generated/data/good-old-times/tags/item/ee2/fuels.json");
	private static final Path VALUES = Path.of("src/main/resources/data/good-old-times/ee2/emc.json");

	/** The tag is written by {@code runDatagen}, the values by {@code tools/ee2-emc-table.py}. */
	@Test
	void everyFuelOfTheTagHasAValue() throws IOException {
		List<String> fuels = read(FUELS).getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList();
		JsonObject values = read(VALUES);
		assertFalse(fuels.isEmpty());
		assertEquals(List.of(), fuels.stream().filter(id -> !values.has(id) || values.getAsJsonObject(id).get("emc").getAsInt() <= 0).toList());
	}

	private static JsonObject read(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
