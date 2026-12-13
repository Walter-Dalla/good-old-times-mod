package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the advancements of the "IndustrialCraft 2" tab written by {@code runDatagen} and the lang
 * files as plain files ({@code docs/modpack/industrialcraft-2-conquistas.md}). No game class is loaded.
 */
class Ic2AdvancementsDataTest {
	private static final Path DIR = Path.of("src/main/generated/data/good-old-times/advancement/ic2");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:ic2/";
	/** The 29 of 1.95b in its order (the industrial diamond one is left out). */
	private static final List<String> NAMES = List.of("acquire_resin", "mine_ore", "acquire_refined_iron", "build_cable",
			"build_generator", "build_macerator", "build_elec_furnace", "build_ind_furnace", "build_compressor", "compress_uranium",
			"die_from_own_nuke", "build_extractor", "build_bat_box", "build_drill", "build_d_drill", "build_chainsaw",
			"kill_creeper_chainsaw", "build_mfe", "build_mass_fab", "acquire_matter", "build_q_armor", "starve_with_q_helmet",
			"build_mining_laser", "kill_dragon_mining_laser", "build_mfs", "build_teleporter", "teleport_far_away",
			"build_terraformer", "terraform_end_cultivation");
	private static final Set<String> SPECIAL = Set.of("die_from_own_nuke", "kill_creeper_chainsaw", "starve_with_q_helmet",
			"kill_dragon_mining_laser", "teleport_far_away", "terraform_end_cultivation");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static Map<String, JsonObject> all() throws IOException {
		Map<String, JsonObject> found = new HashMap<>();
		try (Stream<Path> files = Files.list(DIR)) {
			for (Path file : files.toList()) {
				String name = file.getFileName().toString();
				found.put(name.substring(0, name.length() - ".json".length()), read(file));
			}
		}
		return found;
	}

	@Test
	void theTabHasTheRootAndThe29() throws IOException {
		Map<String, JsonObject> found = all();
		assertEquals(30, found.size(), found.keySet().toString());
		assertTrue(found.containsKey("root"));
		for (String name : NAMES) {
			assertTrue(found.containsKey(name), "missing " + name);
		}
	}

	@Test
	void theRootOpensTheTabOnTheFirstTick() throws IOException {
		JsonObject root = read(DIR.resolve("root.json"));
		assertFalse(root.has("parent"));
		JsonObject display = root.getAsJsonObject("display");
		assertEquals("good-old-times:block/machine_block", display.get("background").getAsString());
		assertEquals("good-old-times:machine_block", display.getAsJsonObject("icon").get("id").getAsString());
		JsonObject criteria = root.getAsJsonObject("criteria");
		assertEquals(Set.of("tick"), criteria.keySet());
		assertEquals("minecraft:tick", criteria.getAsJsonObject("tick").get("trigger").getAsString());
	}

	@Test
	void everyParentExists() throws IOException {
		Map<String, JsonObject> found = all();
		for (Map.Entry<String, JsonObject> entry : found.entrySet()) {
			if (entry.getKey().equals("root")) {
				continue;
			}
			String parent = entry.getValue().get("parent").getAsString();
			assertTrue(parent.startsWith(NS), entry.getKey() + " -> " + parent);
			assertTrue(found.containsKey(parent.substring(NS.length())), entry.getKey() + " -> " + parent);
		}
		assertEquals(NS + "root", found.get("acquire_resin").get("parent").getAsString());
		assertEquals(NS + "build_bat_box", found.get("build_chainsaw").get("parent").getAsString());
		assertEquals(NS + "build_terraformer", found.get("terraform_end_cultivation").get("parent").getAsString());
	}

	@Test
	void everySpecialOneIsAHiddenChallengeWithOnlyDone() throws IOException {
		for (String name : SPECIAL) {
			JsonObject advancement = read(DIR.resolve(name + ".json"));
			JsonObject criteria = advancement.getAsJsonObject("criteria");
			assertEquals(Set.of("done"), criteria.keySet(), name);
			assertEquals("minecraft:impossible", criteria.getAsJsonObject("done").get("trigger").getAsString(), name);
			JsonObject display = advancement.getAsJsonObject("display");
			assertEquals("challenge", display.get("frame").getAsString(), name);
			assertTrue(display.get("hidden").getAsBoolean(), name);
		}
	}

	@Test
	void theOthersAreTasksEarnedByHavingTheItem() throws IOException {
		for (String name : NAMES) {
			if (SPECIAL.contains(name)) {
				continue;
			}
			JsonObject advancement = read(DIR.resolve(name + ".json"));
			JsonObject criteria = advancement.getAsJsonObject("criteria");
			assertEquals(Set.of("has"), criteria.keySet(), name);
			assertEquals("minecraft:inventory_changed", criteria.getAsJsonObject("has").get("trigger").getAsString(), name);
			JsonObject display = advancement.getAsJsonObject("display");
			assertFalse(display.has("frame") && !display.get("frame").getAsString().equals("task"), name);
			assertFalse(display.has("hidden") && display.get("hidden").getAsBoolean(), name);
		}
		JsonObject armor = read(DIR.resolve("build_q_armor.json"));
		assertEquals("{\"items\":[{\"items\":[\"good-old-times:quantum_helmet\",\"good-old-times:quantum_chestplate\","
				+ "\"good-old-times:quantum_leggings\",\"good-old-times:quantum_boots\"]}]}",
				armor.getAsJsonObject("criteria").getAsJsonObject("has").getAsJsonObject("conditions").toString());
	}

	@Test
	void everyTitleAndDescriptionIsInBothLanguages() throws IOException {
		for (String lang : List.of("en_us", "pt_br")) {
			JsonObject texts = read(LANG.resolve(lang + ".json"));
			for (String name : Stream.concat(Stream.of("root"), NAMES.stream()).toList()) {
				for (String part : List.of("title", "description")) {
					String key = "advancements.good-old-times.ic2." + name + "." + part;
					assertTrue(texts.has(key), lang + " " + key);
				}
			}
		}
	}
}
