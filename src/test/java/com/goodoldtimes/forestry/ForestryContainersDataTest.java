package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the data of Forestry's cans and capsules written by {@code runDatagen} and the lang files as
 * plain JSON: the recipes, the item models and the names. No game class is loaded.
 */
class ForestryContainersDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** One shaped recipe: file under {@code recipe/}, pattern rows, key symbol to ingredient, result and count. */
	private record Shaped(String file, List<String> pattern, Map<String, String> key, String result, int count) {
	}

	/** An id path and its name in both languages. */
	private record Name(String path, String english, String portuguese) {
	}

	static final List<Shaped> RECIPES = List.of(
			new Shaped("forestry_can", List.of(" # ", "# #"), Map.of("#", "#c:ingots/tin"), NS + "forestry_can", 12),
			bogEarth("bog_earth_from_water_can", "forestry_can_water"),
			bogEarth("bog_earth_from_wax_capsule", "wax_capsule_water"),
			bogEarth("bog_earth_from_refractory_capsule", "refractory_capsule_water"));

	static final List<Name> LIQUIDS = List.of(
			new Name("seed_oil", "Seed Oil", "Óleo de Sementes"),
			new Name("apple_juice", "Apple Juice", "Suco de Maçã"),
			new Name("honey", "Honey", "Mel"),
			new Name("mead", "Mead", "Hidromel"),
			new Name("milk", "Milk", "Leite"));

	static final List<Name> CONTAINERS = List.of(
			new Name("forestry_can", "Can", "Lata"),
			new Name("forestry_can_water", "Water Can", "Lata de Água"),
			new Name("forestry_can_biomass", "Biomass Can", "Lata de Biomassa"),
			new Name("forestry_can_biofuel", "Biofuel Can", "Lata de Biocombustível"),
			new Name("forestry_can_oil", "Oil Can", "Lata de Óleo"),
			new Name("forestry_can_fuel", "Fuel Can", "Lata de Combustível"),
			new Name("forestry_can_lava", "Lava Can", "Lata de Lava"),
			new Name("forestry_can_seed_oil", "Seed Oil Can", "Lata de Óleo de Sementes"),
			new Name("forestry_can_honey", "Honey Can", "Lata de Mel"),
			new Name("forestry_can_juice", "Apple Juice Can", "Lata de Suco de Maçã"),
			new Name("wax_capsule", "Wax Capsule", "Cápsula de Cera"),
			new Name("wax_capsule_water", "Water Capsule", "Cápsula de Água"),
			new Name("wax_capsule_biomass", "Biomass Capsule", "Cápsula de Biomassa"),
			new Name("wax_capsule_biofuel", "Biofuel Capsule", "Cápsula de Biocombustível"),
			new Name("wax_capsule_oil", "Oil Capsule", "Cápsula de Óleo"),
			new Name("wax_capsule_fuel", "Fuel Capsule", "Cápsula de Combustível"),
			new Name("wax_capsule_seed_oil", "Seed Oil Capsule", "Cápsula de Óleo de Sementes"),
			new Name("wax_capsule_honey", "Honey Capsule", "Cápsula de Mel"),
			new Name("wax_capsule_juice", "Apple Juice Capsule", "Cápsula de Suco de Maçã"),
			new Name("refractory_capsule", "Refractory Capsule", "Cápsula Refratária"),
			new Name("refractory_capsule_water", "Refractory Water Capsule", "Cápsula Refratária de Água"),
			new Name("refractory_capsule_biomass", "Refractory Biomass Capsule", "Cápsula Refratária de Biomassa"),
			new Name("refractory_capsule_biofuel", "Refractory Biofuel Capsule", "Cápsula Refratária de Biocombustível"),
			new Name("refractory_capsule_oil", "Refractory Oil Capsule", "Cápsula Refratária de Óleo"),
			new Name("refractory_capsule_fuel", "Refractory Fuel Capsule", "Cápsula Refratária de Combustível"),
			new Name("refractory_capsule_lava", "Refractory Lava Capsule", "Cápsula Refratária de Lava"),
			new Name("refractory_capsule_seed_oil", "Refractory Seed Oil Capsule", "Cápsula Refratária de Óleo de Sementes"),
			new Name("refractory_capsule_honey", "Refractory Honey Capsule", "Cápsula Refratária de Mel"),
			new Name("refractory_capsule_juice", "Refractory Apple Juice Capsule", "Cápsula Refratária de Suco de Maçã"));

	private static Shaped bogEarth(String file, String container) {
		return new Shaped(file, List.of("#Y#", "YXY", "#Y#"), Map.of("#", "minecraft:dirt", "Y", "minecraft:sand", "X", NS + container),
				NS + "bog_earth", 8);
	}

	@ParameterizedTest
	@FieldSource("RECIPES")
	void shapedRecipe(Shaped expected) throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/" + expected.file() + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(pair -> key.put(pair.getKey(), pair.getValue().getAsString()));
		JsonObject result = json.getAsJsonObject("result");
		Shaped written = new Shaped(expected.file(), json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), key,
				result.get("id").getAsString(), result.has("count") ? result.get("count").getAsInt() : 1);
		assertEquals(expected, written);
	}

	@Test
	void thereAreTwentyNineContainers() {
		assertEquals(29, CONTAINERS.stream().map(Name::path).distinct().count());
	}

	/** Each container is a flat item with its own texture. */
	@ParameterizedTest
	@FieldSource("CONTAINERS")
	void containerIsFlat(Name container) throws IOException {
		String texture = NS + "item/" + container.path();
		JsonObject model = ForestryDataTest.read(ASSETS.resolve("models/item/" + container.path() + ".json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString());
		assertEquals(texture, model.getAsJsonObject("textures").get("layer0").getAsString());
		JsonObject item = ForestryDataTest.read(ASSETS.resolve("items/" + container.path() + ".json"));
		assertEquals(texture, item.getAsJsonObject("model").get("model").getAsString());
	}

	@ParameterizedTest
	@FieldSource("LIQUIDS")
	void liquidIsNamedInBothLangFiles(Name liquid) throws IOException {
		assertNamed("fluid.good-old-times." + liquid.path(), liquid);
	}

	@ParameterizedTest
	@FieldSource("CONTAINERS")
	void containerIsNamedInBothLangFiles(Name container) throws IOException {
		assertNamed("item.good-old-times." + container.path(), container);
	}

	private static void assertNamed(String key, Name name) throws IOException {
		assertEquals(name.english(), ForestryDataTest.read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(name.portuguese(), ForestryDataTest.read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}
}
