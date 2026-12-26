package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Each creative tab has its title in both languages and its row in {@code docs/modpack/ids.md}
 * (technical-fixes-6). No game class is loaded.
 */
class CreativeTabsDataTest {
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path IDS = Path.of("docs/modpack/ids.md");

	@ParameterizedTest
	@CsvSource({
		"ironchests, Iron Chests",
		"ic2, IndustrialCraft 2",
		"advancedmachines, Advanced Machines",
		"compactsolars, Compact Solars",
		"buildcraft_core, BuildCraft Core",
		"buildcraft_builders, BuildCraft Builders",
		"buildcraft_energy, BuildCraft Energy",
		"buildcraft_factory, BuildCraft Factory",
		"buildcraft_transport, BuildCraft Transport",
		"buildcraft_silicon, BuildCraft Silicon",
		"logisticspipes, Logistics Pipes",
		"forestry, Forestry",
		"redpower_core, RedPower 2 Core",
		"redpower_world, RedPower 2 World",
		"redpower_lighting, RedPower 2 Lighting",
		"redpower_wiring, RedPower 2 Wiring",
		"redpower_logic, RedPower 2 Logic",
		"redpower_machine, RedPower 2 Machines",
		"redpower_control, RedPower 2 Control",
		"wireless_redstone, Wireless Redstone",
		"enderstorage, EnderStorage",
		"portalgun, Portal Gun",
		"musicbox, MusicBox",
		"equivalentexchange, Equivalent Exchange 2"})
	void tabHasItsTitlesAndItsRow(String id, String title) throws IOException {
		String key = "itemGroup.good-old-times." + id;
		for (String lang : List.of("en_us", "pt_br")) {
			JsonObject names = JsonParser.parseString(Files.readString(LANG.resolve(lang + ".json"))).getAsJsonObject();
			assertTrue(names.has(key), key + " is missing in " + lang);
			assertEquals(title, names.get(key).getAsString(), key + " in " + lang);
		}
		String row = "| `good-old-times:" + id + "` | aba criativa |";
		assertEquals(1, Files.readAllLines(IDS).stream().filter(line -> line.startsWith(row)).count(), "rows of " + id + " in " + IDS);
	}
}
