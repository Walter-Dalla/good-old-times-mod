package com.goodoldtimes.buildcraft.gate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The limits of the Forestry triggers, and their eleven ids saved in worlds with their names and icons. */
class ForestryStatementsTest {
	private static final List<String> IDS = List.of("forestry_low_fuel_25", "forestry_low_fuel_10", "forestry_low_resource_25",
			"forestry_low_resource_10", "forestry_missing_queen", "forestry_missing_drone", "forestry_has_work", "forestry_low_soil_25",
			"forestry_low_soil_10", "forestry_low_germlings_25", "forestry_low_germlings_10");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");

	@Test
	void exactlyTheLimitIsAlreadyLow() {
		assertTrue(ForestryStatements.low(24, 100, ForestryStatements.QUARTER));
		assertTrue(ForestryStatements.low(25, 100, ForestryStatements.QUARTER));
		assertFalse(ForestryStatements.low(26, 100, ForestryStatements.QUARTER));
		assertTrue(ForestryStatements.low(16, 64, ForestryStatements.QUARTER));
		assertFalse(ForestryStatements.low(17, 64, ForestryStatements.QUARTER));
	}

	@Test
	void theLowerLimit() {
		assertTrue(ForestryStatements.low(10, 100, ForestryStatements.TENTH));
		assertFalse(ForestryStatements.low(11, 100, ForestryStatements.TENTH));
		assertTrue(ForestryStatements.low(6, 64, ForestryStatements.TENTH));
		assertFalse(ForestryStatements.low(7, 64, ForestryStatements.TENTH));
	}

	@Test
	void nothingAndNoRoomAreLow() {
		assertTrue(ForestryStatements.low(0, 64, ForestryStatements.TENTH));
		assertTrue(ForestryStatements.low(0, 0, ForestryStatements.QUARTER));
	}

	@Test
	void idsAndOrder() {
		assertEquals(IDS, ForestryStatements.TRIGGERS.stream().map(Statements.Trigger::id).toList());
		ForestryStatements.TRIGGERS.forEach(trigger -> assertFalse(trigger.parameter(), trigger.id()));
	}

	@Test
	void everyTriggerIsOfferedSomewhere() {
		Set<Statements.Trigger> offered = new HashSet<>();
		List.of(ForestryStatements.PEAT_ENGINE, ForestryStatements.RESOURCE_AND_WORK, ForestryStatements.WORK, ForestryStatements.FERMENTER,
				ForestryStatements.MOISTENER, ForestryStatements.PEAT_BOG, ForestryStatements.PLANTER, ForestryStatements.APIARY)
				.forEach(offered::addAll);
		assertEquals(Set.copyOf(ForestryStatements.TRIGGERS), offered);
	}

	@Test
	void namesAndIcons() throws IOException {
		for (String file : List.of("en_us.json", "pt_br.json")) {
			try (Reader reader = Files.newBufferedReader(RESOURCES.resolve("lang").resolve(file))) {
				JsonObject lang = JsonParser.parseReader(reader).getAsJsonObject();
				for (String id : IDS) {
					String key = "gate.good-old-times.trigger." + id;
					assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), file + " lacks " + key);
				}
			}
		}
		for (String id : IDS) {
			assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/gui/gate/trigger_" + id + ".png")), "no icon for trigger " + id);
		}
	}
}
