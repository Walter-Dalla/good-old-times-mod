package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.forestry.factory.LiquidContainers;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Forestry bee products written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class ForestryBeeProductsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.honey_comb", "Honey Comb", "Favo de Mel"),
				Arguments.of("item.good-old-times.cocoa_comb", "Cocoa Comb", "Favo de Cacau"),
				Arguments.of("item.good-old-times.simmering_comb", "Simmering Comb", "Favo Fervente"),
				Arguments.of("item.good-old-times.stringy_comb", "Stringy Comb", "Favo Fibroso"),
				Arguments.of("item.good-old-times.frozen_comb", "Frozen Comb", "Favo Congelado"),
				Arguments.of("item.good-old-times.dripping_comb", "Dripping Comb", "Favo Gotejante"),
				Arguments.of("item.good-old-times.silky_comb", "Silky Comb", "Favo Sedoso"),
				Arguments.of("item.good-old-times.parched_comb", "Parched Comb", "Favo Ressecado"),
				Arguments.of("item.good-old-times.mysterious_comb", "Mysterious Comb", "Favo Misterioso"),
				Arguments.of("item.good-old-times.irradiated_comb", "Irradiated Comb", "Favo Irradiado"),
				Arguments.of("item.good-old-times.powdery_comb", "Powdery Comb", "Favo Poeirento"),
				Arguments.of("item.good-old-times.reddened_comb", "Reddened Comb", "Favo Avermelhado"),
				Arguments.of("item.good-old-times.darkened_comb", "Darkened Comb", "Favo Escurecido"),
				Arguments.of("item.good-old-times.omega_comb", "Omega Comb", "Favo Ômega"),
				Arguments.of("item.good-old-times.wheaten_comb", "Wheaten Comb", "Favo de Trigo"),
				Arguments.of("item.good-old-times.honey_drop", "Honey Drop", "Gota de Mel"),
				Arguments.of("item.good-old-times.charged_drop", "Charged Drop", "Gota Carregada"),
				Arguments.of("item.good-old-times.omega_drop", "Omega Drop", "Gota Ômega"),
				Arguments.of("item.good-old-times.propolis", "Propolis", "Própolis"),
				Arguments.of("item.good-old-times.sticky_propolis", "Sticky Propolis", "Própolis Pegajosa"),
				Arguments.of("item.good-old-times.pulsating_propolis", "Pulsating Propolis", "Própolis Pulsante"),
				Arguments.of("item.good-old-times.silky_propolis", "Silky Propolis", "Própolis Sedosa"),
				Arguments.of("item.good-old-times.pollen", "Pollen", "Pólen"),
				Arguments.of("item.good-old-times.crystalline_pollen", "Crystalline Pollen", "Pólen Cristalino"),
				Arguments.of("item.good-old-times.beeswax", "Beeswax", "Cera de Abelha"),
				Arguments.of("item.good-old-times.refractory_wax", "Refractory Wax", "Cera Refratária"),
				Arguments.of("item.good-old-times.honeydew", "Honeydew", "Melada"),
				Arguments.of("item.good-old-times.royal_jelly", "Royal Jelly", "Geleia Real"),
				Arguments.of("item.good-old-times.phosphor", "Phosphor", "Fósforo"),
				Arguments.of("item.good-old-times.pulsating_dust", "Pulsating Dust", "Pó Pulsante"),
				Arguments.of("item.good-old-times.pulsating_mesh", "Pulsating Mesh", "Malha Pulsante"),
				Arguments.of("item.good-old-times.silk_wisp", "Silk Wisp", "Fiapo de Seda"),
				Arguments.of("item.good-old-times.woven_silk", "Woven Silk", "Tecido de Seda"));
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
				Arguments.of("beeswax", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("refractory_wax", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("honeydew", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("royal_jelly", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("phosphor", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("pulsating_dust", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("pulsating_mesh", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silk_wisp", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("woven_silk", "item", "layer0", "minecraft:item/generated"));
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

	/** Id, shared model, the tint of each layer. The combs are the two colours of the original, per comb. */
	static Stream<Arguments> layered() {
		return Stream.of(
				Arguments.of("honey_comb", "comb", new int[] {15258986, 16752939}),
				Arguments.of("cocoa_comb", "comb", new int[] {6766614, 16758315}),
				Arguments.of("simmering_comb", "comb", new int[] {9967897, 16758315}),
				Arguments.of("stringy_comb", "comb", new int[] {13155943, 12429630}),
				Arguments.of("frozen_comb", "comb", new int[] {16383999, 8114616}),
				Arguments.of("dripping_comb", "comb", new int[] {14448147, 16776960}),
				Arguments.of("silky_comb", "comb", new int[] {5277959, 14548736}),
				Arguments.of("parched_comb", "comb", new int[] {14466579, 16776960}),
				Arguments.of("mysterious_comb", "comb", new int[] {1447446, 14719487}),
				Arguments.of("irradiated_comb", "comb", new int[] {15400947, 15662848}),
				Arguments.of("powdery_comb", "comb", new int[] {15000804, 16777215}),
				Arguments.of("reddened_comb", "comb", new int[] {4915200, 6422759}),
				Arguments.of("darkened_comb", "comb", new int[] {3487029, 3402699}),
				Arguments.of("omega_comb", "comb", new int[] {1644825, 7196662}),
				Arguments.of("wheaten_comb", "comb", new int[] {16711567, 16777215}),
				Arguments.of("honey_drop", "drop", new int[] {15512621, 15255572}),
				Arguments.of("charged_drop", "drop", new int[] {8389893, 10225415}),
				Arguments.of("omega_drop", "drop", new int[] {1644825, 4885671}),
				Arguments.of("pollen", "pollen", new int[] {10652197, 10652197}),
				Arguments.of("crystalline_pollen", "pollen", new int[] {16777215, 12975871}),
				Arguments.of("propolis", "propolis", new int[] {12956238}),
				Arguments.of("sticky_propolis", "propolis", new int[] {13012567}),
				Arguments.of("pulsating_propolis", "propolis", new int[] {2936241}),
				Arguments.of("silky_propolis", "propolis", new int[] {14548736}));
	}

	@ParameterizedTest
	@MethodSource("layered")
	void layeredItemHasItsModelAndTints(String id, String model, int[] colours) throws IOException {
		JsonObject item = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "item/" + model, item.get("model").getAsString(), id);
		int[] tints = item.getAsJsonArray("tints").asList().stream()
				.mapToInt(tint -> tint.getAsJsonObject().get("value").getAsInt() & 0xFFFFFF).toArray();
		assertArrayEquals(colours, tints, id);
		JsonObject textures = read(ASSETS.resolve("models/item/" + model + ".json")).getAsJsonObject("textures");
		assertEquals(colours.length, textures.size(), id);
	}

	/** The squeezer's recipes of this part: every filled capsule besides the bee products themselves. */
	@Test
	void everyFilledCapsuleIsSqueezedBackIntoLiquidAndWax() throws IOException {
		int capsules = 0;
		for (LiquidContainers.Row row : LiquidContainers.ROWS) {
			String wax = row.empty().equals(NS + "wax_capsule") ? "beeswax"
					: row.empty().equals(NS + "refractory_capsule") ? "refractory_wax" : null;
			if (wax == null) {
				continue;
			}
			capsules++;
			String name = row.filled().substring(NS.length());
			assertEquals(JsonParser.parseString("""
					{"type": "good-old-times:forestry_squeezer", "ingredients": [{"ingredient": "%s"}], "time": 10,
					"fluid": "%s", "amount": 1000, "remnant": {"id": "good-old-times:%s"}, "chance": 10}"""
					.formatted(row.filled(), row.fluid(), wax)),
					read(DATA.resolve("good-old-times/recipe/forestry_squeezer/" + name + ".json")), name);
		}
		assertEquals(17, capsules);
	}

	/** The irradiated comb is used up for nothing, and no recipe of the centrifuge names an unknown item. */
	@Test
	void centrifugeHasSeventeenRecipesWithRegisteredProducts() throws IOException {
		String ids = Files.readString(Path.of("docs/modpack/ids.md"));
		List<Path> files;
		try (Stream<Path> found = Files.list(DATA.resolve("good-old-times/recipe/forestry_centrifuge"))) {
			files = found.toList();
		}
		assertEquals(17, files.size());
		for (Path file : files) {
			JsonArray products = read(file).getAsJsonArray("products");
			assertEquals(file.endsWith("irradiated_comb.json"), products.isEmpty(), file.toString());
			for (JsonElement product : products) {
				String id = product.getAsJsonObject().get("id").getAsString();
				assertTrue(id.startsWith("minecraft:") || ids.contains("| `" + id + "` | item |"), id);
			}
		}
	}

	/** Bench recipe id, the whole file: the shapes of the original's crafting table. */
	static Stream<Arguments> benchRecipes() {
		return Stream.of(
				Arguments.of("pulsating_mesh", "{\"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"P P\", \" P \", \"P P\"], "
						+ "\"key\": {\"P\": \"good-old-times:pulsating_propolis\"}, \"result\": {\"id\": \"good-old-times:pulsating_mesh\"}}"),
				Arguments.of("wax_capsule", "{\"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WWW\"], "
						+ "\"key\": {\"W\": \"good-old-times:beeswax\"}, \"result\": {\"id\": \"good-old-times:wax_capsule\", \"count\": 2}}"),
				Arguments.of("refractory_capsule", "{\"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WWW\"], "
						+ "\"key\": {\"W\": \"good-old-times:refractory_wax\"}, \"result\": {\"id\": \"good-old-times:refractory_capsule\", \"count\": 2}}"),
				Arguments.of("bituminous_peat", "{\"type\": \"minecraft:crafting_shaped\", \"pattern\": [\" A \", \"TPT\", \" A \"], "
						+ "\"key\": {\"A\": \"good-old-times:ash\", \"T\": \"good-old-times:peat\", \"P\": \"good-old-times:propolis\"}, \"result\": {\"id\": \"good-old-times:bituminous_peat\"}}"),
				Arguments.of("torch_from_beeswax", "{\"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"W\", \"W\", \"S\"], "
						+ "\"key\": {\"W\": \"good-old-times:beeswax\", \"S\": \"minecraft:stick\"}, \"result\": {\"id\": \"minecraft:torch\", \"count\": 2}}"),
				Arguments.of("slime_ball_from_propolis", "{\"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"PLP\", \"PLP\", \"PLP\"], "
						+ "\"key\": {\"P\": \"good-old-times:propolis\", \"L\": \"good-old-times:pollen\"}, \"result\": {\"id\": \"minecraft:slime_ball\"}}"),
				Arguments.of("glistering_melon_slice_from_honey_drop", "{\"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DHD\", \"DMD\", \"DHD\"], "
						+ "\"key\": {\"D\": \"good-old-times:honey_drop\", \"H\": \"good-old-times:honeydew\", \"M\": \"minecraft:melon_slice\"}, \"result\": {\"id\": \"minecraft:glistering_melon_slice\"}}"),
				Arguments.of("string_from_silk_wisp", "{\"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"S\", \"S\", \"S\"], "
						+ "\"key\": {\"S\": \"good-old-times:silk_wisp\"}, \"result\": {\"id\": \"minecraft:string\"}}"));
	}

	@ParameterizedTest
	@MethodSource("benchRecipes")
	void benchRecipeIsWrittenWhole(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	/**
	 * Input, time in work steps and the products as "item chance" or "item chance count", from the
	 * centrifuge of the original. An item without a namespace is one of the mod's.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"honey_comb         |  20 | beeswax 100, honey_drop 90",
			"cocoa_comb         |  20 | beeswax 100, minecraft:cocoa_beans 50",
			"simmering_comb     |  20 | refractory_wax 100, phosphor 90",
			"stringy_comb       |  20 | propolis 100, honey_drop 40",
			"frozen_comb        |  20 | beeswax 80, honey_drop 70, minecraft:snowball 20, crystalline_pollen 20",
			"dripping_comb      |  20 | honeydew 100, honey_drop 40",
			"silky_comb         |  20 | honey_drop 100, silky_propolis 80",
			"parched_comb       |  20 | beeswax 100, honey_drop 90",
			"mysterious_comb    |  20 | honey_drop 40, pulsating_propolis 100",
			"irradiated_comb    |  20 | ''",
			"powdery_comb       |  20 | honey_drop 20, beeswax 20, minecraft:gunpowder 90",
			"reddened_comb      |  80 | charged_drop 100 2",
			"darkened_comb      |  80 | charged_drop 100",
			"omega_comb         | 400 | omega_drop 100",
			"wheaten_comb       |  20 | honey_drop 20, beeswax 20, minecraft:wheat 80",
			"silky_propolis     |   5 | silk_wisp 50, propolis 50"})
	void centrifugeRecipeIsWrittenWhole(String input, int time, String products) throws IOException {
		JsonArray expected = new JsonArray();
		for (String product : products.isEmpty() ? new String[0] : products.split(", ")) {
			String[] parts = product.split(" ");
			JsonObject one = new JsonObject();
			one.addProperty("id", parts[0].contains(":") ? parts[0] : NS + parts[0]);
			one.addProperty("chance", Integer.parseInt(parts[1]));
			if (parts.length > 2) {
				one.addProperty("count", Integer.parseInt(parts[2]));
			}
			expected.add(one);
		}
		JsonObject recipe = new JsonObject();
		recipe.addProperty("type", NS + "forestry_centrifuge");
		recipe.addProperty("ingredient", NS + input);
		recipe.addProperty("time", time);
		recipe.add("products", expected);
		assertEquals(recipe, read(DATA.resolve("good-old-times/recipe/forestry_centrifuge/" + input + ".json")), input);
	}

	/** Recipe type and id, the whole file apart from its type. The capsules have their own test. */
	static Stream<Arguments> machineRecipes() {
		return Stream.of(
				Arguments.of("forestry_squeezer", "honey_drop", """
						{"ingredients": [{"ingredient": "good-old-times:honey_drop"}], "time": 10, "fluid": "good-old-times:honey",
						"amount": 100, "remnant": {"id": "good-old-times:propolis"}, "chance": 5}"""),
				Arguments.of("forestry_squeezer", "honeydew", """
						{"ingredients": [{"ingredient": "good-old-times:honeydew"}], "time": 10, "fluid": "good-old-times:honey",
						"amount": 100}"""),
				Arguments.of("forestry_squeezer", "phosphor_with_cobblestone", """
						{"ingredients": [{"ingredient": "good-old-times:phosphor", "count": 2}, {"ingredient": "minecraft:cobblestone"}],
						"time": 10, "fluid": "minecraft:lava", "amount": 1600}"""),
				Arguments.of("forestry_squeezer", "phosphor_with_sand", """
						{"ingredients": [{"ingredient": "good-old-times:phosphor", "count": 2}, {"ingredient": "minecraft:sand"}],
						"time": 10, "fluid": "minecraft:lava", "amount": 2000}"""),
				Arguments.of("forestry_squeezer", "phosphor_with_dirt", """
						{"ingredients": [{"ingredient": "good-old-times:phosphor", "count": 2}, {"ingredient": "minecraft:dirt"}],
						"time": 10, "fluid": "minecraft:lava", "amount": 1600}"""),
				Arguments.of("forestry_fermenter", "honeydew_with_honey", """
						{"ingredient": "good-old-times:honeydew", "value": 500, "modifier": 1.0, "fluid": "good-old-times:honey",
						"result": "good-old-times:mead"}"""),
				Arguments.of("forestry_carpenter", "woven_silk", """
						{"pattern": ["###", "###", "###"], "key": {"#": "good-old-times:silk_wisp"},
						"result": {"id": "good-old-times:woven_silk"}, "fluid": "minecraft:water", "amount": 500, "time": 10}"""));
	}

	@ParameterizedTest
	@MethodSource("machineRecipes")
	void machineRecipeIsWrittenWhole(String type, String id, String json) throws IOException {
		JsonObject expected = JsonParser.parseString(json).getAsJsonObject();
		expected.addProperty("type", NS + type);
		assertEquals(expected, read(DATA.resolve("good-old-times/recipe/" + type + "/" + id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
