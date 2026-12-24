package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Forestry gear written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class ForestryGearDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.forestry_bronze_pickaxe", "Forester's Bronze Pickaxe", "Picareta de Bronze do Silvicultor"),
				Arguments.of("item.good-old-times.forestry_bronze_shovel", "Forester's Bronze Shovel", "Pá de Bronze do Silvicultor"),
				Arguments.of("item.good-old-times.broken_bronze_pickaxe", "Broken Bronze Pickaxe", "Picareta de Bronze Quebrada"),
				Arguments.of("item.good-old-times.broken_bronze_shovel", "Broken Bronze Shovel", "Pá de Bronze Quebrada"),
				Arguments.of("item.good-old-times.pickaxe_kit", "Pickaxe Kit", "Kit de Picareta"),
				Arguments.of("item.good-old-times.shovel_kit", "Shovel Kit", "Kit de Pá"),
				Arguments.of("item.good-old-times.carton", "Cardboard Box", "Caixa de Papelão"),
				Arguments.of("item.good-old-times.honeyed_slice", "Honeyed Slice", "Fatia com Mel"),
				Arguments.of("item.good-old-times.honey_pot", "Honey Pot", "Pote de Mel"),
				Arguments.of("item.good-old-times.ambrosia", "Ambrosia", "Ambrosia"),
				Arguments.of("item.good-old-times.short_mead", "Short Mead", "Hidromel"),
				Arguments.of("item.good-old-times.curative_mead", "Curative Mead", "Hidromel Curativo"),
				Arguments.of("item.good-old-times.infuser", "Infuser", "Infusor"),
				Arguments.of("mead.good-old-times.alcohol", "Makes you drunk", "Embriaga"),
				Arguments.of("mead.good-old-times.antidote", "Antidote: %s%%", "Antídoto: %s%%"),
				Arguments.of("infuser.good-old-times.nothing", "Does nothing", "Não faz nada"),
				Arguments.of("infuser.good-old-times.strong", "Always cures", "Sempre cura"),
				Arguments.of("infuser.good-old-times.weak", "May cure", "Pode curar"));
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
				Arguments.of("broken_bronze_pickaxe", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("broken_bronze_shovel", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("pickaxe_kit", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("shovel_kit", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("carton", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("honeyed_slice", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("honey_pot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("ambrosia", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("infuser", "item", "layer0", "minecraft:item/generated"));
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

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("honeyed_slice", "{\"result\": {\"id\": \"good-old-times:honeyed_slice\", \"count\": 4}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DDD\", \"DBD\", \"DDD\"], \"key\": {\"D\": \"good-old-times:honey_drop\", \"B\": \"minecraft:bread\"}}"),
				Arguments.of("honey_pot", "{\"result\": {\"id\": \"good-old-times:honey_pot\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"D D\", \" C \", \"D D\"], \"key\": {\"D\": \"good-old-times:honey_drop\", \"C\": \"good-old-times:wax_capsule\"}}"),
				Arguments.of("ambrosia", "{\"result\": {\"id\": \"good-old-times:ambrosia\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DCD\", \"JJJ\", \"DDD\"], \"key\": {\"D\": \"good-old-times:honeydew\", \"C\": \"good-old-times:wax_capsule\", \"J\": \"good-old-times:royal_jelly\"}}"),
				Arguments.of("infuser", "{\"result\": {\"id\": \"good-old-times:infuser\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"B\", \"I\", \"B\"], \"key\": {\"B\": \"#c:ingots/bronze\", \"I\": \"minecraft:iron_ingot\"}}"),
				Arguments.of("bog_earth_from_water_cell", "{\"result\": {\"id\": \"good-old-times:bog_earth\", \"count\": 8}, \"category\": \"building\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"#Y#\", \"YXY\", \"#Y#\"], \"key\": {\"#\": \"minecraft:dirt\", \"X\": \"good-old-times:water_cell\", \"Y\": \"minecraft:sand\"}}"),
				Arguments.of("forestry_centrifuge/propolis", "{\"type\": \"good-old-times:forestry_centrifuge\", \"ingredient\": \"good-old-times:propolis\", \"products\": [{\"id\": \"good-old-times:sticky_resin\", \"chance\": 100}], \"time\": 20}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	/** Recipe id, the whole file but for the type: of the cardboard, both kits (made in it) and the bronze taken back. */
	static Stream<Arguments> carpenterRecipes() {
		return Stream.of(
				Arguments.of("carton", "{'pattern': [' P ', 'P P', ' P '], 'key': {'P': 'good-old-times:wood_pulp'},"
						+ "'fluid': 'minecraft:water', 'amount': 1000, 'time': 5, 'result': {'id': 'good-old-times:carton', 'count': 2}}"),
				Arguments.of("pickaxe_kit", "{'pattern': ['BBB', ' S ', ' S '], 'key': {'B': '#c:ingots/bronze', 'S': 'good-old-times:impregnated_stick'},"
						+ "'box': 'good-old-times:carton', 'time': 20, 'result': {'id': 'good-old-times:pickaxe_kit'}}"),
				Arguments.of("shovel_kit", "{'pattern': ['B', 'S', 'S'], 'key': {'B': '#c:ingots/bronze', 'S': 'good-old-times:impregnated_stick'},"
						+ "'box': 'good-old-times:carton', 'time': 20, 'result': {'id': 'good-old-times:shovel_kit'}}"),
				Arguments.of("bronze_ingot_from_broken_bronze_pickaxe", "{'pattern': ['X'], 'key': {'X': 'good-old-times:broken_bronze_pickaxe'},"
						+ "'time': 5, 'result': {'id': 'good-old-times:bronze_ingot', 'count': 2}}"),
				Arguments.of("bronze_ingot_from_broken_bronze_shovel", "{'pattern': ['X'], 'key': {'X': 'good-old-times:broken_bronze_shovel'},"
						+ "'time': 5, 'result': {'id': 'good-old-times:bronze_ingot'}}"),
				Arguments.of("humus", "{'pattern': ['###', '#X#', '###'], 'key': {'#': 'minecraft:dirt', 'X': 'good-old-times:mulch'},"
						+ "'fluid': 'minecraft:water', 'amount': 1000, 'time': 5, 'result': {'id': 'good-old-times:humus', 'count': 9}}"),
				Arguments.of("iodine_charge", "{'pattern': ['Z#Z', '#Y#', 'X#X'], 'key': {'#': 'good-old-times:pollen', 'X': 'minecraft:gunpowder',"
						+ "'Y': 'good-old-times:forestry_can', 'Z': 'good-old-times:honey_drop'},"
						+ "'fluid': 'minecraft:water', 'amount': 1000, 'time': 5, 'result': {'id': 'good-old-times:iodine_charge'}}"),
				Arguments.of("dissipation_charge", "{'pattern': ['Z#Z', '#Y#', 'X#X'], 'key': {'#': 'good-old-times:royal_jelly', 'X': 'minecraft:gunpowder',"
						+ "'Y': 'good-old-times:forestry_can', 'Z': 'good-old-times:honeydew'},"
						+ "'fluid': 'minecraft:water', 'amount': 1000, 'time': 5, 'result': {'id': 'good-old-times:dissipation_charge'}}"),
				Arguments.of("ender_pearl", "{'pattern': [' # ', '###', ' # '], 'key': {'#': 'good-old-times:pulsating_mesh'},"
						+ "'time': 100, 'result': {'id': 'minecraft:ender_pearl'}}"));
	}

	@ParameterizedTest
	@MethodSource("carpenterRecipes")
	void carpenterRecipe(String id, String json) throws IOException {
		JsonObject expected = JsonParser.parseString(json.replace('\'', '"')).getAsJsonObject();
		expected.addProperty("type", NS + "forestry_carpenter");
		assertEquals(expected, read(DATA.resolve("good-old-times/recipe/forestry_carpenter/" + id + ".json")), id);
	}

	/** The bench recipes that waited for the bee products: id, the whole file. Eight make the catalyst, and no ninth. */
	static Stream<Arguments> lateRecipes() {
		return Stream.of(
				Arguments.of("catalyst", "{'type': 'minecraft:crafting_shaped', 'pattern': ['CCC', 'FBF'],"
						+ "'key': {'C': 'good-old-times:wax_capsule', 'F': 'good-old-times:forestry_fertilizer', 'B': 'minecraft:bone'}, 'result': {'id': 'good-old-times:catalyst', 'count': 3}}"),
				Arguments.of("catalyst_from_can", "{'type': 'minecraft:crafting_shaped', 'pattern': ['CCC', 'FBF'],"
						+ "'key': {'C': 'good-old-times:forestry_can', 'F': 'good-old-times:forestry_fertilizer', 'B': 'minecraft:bone'}, 'result': {'id': 'good-old-times:catalyst', 'count': 3}}"),
				Arguments.of("catalyst_from_pollen", "{'type': 'minecraft:crafting_shaped', 'pattern': ['CCC', 'FBF'],"
						+ "'key': {'C': 'good-old-times:wax_capsule', 'F': 'good-old-times:pollen', 'B': 'minecraft:bone'}, 'result': {'id': 'good-old-times:catalyst', 'count': 3}}"),
				Arguments.of("catalyst_from_can_and_pollen", "{'type': 'minecraft:crafting_shaped', 'pattern': ['CCC', 'FBF'],"
						+ "'key': {'C': 'good-old-times:forestry_can', 'F': 'good-old-times:pollen', 'B': 'minecraft:bone'}, 'result': {'id': 'good-old-times:catalyst', 'count': 3}}"),
				Arguments.of("catalyst_from_honey", "{'type': 'minecraft:crafting_shaped', 'pattern': ['DDD', 'FCF', 'DDD'],"
						+ "'key': {'D': 'good-old-times:honey_drop', 'F': 'good-old-times:forestry_fertilizer', 'C': 'good-old-times:wax_capsule'}, 'result': {'id': 'good-old-times:catalyst'}}"),
				Arguments.of("catalyst_from_honey_and_can", "{'type': 'minecraft:crafting_shaped', 'pattern': ['DDD', 'FCF', 'DDD'],"
						+ "'key': {'D': 'good-old-times:honey_drop', 'F': 'good-old-times:forestry_fertilizer', 'C': 'good-old-times:forestry_can'}, 'result': {'id': 'good-old-times:catalyst'}}"),
				Arguments.of("catalyst_from_honey_and_pollen", "{'type': 'minecraft:crafting_shaped', 'pattern': ['DDD', 'FCF', 'DDD'],"
						+ "'key': {'D': 'good-old-times:honey_drop', 'F': 'good-old-times:pollen', 'C': 'good-old-times:wax_capsule'}, 'result': {'id': 'good-old-times:catalyst'}}"),
				Arguments.of("catalyst_from_honey_can_and_pollen", "{'type': 'minecraft:crafting_shaped', 'pattern': ['DDD', 'FCF', 'DDD'],"
						+ "'key': {'D': 'good-old-times:honey_drop', 'F': 'good-old-times:pollen', 'C': 'good-old-times:forestry_can'}, 'result': {'id': 'good-old-times:catalyst'}}"),
				Arguments.of("rainmaker", "{'type': 'minecraft:crafting_shaped', 'pattern': ['X#X', '#Y#', 'X#X'],"
						+ "'key': {'#': 'minecraft:glass', 'X': '#c:gears/tin', 'Y': 'good-old-times:hardened_machine'}, 'result': {'id': 'good-old-times:rainmaker'}}"),
				Arguments.of("pipe_waterproof_from_beeswax", "{'type': 'minecraft:crafting_shapeless', 'ingredients': ['good-old-times:beeswax'],"
						+ "'result': {'id': 'good-old-times:pipe_waterproof'}}"));
	}

	@ParameterizedTest
	@MethodSource("lateRecipes")
	void lateRecipe(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json.replace('\'', '"')), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	@Test
	void eightRecipesMakeTheCatalyst() throws IOException {
		try (Stream<Path> files = Files.walk(DATA.resolve("good-old-times/recipe"))) {
			assertEquals(8, files.filter(file -> file.getFileName().toString().startsWith("catalyst")).count());
		}
	}

	/** Both tools are held as tools. */
	@ParameterizedTest
	@ValueSource(strings = {"forestry_bronze_pickaxe", "forestry_bronze_shovel"})
	void toolModel(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/handheld", model.get("parent").getAsString());
		assertEquals(NS + "item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString());
	}

	/** The meads share their two layers; the colour of the drink tells them apart. */
	@ParameterizedTest
	@CsvSource({"short_mead, 15505945", "curative_mead, 12975871"})
	void meadModel(String id, int colour) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(1, model.getAsJsonArray("tints").size());
		assertEquals(0xFF000000 | colour, model.getAsJsonArray("tints").get(0).getAsJsonObject().get("value").getAsInt());
		assertEquals(JsonParser.parseString("{\"layer0\": \"good-old-times:item/mead_base\", \"layer1\": \"good-old-times:item/mead_overlay\"}"),
				read(ASSETS.resolve("models/item/" + id + ".json")).get("textures"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
