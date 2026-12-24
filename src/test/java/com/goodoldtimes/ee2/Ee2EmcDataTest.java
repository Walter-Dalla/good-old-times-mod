package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

/** Reads the fuel tag written by {@code runDatagen} as a plain file. No game class is loaded. */
class Ee2EmcDataTest {
	private static final Path FUELS = Path.of("src/main/generated/data/good-old-times/tags/item/ee2/fuels.json");
	/** EEMaps.java:839-851, then EEAddonIC2.java:97 and 101, EEAddonRP2.java:64, EEAddonBC.java:14. */
	private static final Set<String> EXPECTED = Set.of(
			"minecraft:redstone", "minecraft:blaze_powder", "minecraft:coal", "minecraft:charcoal", "minecraft:blaze_rod",
			"minecraft:glowstone", "minecraft:glowstone_dust", "minecraft:gunpowder",
			"good-old-times:alchemical_coal", "good-old-times:mobius_fuel", "good-old-times:aeternalis_fuel",
			"good-old-times:lava_cell", "good-old-times:uranium_drop", "good-old-times:nikolite", "good-old-times:oil_bucket");

	@Test
	void fuelTagHoldsTheOriginalsFuels() throws IOException {
		JsonArray values = JsonParser.parseString(Files.readString(FUELS)).getAsJsonObject().getAsJsonArray("values");
		List<String> ids = values.asList().stream().map(value -> value.getAsString()).toList();
		assertEquals(new TreeSet<>(EXPECTED), new TreeSet<>(ids));
		assertEquals(EXPECTED.size(), ids.size());
	}

	/** A fuel without a value could never enter the tablet. */
	@Test
	void everyFuelHasAValue() {
		for (String id : EXPECTED) {
			assertTrue(EmcTable.get().base(id) > 0, id);
		}
	}
}
