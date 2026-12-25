package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Equivalent Exchange 2 elemental items written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2ElementsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.destruction_catalyst", "Destruction Catalyst", "Catalisador de Destruição"),
				Arguments.of("item.good-old-times.hyperkinetic_lens", "Hyperkinetic Lens", "Lente Hipercinética"),
				Arguments.of("item.good-old-times.catalytic_lens", "Catalytic Lens", "Lente Catalítica"),
				Arguments.of("item.good-old-times.evertide_amulet", "Evertide Amulet", "Amuleto da Maré Eterna"),
				Arguments.of("item.good-old-times.volcanite_amulet", "Volcanite Amulet", "Amuleto de Vulcanita"),
				Arguments.of("item.good-old-times.swiftwolfs_rending_gale", "Swiftwolf's Rending Gale", "Vendaval Dilacerante do Lobo Veloz"),
				Arguments.of("item.good-old-times.ring_of_ignition", "Ring of Ignition", "Anel da Ignição"),
				Arguments.of("item.good-old-times.zero_ring", "Zero Ring", "Anel Zero"),
				Arguments.of("entity.good-old-times.hyperkinesis", "Hyperkinesis", "Hipercinese"),
				Arguments.of("entity.good-old-times.water_essence", "Water Essence", "Essência da Água"),
				Arguments.of("entity.good-old-times.lava_essence", "Lava Essence", "Essência da Lava"),
				Arguments.of("entity.good-old-times.wind_essence", "Wind Essence", "Essência do Vento"),
				Arguments.of("entity.good-old-times.pyrokinesis", "Pyrokinesis", "Pirocinese"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Id, folder of its model, texture slot, parent. */
	static Stream<Arguments> models() {
		return Stream.of(
				Arguments.of("destruction_catalyst", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("hyperkinetic_lens", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("catalytic_lens", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("evertide_amulet", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("volcanite_amulet", "item", "layer0", "minecraft:item/generated"));
	}

	@ParameterizedTest
	@MethodSource("models")
	void modelShowsItsOwnTexture(String id, String folder, String slot, String parent) throws IOException {
		String path = NS + folder + "/" + id;
		JsonObject model = read(ASSETS.resolve("models/" + folder + "/" + id + ".json"));
		assertEquals(parent, model.get("parent").getAsString(), id);
		assertEquals(path, model.getAsJsonObject("textures").get(slot).getAsString(), id);
		assertEquals(path, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	@ParameterizedTest
	@ValueSource(strings = {"ring_of_ignition", "zero_ring"})
	void theSecondTextureShowsWhileTheRingIsOn(String id) throws IOException {
		assertSwitch("good-old-times:ee2_active", id, id + "_active", itemModel(id));
	}

	/** One texture for each of flying and pushing, and one for both. */
	@Test
	void theGaleHasATextureForEachPairOfModes() throws IOException {
		String id = "swiftwolfs_rending_gale";
		JsonObject model = itemModel(id);
		assertSwitch("good-old-times:ee2_active", id, id + "_active", model.getAsJsonObject("fallback"));
		assertSwitch("good-old-times:ee2_active", id + "_active_2", id + "_active_3", whenOn("good-old-times:ee2_pushing", model));
	}

	private static JsonObject itemModel(String id) throws IOException {
		return read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
	}

	private static void assertSwitch(String component, String off, String on, JsonObject model) throws IOException {
		assertFlat(on, whenOn(component, model));
		assertFlat(off, model.getAsJsonObject("fallback"));
	}

	private static JsonObject whenOn(String component, JsonObject model) {
		assertEquals("minecraft:component", model.get("property").getAsString());
		assertEquals(component, model.get("component").getAsString());
		assertEquals(1, model.getAsJsonArray("cases").size());
		JsonObject on = model.getAsJsonArray("cases").get(0).getAsJsonObject();
		assertTrue(on.get("when").getAsBoolean());
		return on.getAsJsonObject("model");
	}

	private static void assertFlat(String texture, JsonObject shown) throws IOException {
		assertEquals(NS + "item/" + texture, shown.get("model").getAsString());
		assertEquals(NS + "item/" + texture, read(ASSETS.resolve("models/item/" + texture + ".json"))
				.getAsJsonObject("textures").get("layer0").getAsString());
		assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/good-old-times/textures/item/" + texture + ".png")), texture);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("destruction_catalyst", "{\"result\": {\"id\": \"good-old-times:destruction_catalyst\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"#C#\", \"CFC\", \"#C#\"], \"key\": {\"#\": \"good-old-times:nova_catalyst\", \"C\": \"good-old-times:mobius_fuel\", \"F\": \"minecraft:flint_and_steel\"}}"),
				Arguments.of("hyperkinetic_lens", "{\"result\": {\"id\": \"good-old-times:hyperkinetic_lens\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DDD\", \"MCM\", \"DDD\"], \"key\": {\"D\": \"minecraft:diamond\", \"C\": \"good-old-times:nova_catalyst\", \"M\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("catalytic_lens", "{\"result\": {\"id\": \"good-old-times:catalytic_lens\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DDD\", \"CDL\", \"DDD\"], \"key\": {\"D\": \"good-old-times:dark_matter\", \"C\": \"good-old-times:destruction_catalyst\", \"L\": \"good-old-times:hyperkinetic_lens\"}}"),
				Arguments.of("evertide_amulet", "{\"result\": {\"id\": \"good-old-times:evertide_amulet\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WWW\", \"DDD\", \"WWW\"], \"key\": {\"W\": \"minecraft:water_bucket\", \"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("volcanite_amulet", "{\"result\": {\"id\": \"good-old-times:volcanite_amulet\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LLL\", \"DDD\", \"LLL\"], \"key\": {\"L\": \"minecraft:lava_bucket\", \"D\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("swiftwolfs_rending_gale", "{\"result\": {\"id\": \"good-old-times:swiftwolfs_rending_gale\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DFD\", \"FBF\", \"DFD\"], \"key\": {\"D\": \"good-old-times:dark_matter\", \"F\": \"minecraft:feather\", \"B\": \"good-old-times:iron_band\"}}"),
				Arguments.of("ring_of_ignition", "{\"result\": {\"id\": \"good-old-times:ring_of_ignition\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SFS\", \"DBD\", \"SFS\"], \"key\": {\"S\": \"minecraft:flint_and_steel\", \"F\": \"good-old-times:mobius_fuel\", \"D\": \"good-old-times:dark_matter\", \"B\": \"good-old-times:iron_band\"}}"),
				Arguments.of("zero_ring", "{\"result\": {\"id\": \"good-old-times:zero_ring\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SBS\", \"DRD\", \"SBS\"], \"key\": {\"S\": \"minecraft:snow_block\", \"B\": \"minecraft:snowball\", \"D\": \"good-old-times:dark_matter\", \"R\": \"good-old-times:iron_band\"}}"),
				Arguments.of("water_bucket_from_evertide_amulet", "{\"result\": {\"id\": \"minecraft:water_bucket\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:evertide_amulet\", \"minecraft:bucket\"]}"),
				Arguments.of("lava_bucket_from_volcanite_amulet", "{\"result\": {\"id\": \"minecraft:lava_bucket\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:volcanite_amulet\", \"minecraft:bucket\", \"minecraft:redstone\"]}"),
				Arguments.of("iron_band_from_volcanite_amulet", "{\"result\": {\"id\": \"good-old-times:iron_band\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"III\", \"IVI\", \"III\"], \"key\": {\"I\": \"minecraft:iron_ingot\", \"V\": \"good-old-times:volcanite_amulet\"}}"),
				Arguments.of("ice_from_zero_ring", "{\"result\": {\"id\": \"minecraft:ice\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:zero_ring\", \"minecraft:water_bucket\"]}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
