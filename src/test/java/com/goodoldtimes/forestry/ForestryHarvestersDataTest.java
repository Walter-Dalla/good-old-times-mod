package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

/**
 * Reads the data of Forestry's nine harvesters written by {@code runDatagen} and the lang files as
 * plain JSON. No game class is loaded.
 */
class ForestryHarvestersDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	private static final List<String> HARVESTERS = List.of("logger", "combine", "pumpkin_harvester", "turbary", "cacti_harvester",
			"mushroom_picker", "sugar_cane_harvester", "infernal_combine", "rubber_harvester");

	/** One shaped recipe as written: pattern rows, key symbol to ingredient, result and count. */
	private record Shaped(List<String> pattern, Map<String, String> key, String result, int count) {
	}

	private static Shaped shaped(String id) throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), id);
		return new Shaped(json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(),
				strings(json.getAsJsonObject("key")), json.getAsJsonObject("result").get("id").getAsString(), count(json));
	}

	private static int count(JsonObject recipe) {
		JsonObject result = recipe.getAsJsonObject("result");
		return result.has("count") ? result.get("count").getAsInt() : 1;
	}

	private static Map<String, String> strings(JsonObject json) {
		Map<String, String> strings = new TreeMap<>();
		json.entrySet().forEach(pair -> strings.put(pair.getKey(), pair.getValue().getAsString()));
		return strings;
	}

	private static Set<String> tag(Path file) throws IOException {
		Set<String> values = new TreeSet<>();
		ForestryDataTest.read(file).getAsJsonArray("values").forEach(value -> values.add(value.getAsString()));
		return values;
	}

	/** One model for the one state, with a sprite that exists on each face; the block drops itself to a pickaxe. */
	@Test
	void nineHarvestersWithSixFacesAndLoot() throws IOException {
		Set<String> mineable = tag(Path.of("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json"));
		for (String id : HARVESTERS) {
			String model = NS + "block/" + id;
			JsonObject variants = ForestryDataTest.read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
			assertEquals(Set.of(""), variants.keySet(), id);
			assertEquals(Map.of("model", model), strings(variants.getAsJsonObject("")), id);
			assertEquals(model, ForestryDataTest.read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model")
					.getAsString());

			JsonObject cube = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + ".json"));
			assertEquals("minecraft:block/cube", cube.get("parent").getAsString(), id);
			Map<String, String> textures = strings(cube.getAsJsonObject("textures"));
			assertEquals(Map.of("up", model + "_top", "down", model + "_bottom", "north", model + "_north", "south", model + "_south",
					"west", model + "_west", "east", model + "_east", "particle", model + "_bottom"), textures);
			for (String texture : textures.values()) {
				assertTrue(Files.isRegularFile(TEXTURES.resolve(texture.substring(NS.length()) + ".png")), texture);
			}

			JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
			assertEquals(1, pools.size(), id);
			JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
			assertEquals(1, entries.size(), id);
			assertEquals(NS + id, entries.get(0).getAsJsonObject().get("name").getAsString());
			assertTrue(mineable.contains(NS + id), id + " is not mined with a pickaxe");
		}
	}

	@Test
	void harvestersAreHoly() throws IOException {
		Set<String> missing = new TreeSet<>();
		HARVESTERS.forEach(id -> missing.add(NS + id));
		missing.removeAll(tag(DATA.resolve("tags/block/planter_holy.json")));
		assertEquals(Set.of(), missing);
	}

	@Test
	void harvesterNames() throws IOException {
		names("en_us", List.of("Logger", "Combine", "Pumpkin Harvester", "Turbary", "Cacti Harvester", "Mushroom Picker",
				"Sugar Cane Harvester", "Infernal Combine", "Rubber Harvester"));
		names("pt_br", List.of("Lenhador", "Colheitadeira", "Colhedor de Abóboras", "Turfeira", "Colhedor de Cactos",
				"Colhedor de Cogumelos", "Colhedor de Cana-de-Açúcar", "Colheitadeira Infernal", "Colhedor de Borracha"));
	}

	private static void names(String language, List<String> expected) throws IOException {
		JsonObject json = ForestryDataTest.read(LANG.resolve(language + ".json"));
		assertEquals(expected, HARVESTERS.stream().map(id -> json.get("block.good-old-times." + id).getAsString()).toList());
	}

	/** Glass on the four sides of a sturdy machine or of a logger, and what each one takes in the corners. */
	@Test
	void harvesterRecipes() throws IOException {
		String machine = NS + "sturdy_machine";
		String logger = NS + "logger";
		Map<String, Shaped> expected = new TreeMap<>();
		expected.put("logger", sameCorners("logger", machine, "minecraft:diamond"));
		expected.put("combine", sameCorners("combine", machine, "#c:ingots/iron"));
		expected.put("turbary", sameCorners("turbary", machine, "minecraft:clay_ball"));
		expected.put("cacti_harvester", sameCorners("cacti_harvester", logger, "minecraft:cactus"));
		expected.put("sugar_cane_harvester", sameCorners("sugar_cane_harvester", logger, "minecraft:sugar_cane"));
		expected.put("infernal_combine", sameCorners("infernal_combine", logger, "minecraft:nether_wart"));
		expected.put("pumpkin_harvester", new Shaped(List.of("Z#X", "#Y#", "X#Z"), new TreeMap<>(Map.of("#", "minecraft:glass",
				"X", "minecraft:pumpkin", "Z", "minecraft:melon", "Y", logger)), NS + "pumpkin_harvester", 1));
		expected.put("mushroom_picker", new Shaped(List.of("X#Z", "#Y#", "Z#X"), new TreeMap<>(Map.of("#", "minecraft:glass",
				"X", "minecraft:brown_mushroom", "Z", "minecraft:red_mushroom", "Y", logger)), NS + "mushroom_picker", 1));
		Map<String, Shaped> written = new TreeMap<>();
		for (String id : expected.keySet()) {
			written.put(id, shaped(id));
		}
		assertEquals(expected, written);
	}

	private static Shaped sameCorners(String id, String centre, String corner) {
		return new Shaped(List.of("X#X", "#Y#", "X#X"), new TreeMap<>(Map.of("#", "minecraft:glass", "X", corner, "Y", centre)), NS + id, 1);
	}

	@Test
	void rubberHarvesterOnlyConvertsToALogger() throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/logger_from_rubber_harvester.json"));
		assertEquals("minecraft:crafting_shapeless", json.get("type").getAsString());
		assertEquals(List.of(NS + "rubber_harvester"), json.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsString).toList());
		assertEquals(NS + "logger", json.getAsJsonObject("result").get("id").getAsString());
		assertEquals(1, count(json));

		Set<String> naming = new TreeSet<>();
		try (Stream<Path> recipes = Files.list(DATA.resolve("recipe"))) {
			for (Path recipe : recipes.toList()) {
				if (Files.isRegularFile(recipe) && Files.readString(recipe).contains("\"" + NS + "rubber_harvester\"")) {
					naming.add(recipe.getFileName().toString());
				}
			}
		}
		assertEquals(Set.of("logger_from_rubber_harvester.json"), naming);
	}
}
