package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower materials written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerMaterialsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.red_alloy_ingot", "Red Alloy Ingot", "Lingote de Liga Vermelha"),
				Arguments.of("item.good-old-times.blue_alloy_ingot", "Blue Alloy Ingot", "Lingote de Liga Azul"),
				Arguments.of("item.good-old-times.brass_ingot", "Brass Ingot", "Lingote de Latão"),
				Arguments.of("item.good-old-times.silicon_boule", "Silicon Boule", "Tarugo de Silício"),
				Arguments.of("item.good-old-times.silicon_wafer", "Silicon Wafer", "Pastilha de Silício"),
				Arguments.of("item.good-old-times.blue_doped_wafer", "Blue-Doped Wafer", "Pastilha Dopada Azul"),
				Arguments.of("item.good-old-times.red_doped_wafer", "Red-Doped Wafer", "Pastilha Dopada Vermelha"),
				Arguments.of("item.good-old-times.tinplate", "Tinplate", "Folha de Flandres"),
				Arguments.of("item.good-old-times.fine_copper_wire", "Fine Copper Wire", "Fio Fino de Cobre"),
				Arguments.of("item.good-old-times.fine_iron_wire", "Fine Iron Wire", "Fio Fino de Ferro"),
				Arguments.of("item.good-old-times.copper_coil", "Copper Coil", "Bobina de Cobre"),
				Arguments.of("item.good-old-times.blulectric_motor", "Blulectric Motor", "Motor Bluelétrico"),
				Arguments.of("item.good-old-times.silver_nugget", "Silver Nugget", "Pepita de Prata"),
				Arguments.of("item.good-old-times.tin_nugget", "Tin Nugget", "Pepita de Estanho"));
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
				Arguments.of("red_alloy_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("blue_alloy_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("brass_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silicon_boule", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silicon_wafer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("blue_doped_wafer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("red_doped_wafer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("tinplate", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("fine_copper_wire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("fine_iron_wire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("copper_coil", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("blulectric_motor", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silver_nugget", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("tin_nugget", "item", "layer0", "minecraft:item/generated"));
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

	private static final List<String> COLOURS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

	@Test
	void sixteenLumarRecipesTakeRedstoneTwoDyesAndGlowstoneForTwo() throws IOException {
		assertEquals(16, COLOURS.size());
		for (String colour : COLOURS) {
			JsonObject recipe = read(DATA.resolve("recipe/" + colour + "_lumar.json"));
			assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString(), colour);
			assertEquals(List.of("minecraft:redstone", "#c:dyes/" + colour, "#c:dyes/" + colour, "minecraft:glowstone_dust"),
					recipe.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsString).toList(), colour);
			assertEquals(NS + colour + "_lumar", recipe.getAsJsonObject("result").get("id").getAsString(), colour);
			assertEquals(2, recipe.getAsJsonObject("result").get("count").getAsInt(), colour);
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
			"blue", "brown", "green", "red", "black"})
	void lumarHasModelAndNames(String colour) throws IOException {
		String id = colour + "_lumar";
		assertEquals(NS + "item/" + id,
				read(ASSETS.resolve("models/item/" + id + ".json")).getAsJsonObject("textures").get("layer0").getAsString(), id);
		assertTrue(read(LANG.resolve("en_us.json")).has("item.good-old-times." + id), id);
		assertTrue(read(LANG.resolve("pt_br.json")).has("item.good-old-times." + id), id);
	}

	/** Tag file under {@code c/tags/item}, its values. */
	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("ingots/red_alloy.json", List.of(NS + "red_alloy_ingot")),
				Arguments.of("ingots/blue_alloy.json", List.of(NS + "blue_alloy_ingot")),
				Arguments.of("ingots/brass.json", List.of(NS + "brass_ingot")),
				Arguments.of("nuggets/silver.json", List.of(NS + "silver_nugget")),
				Arguments.of("nuggets/tin.json", List.of(NS + "tin_nugget")),
				Arguments.of("nuggets.json", List.of(NS + "silver_nugget", NS + "tin_nugget")));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagFileListsItsItems(String file, List<String> values) throws IOException {
		assertEquals(values, read(Path.of("src/main/generated/data/c/tags/item").resolve(file)).getAsJsonArray("values").asList().stream()
				.map(JsonElement::getAsString).toList(), file);
	}

	@Test
	void ingotsTagGainsTheThreeAlloyIngots() throws IOException {
		List<String> values = read(Path.of("src/main/generated/data/c/tags/item/ingots.json")).getAsJsonArray("values").asList().stream()
				.map(JsonElement::getAsString).toList();
		assertTrue(values.containsAll(List.of(NS + "red_alloy_ingot", NS + "blue_alloy_ingot", NS + "brass_ingot")), values.toString());
	}

	@ParameterizedTest
	@ValueSource(strings = {"silver", "tin"})
	void nuggetRecipesGoBothWays(String metal) throws IOException {
		JsonObject split = read(DATA.resolve("recipe/" + metal + "_nugget.json"));
		assertEquals("minecraft:crafting_shapeless", split.get("type").getAsString(), metal);
		assertEquals(List.of("#c:ingots/" + metal),
				split.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsString).toList(), metal);
		assertEquals(NS + metal + "_nugget", split.getAsJsonObject("result").get("id").getAsString(), metal);
		assertEquals(9, split.getAsJsonObject("result").get("count").getAsInt(), metal);
		JsonObject join = read(DATA.resolve("recipe/" + metal + "_ingot_from_nuggets.json"));
		assertEquals("minecraft:crafting_shaped", join.get("type").getAsString(), metal);
		assertEquals(List.of("NNN", "NNN", "NNN"),
				join.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), metal);
		assertEquals("#c:nuggets/" + metal, join.getAsJsonObject("key").get("N").getAsString(), metal);
		assertEquals(NS + metal + "_ingot", join.getAsJsonObject("result").get("id").getAsString(), metal);
	}

	@ParameterizedTest
	@MethodSource("tagNames")
	void bothLanguagesHaveTheTagName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	static Stream<Arguments> tagNames() {
		return Stream.of(
				Arguments.of("tag.item.c.ingots.red_alloy", "Red Alloy Ingots", "Lingotes de Liga Vermelha"),
				Arguments.of("tag.item.c.ingots.blue_alloy", "Blue Alloy Ingots", "Lingotes de Liga Azul"),
				Arguments.of("tag.item.c.ingots.brass", "Brass Ingots", "Lingotes de Latão"),
				Arguments.of("tag.item.c.nuggets.silver", "Silver Nuggets", "Pepitas de Prata"),
				Arguments.of("tag.item.c.nuggets.tin", "Tin Nuggets", "Pepitas de Estanho"));
	}

	@Test
	void twentyEightItemModelsOfTheLaneExist() throws IOException {
		long count;
		try (Stream<Path> files = Files.list(ASSETS.resolve("items"))) {
			count = files.map(file -> file.getFileName().toString()).filter(RedPowerMaterialsDataTest::ofThisLane).count();
		}
		assertEquals(28, count);
	}

	private static boolean ofThisLane(String file) {
		return file.endsWith("_lumar.json") || List.of("red_alloy_ingot", "blue_alloy_ingot", "brass_ingot", "silicon_boule",
				"silicon_wafer", "blue_doped_wafer", "red_doped_wafer", "tinplate", "fine_copper_wire", "fine_iron_wire",
				"silver_nugget", "tin_nugget").contains(file.substring(0, file.length() - ".json".length()));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
