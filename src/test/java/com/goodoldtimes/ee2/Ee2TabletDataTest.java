package com.goodoldtimes.ee2;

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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of the transmutation tablet of Equivalent Exchange 2 written by {@code runDatagen} and the lang files as
 * plain files. No game class is loaded.
 */
class Ee2TabletDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	private static final String TABLET = "transmutation_tablet";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.transmutation_tablet", "Transmutation Tablet", "Mesa de Transmutação"),
				Arguments.of("item.good-old-times.portable_transmutation_tablet", "Portable Transmutation Tablet", "Mesa de Transmutação Portátil"),
				Arguments.of("item.good-old-times.alchemical_tome", "Alchemical Tome", "Tomo Alquímico"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	@ParameterizedTest
	@ValueSource(strings = {"portable_transmutation_tablet", "alchemical_tome"})
	void itemShowsItsOwnTexture(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString(), id);
		assertEquals(NS + "item/" + id, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	/** A plate a fifth of a block high, over the whole base, with a texture for the top, one for the sides and one for the bottom. */
	@Test
	void blockIsAPlate() throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/" + TABLET + ".json"));
		JsonArray elements = model.getAsJsonArray("elements");
		assertEquals(1, elements.size());
		JsonObject plate = elements.get(0).getAsJsonObject();
		assertEquals(numbers(0, 0, 0), plate.get("from"));
		assertEquals(numbers(16, 3.2, 16), plate.get("to"));
		for (String side : List.of("top", "side", "bottom")) {
			String texture = "block/" + TABLET + "_" + side;
			assertEquals(NS + texture, model.getAsJsonObject("textures").get(side).getAsString());
			assertTrue(Files.isRegularFile(TEXTURES.resolve(texture + ".png")), texture);
		}
		JsonObject faces = plate.getAsJsonObject("faces");
		assertEquals("#top", faces.getAsJsonObject("up").get("texture").getAsString());
		assertEquals("#bottom", faces.getAsJsonObject("down").get("texture").getAsString());
		for (String side : List.of("north", "south", "west", "east")) {
			assertEquals("#side", faces.getAsJsonObject(side).get("texture").getAsString(), side);
		}
		String id = NS + "block/" + TABLET;
		assertEquals(id, read(ASSETS.resolve("items/" + TABLET + ".json")).getAsJsonObject("model").get("model").getAsString());
		assertEquals(id, read(ASSETS.resolve("blockstates/" + TABLET + ".json")).getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString());
	}

	@Test
	void blockDropsItselfToAnyPickaxe() throws IOException {
		JsonArray pools = read(DATA.resolve("good-old-times/loot_table/blocks/" + TABLET + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + TABLET, entries.get(0).getAsJsonObject().get("name").getAsString());
		assertTrue(tagged("mineable/pickaxe"));
		for (String tier : List.of("stone", "iron", "diamond")) {
			assertEquals(false, tagged("needs_" + tier + "_tool"), tier);
		}
	}

	private static final String TOME = "{\"type\": \"minecraft:crafting_shaped\", \"result\": {\"id\": \"good-old-times:alchemical_tome\"},"
			+ " \"pattern\": [%s], \"key\": {\"L\": \"good-old-times:low_covalence_dust\", \"M\": \"good-old-times:medium_covalence_dust\","
			+ " \"H\": \"good-old-times:high_covalence_dust\", \"B\": \"minecraft:book\", \"K\": {\"fabric:type\": \"fabric:components\","
			+ " \"base\": \"good-old-times:klein_star_omega\", \"components\": {\"good-old-times:ee2_klein_points\": 51200000}}}}";

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("portable_transmutation_tablet", "{\"type\": \"minecraft:crafting_shaped\","
						+ " \"result\": {\"id\": \"good-old-times:portable_transmutation_tablet\"}, \"pattern\": [\"DSD\", \"STS\", \"DSD\"],"
						+ " \"key\": {\"D\": \"good-old-times:dark_matter_block\", \"S\": \"minecraft:stone\", \"T\": \"good-old-times:transmutation_tablet\"}}"),
				Arguments.of("alchemical_tome", TOME.formatted("\"LMH\", \"KBK\", \"HML\"")),
				Arguments.of("alchemical_tome_mirrored", TOME.formatted("\"HML\", \"KBK\", \"LMH\"")));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	private static JsonArray numbers(double... values) {
		JsonArray numbers = new JsonArray();
		for (double value : values) {
			numbers.add(value);
		}
		return numbers;
	}

	private static boolean tagged(String tag) throws IOException {
		Path file = DATA.resolve("minecraft/tags/block/" + tag + ".json");
		return Files.isRegularFile(file) && read(file).getAsJsonArray("values").contains(new JsonPrimitive(NS + TABLET));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
