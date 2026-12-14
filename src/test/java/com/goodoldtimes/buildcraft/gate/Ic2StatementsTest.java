package com.goodoldtimes.buildcraft.gate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The sixteen IC2 trigger ids saved in worlds, their order after the BuildCraft ones, names and icons. */
class Ic2StatementsTest {
	private static final List<String> IDS = List.of(
			"ic2_capacitor_empty", "ic2_capacitor_has_energy", "ic2_capacitor_has_room", "ic2_capacitor_full",
			"ic2_charge_empty", "ic2_charge_partial", "ic2_charge_full",
			"ic2_discharge_empty", "ic2_discharge_partial", "ic2_discharge_full",
			"ic2_working", "ic2_not_working",
			"ic2_energy_flowing", "ic2_energy_not_flowing",
			"ic2_has_fuel", "ic2_no_fuel");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");

	@BeforeAll
	static void registerOnce() {
		Ic2Statements.register();
	}

	@Test
	void theSixteenFollowTheTwentyEightInOrder() {
		List<Statements.Trigger> triggers = Statements.TRIGGERS.values();
		assertEquals(28 + 16, triggers.size());
		assertEquals(Statements.BUILDCRAFT_TRIGGERS, triggers.subList(0, 28));
		assertEquals(IDS, triggers.subList(28, 44).stream().map(Statements.Trigger::id).toList());
		assertEquals(Ic2Statements.TRIGGERS, triggers.subList(28, 44));
		assertSame(Ic2Statements.HAS_FUEL, Statements.TRIGGERS.get("ic2_has_fuel"));
	}

	@Test
	void noneTakesAParameter() {
		Ic2Statements.TRIGGERS.forEach(trigger -> assertFalse(trigger.parameter(), trigger.id()));
	}

	@Test
	void aSecondRegisterAddsNothing() {
		Ic2Statements.register();
		assertEquals(28 + 16, Statements.TRIGGERS.values().size());
	}

	@Test
	void theOfferGroupsCoverTheSixteenOnce() {
		List<Statements.Trigger> groups = new ArrayList<>();
		groups.addAll(Ic2Statements.CAPACITOR);
		groups.addAll(Ic2Statements.CHARGE);
		groups.addAll(Ic2Statements.DISCHARGE);
		groups.addAll(Ic2Statements.WORK);
		groups.addAll(Ic2Statements.FLOW);
		groups.addAll(Ic2Statements.FUEL);
		assertEquals(Ic2Statements.TRIGGERS, groups);
	}

	@Test
	void eachIdHasANameInBothLanguages() throws IOException {
		for (String file : List.of("en_us.json", "pt_br.json")) {
			JsonObject json = read(RESOURCES.resolve("lang").resolve(file));
			for (String id : IDS) {
				String key = "gate.good-old-times.trigger." + id;
				assertTrue(json.has(key) && !json.get(key).getAsString().isBlank(), file + " lacks " + key);
			}
		}
	}

	@Test
	void eachIdHasItsIcon() {
		Path folder = RESOURCES.resolve("textures/gui/gate");
		for (String id : IDS) {
			assertTrue(Files.isRegularFile(folder.resolve("trigger_" + id + ".png")), "no icon for trigger " + id);
		}
	}

	private static JsonObject read(Path path) throws IOException {
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}
}
