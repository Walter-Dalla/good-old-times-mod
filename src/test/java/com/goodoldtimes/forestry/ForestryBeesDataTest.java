package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BreedingRule;
import com.goodoldtimes.forestry.apiculture.ClimateRule;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the data of the bees written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class ForestryBeesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path BIOME_TAGS = DATA.resolve("tags/worldgen/biome");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	@ParameterizedTest
	@CsvSource({
		"item.good-old-times.bee_queen, Queen, Rainha",
		"item.good-old-times.bee_princess, Princess, Princesa",
		"item.good-old-times.bee_drone, Drone, Zangão",
		"item.good-old-times.scoop, Scoop, Coletor de Abelhas",
		"block.good-old-times.beehive_forest, Forest Hive, Colmeia da Floresta",
		"block.good-old-times.beehive_meadows, Meadows Hive, Colmeia dos Prados",
		"block.good-old-times.beehive_desert, Desert Hive, Colmeia do Deserto",
		"block.good-old-times.beehive_jungle, Jungle Hive, Colmeia da Selva",
		"block.good-old-times.beehive_end, End Hive, Colmeia do End",
		"block.good-old-times.beehive_snow, Snow Hive, Colmeia da Neve"})
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, lang("en_us").get(key).getAsString(), key);
		assertEquals(portuguese, lang("pt_br").get(key).getAsString(), key);
	}

	@ParameterizedTest
	@ValueSource(strings = {"bee_queen", "bee_princess", "bee_drone"})
	void eachKindHasItsThreePictures(String id) throws IOException {
		for (String look : new String[] {"", "_leporine", "_dark"}) {
			JsonObject textures = read(ASSETS.resolve("models/item/" + id + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "item/bee_outline", textures.get("layer0").getAsString());
			assertEquals(NS + "item/" + id + "_body" + look, textures.get("layer1").getAsString());
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"bee_queen", "bee_princess", "bee_drone"})
	void theSpeciesChoosesThePictureAndColoursTheOutline(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals("minecraft:select", model.get("type").getAsString());
		assertEquals(NS + "bee_look", model.get("property").getAsString());
		tinted(id, model.getAsJsonObject("fallback"));
		assertEquals(2, model.getAsJsonArray("cases").size());
		for (JsonElement one : model.getAsJsonArray("cases")) {
			tinted(id + "_" + one.getAsJsonObject().get("when").getAsString(), one.getAsJsonObject().getAsJsonObject("model"));
		}
	}

	/** Only the outline, layer 0, has a colour. */
	private static void tinted(String id, JsonObject model) {
		assertEquals(NS + "item/" + id, model.get("model").getAsString());
		assertEquals("[{\"type\":\"good-old-times:bee\"}]", model.getAsJsonArray("tints").toString());
	}

	@Test
	void everySpeciesHasOneOfTheThreePictures() {
		Map<BeeData.Look, Set<String>> species = new EnumMap<>(BeeData.Look.class);
		BeeTables.SPECIES.values().forEach(row -> species.computeIfAbsent(BeeData.Look.of(row.secondaryColour()), look -> new TreeSet<>()).add(row.id()));
		assertEquals(28, species.get(BeeData.Look.PLAIN).size());
		assertEquals(Set.of("leporine"), species.get(BeeData.Look.LEPORINE));
		assertEquals(Set.of("darkened", "reddened", "omega"), species.get(BeeData.Look.DARK));
	}

	@Test
	void theColoursAreTheOnesTheOriginalDrewFor() {
		assertEquals(Set.of(16777215, 3987287, 2494249),
				BeeTables.SPECIES.values().stream().map(BeeTables.Species::secondaryColour).collect(Collectors.toSet()));
	}

	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void everySpeciesAlleleAndClimateHasItsName(String language) throws IOException {
		Set<String> wanted = new TreeSet<>();
		BeeTables.SPECIES.keySet().forEach(id -> wanted.add("species." + id));
		BeeTables.ALLELES.keySet().forEach(id -> wanted.add("allele." + id));
		assertEquals(32 + 66, wanted.size());
		for (ClimateRule.Temperature level : ClimateRule.Temperature.values()) {
			wanted.add("temperature." + level.name().toLowerCase(Locale.ROOT));
		}
		for (ClimateRule.Humidity level : ClimateRule.Humidity.values()) {
			wanted.add("humidity." + level.name().toLowerCase(Locale.ROOT));
		}
		JsonObject lang = lang(language);
		wanted.removeIf(key -> lang.has("bee.good-old-times." + key) && !lang.get("bee.good-old-times." + key).getAsString().isBlank());
		assertEquals(Set.of(), wanted);
	}

	@Test
	void eachHiveShowsItsOwnFaces() throws IOException {
		for (String kind : BeeTables.HIVES.keySet()) {
			String path = "block/beehive_" + kind;
			JsonObject model = read(ASSETS.resolve("models/" + path + ".json"));
			assertEquals("minecraft:block/cube_bottom_top", model.get("parent").getAsString());
			for (String face : new String[] {"top", "bottom", "side"}) {
				assertEquals(NS + path + "_" + face, model.getAsJsonObject("textures").get(face).getAsString());
			}
			assertEquals(NS + path, read(ASSETS.resolve("items/beehive_" + kind + ".json")).getAsJsonObject("model").get("model").getAsString());
		}
	}

	@Test
	void theTagHasTheThreeKinds() throws IOException {
		assertEquals("[\"good-old-times:bee_queen\",\"good-old-times:bee_princess\",\"good-old-times:bee_drone\"]",
				read(DATA.resolve("tags/item/bees.json")).getAsJsonArray("values").toString());
	}

	@Test
	void theScoopIsSticksAroundWool() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/scoop.json"));
		assertEquals("[\"SWS\",\"SSS\",\" S \"]", recipe.getAsJsonArray("pattern").toString());
		assertEquals("minecraft:stick", recipe.getAsJsonObject("key").get("S").getAsString());
		assertEquals("#minecraft:wool", recipe.getAsJsonObject("key").get("W").getAsString());
		assertEquals(NS + "scoop", recipe.getAsJsonObject("result").get("id").getAsString());
	}

	/** The biomes of 1.2.5 that still exist, by their ids of today, sit in the levels the original gave them. */
	@ParameterizedTest
	@CsvSource({
		"ice_plains, snowy_plains",
		"frozen_river, frozen_river",
		"frozen_ocean, frozen_ocean",
		"taiga, taiga",
		"the_end, the_end",
		"plains, plains",
		"ocean, ocean",
		"beach, beach",
		"extreme_hills, windswept_hills",
		"forest, forest",
		"swampland, swamp",
		"river, river",
		"mushroom_island, mushroom_fields",
		"jungle, jungle",
		"desert, desert",
		"hell, nether_wastes"})
	void anOldBiomeKeepsItsClimate(String old, String today) throws IOException {
		assertEquals(Set.of(level(ClimateRule.temperature125(old))), levelsOf("bee_temperature", today));
		assertEquals(Set.of(level(ClimateRule.humidity125(old))), levelsOf("bee_humidity", today));
	}

	private static String level(Enum<?> level) {
		return level.name().toLowerCase(Locale.ROOT);
	}

	private static Set<String> levelsOf(String axis, String biome) throws IOException {
		Set<String> levels = new TreeSet<>();
		try (Stream<Path> files = Files.list(BIOME_TAGS.resolve(axis))) {
			for (Path file : files.toList()) {
				if (members(file).contains("minecraft:" + biome)) {
					levels.add(file.getFileName().toString().replace(".json", ""));
				}
			}
		}
		return levels;
	}

	@Test
	void bothAxesListTheSameBiomesOnce() throws IOException {
		List<String> temperatures = new ArrayList<>();
		for (ClimateRule.Temperature level : ClimateRule.Temperature.values()) {
			temperatures.addAll(members(BIOME_TAGS.resolve("bee_temperature/" + level(level) + ".json")));
		}
		List<String> humidities = new ArrayList<>();
		for (ClimateRule.Humidity level : ClimateRule.Humidity.values()) {
			humidities.addAll(members(BIOME_TAGS.resolve("bee_humidity/" + level(level) + ".json")));
		}
		assertEquals(68, temperatures.size());
		assertEquals(68, Set.copyOf(temperatures).size());
		assertEquals(temperatures.stream().sorted().toList(), humidities.stream().sorted().toList());
	}

	/** A mutation asks for the biome itself, not for its climate: the badlands are no desert here. */
	@Test
	void theBiomesOfTheMutationsAreTheHeirsOfTheOldOnes() throws IOException {
		Map<String, List<String>> heirs = Map.of(
				"hell", List.of("nether_wastes", "soul_sand_valley", "crimson_forest", "warped_forest", "basalt_deltas"),
				"forest", List.of("forest", "flower_forest", "birch_forest", "old_growth_birch_forest", "dappled_forest", "dark_forest", "pale_garden"),
				"forest_hills", List.of(),
				"desert", List.of("desert"),
				"desert_hills", List.of(),
				"plains", List.of("plains", "sunflower_plains"));
		assertEquals(Set.copyOf(BreedingRule.BIOMES_125), heirs.keySet());
		for (Map.Entry<String, List<String>> heir : heirs.entrySet()) {
			assertEquals(heir.getValue().stream().map(id -> "minecraft:" + id).toList(),
					members(BIOME_TAGS.resolve("bee_biome/" + heir.getKey() + ".json")), heir.getKey());
		}
	}

	/** Tries per chunk and the heights they start at, absolute ones of a world 128 high. */
	@ParameterizedTest
	@CsvSource({
		"forest, 3, 42, 91, is_overworld",
		"jungle, 2, 62, 111, is_overworld",
		"meadows, 1, 42, 91, is_overworld",
		"desert, 2, 42, 91, is_overworld",
		"end, 2, 42, 91, is_end",
		"snow, 2, 42, 91, is_overworld"})
	void eachHiveIsTriedAsOftenAndAsHighAsInTheOriginal(String kind, int tries, int minY, int maxY, String biomes) throws IOException {
		JsonObject placed = read(DATA.resolve("worldgen/placed_feature/beehive_" + kind + ".json"));
		assertEquals(NS + "beehive_" + kind, placed.get("feature").getAsString());
		List<JsonObject> steps = placed.getAsJsonArray("placement").asList().stream().map(JsonElement::getAsJsonObject).toList();
		assertEquals(List.of("minecraft:count", "minecraft:in_square", "minecraft:height_range", "minecraft:biome"),
				steps.stream().map(step -> step.get("type").getAsString()).toList());
		assertEquals(tries, steps.get(0).get("count").getAsInt());
		JsonObject height = steps.get(2).getAsJsonObject("height");
		assertEquals("minecraft:uniform", height.get("type").getAsString());
		assertEquals(minY, height.getAsJsonObject("min_inclusive").get("absolute").getAsInt());
		assertEquals(maxY, height.getAsJsonObject("max_inclusive").get("absolute").getAsInt());

		JsonObject modifier = read(DATA.resolve("fabric/biome_modifier/add_beehive_" + kind + ".json"));
		assertEquals("#minecraft:" + biomes, modifier.get("biomes").getAsString());
		assertEquals("top_layer_modification", modifier.get("step").getAsString());
	}

	private static List<String> members(Path tag) throws IOException {
		return read(tag).getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList();
	}

	private static JsonObject lang(String language) throws IOException {
		return read(LANG.resolve(language + ".json"));
	}

	private static JsonObject read(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
