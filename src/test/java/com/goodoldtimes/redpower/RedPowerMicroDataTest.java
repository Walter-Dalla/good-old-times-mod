package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.goodoldtimes.redpower.micro.Micro;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the names and the generated data of the microblocks as plain files. No game class is loaded. */
class RedPowerMicroDataTest {
	private static final Path GENERATED = Path.of("src/main/generated");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String KEY = "item.good-old-times.microblock.";
	private static final String TYPE = "good-old-times:microblock";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void everyShapeHasItsOwnName(String language) throws IOException {
		JsonObject lang = read(LANG.resolve(language + ".json"));
		Set<String> names = new HashSet<>();
		for (Micro.Shape shape : Micro.SHAPES) {
			assertTrue(lang.has(KEY + shape.name()), language + " has no " + KEY + shape.name());
			String name = lang.get(KEY + shape.name()).getAsString();
			assertEquals(1, name.split("%s", -1).length - 1, "materials in " + name);
			assertEquals(1, name.chars().filter(c -> c == '%').count(), "other arguments in " + name);
			assertTrue(names.add(name), "two shapes are called " + name);
		}
		assertEquals(31, names.size());
	}

	@Test
	void theLootIsEmpty() throws IOException {
		assertFalse(read(GENERATED.resolve("data/good-old-times/loot_table/blocks/microblock.json")).has("pools"));
	}

	@Test
	void blockAndItemPointAtTheModelsInCode() throws IOException {
		JsonObject state = read(GENERATED.resolve("assets/good-old-times/blockstates/microblock.json"));
		assertEquals(TYPE, state.getAsJsonObject("variants").getAsJsonObject("").get("fabric:type").getAsString());
		JsonObject item = read(GENERATED.resolve("assets/good-old-times/items/microblock.json"));
		assertEquals(TYPE, item.getAsJsonObject("model").get("type").getAsString());
	}
}
