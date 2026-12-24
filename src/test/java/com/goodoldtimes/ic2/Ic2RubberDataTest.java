package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.world.level.FoliageColor;

/**
 * Reads the rubber tree data written by {@code runDatagen}, the lang files and the textures as
 * plain files (ic2-machines-16): the wood's states and models, the loot of the wood and the
 * leaves, the tags, the two recipes of the wood, names and textures. No game class is loaded.
 */
class Ic2RubberDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path RECIPES = DATA.resolve("good-old-times/recipe");
	private static final Path LOOT = DATA.resolve("good-old-times/loot_table/blocks");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static List<String> values(Path file) throws IOException {
		List<String> values = new ArrayList<>();
		for (JsonElement value : read(file).getAsJsonArray("values")) {
			values.add(value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString());
		}
		return values;
	}

	@Test
	void woodStatesNameTheFourResinValuesAndTheFourSides() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/rubber_wood.json")).getAsJsonObject("variants");
		Set<String> resin = new TreeSet<>();
		Set<String> facing = new TreeSet<>();
		for (String key : variants.keySet()) {
			for (String term : key.split(",")) {
				String[] pair = term.split("=");
				(pair[0].equals("resin") ? resin : facing).add(pair[1]);
			}
		}
		assertEquals(Set.of("none", "natural", "wet", "dry"), resin);
		assertEquals(Set.of("north", "east", "south", "west"), facing);
		assertEquals(16, variants.size());
	}

	@Test
	void woodWithoutAHoleIsThePlainLogWhateverTheSide() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/rubber_wood.json")).getAsJsonObject("variants");
		for (String resin : List.of("none", "natural")) {
			for (String side : List.of("north", "east", "south", "west")) {
				JsonObject variant = variants.getAsJsonObject("facing=" + side + ",resin=" + resin);
				assertEquals(NS + "block/rubber_wood", variant.get("model").getAsString(), side + " " + resin);
				assertFalse(variant.has("y"), side + " " + resin);
			}
		}
	}

	@Test
	void holeModelsTurnWithTheSide() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/rubber_wood.json")).getAsJsonObject("variants");
		String[] sides = {"north", "east", "south", "west"};
		for (String resin : List.of("wet", "dry")) {
			for (int i = 0; i < sides.length; i++) {
				JsonObject variant = variants.getAsJsonObject("facing=" + sides[i] + ",resin=" + resin);
				assertEquals(NS + "block/rubber_wood_" + resin, variant.get("model").getAsString(), sides[i] + " " + resin);
				assertEquals(90 * i, variant.has("y") ? variant.get("y").getAsInt() : 0, sides[i] + " " + resin);
			}
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"wet", "dry"})
	void holeModelHasRingsOnTheEndsAndTheHoleOnTheNorthFace(String look) throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/rubber_wood_" + look + ".json")).getAsJsonObject("textures");
		assertEquals(NS + "block/rubber_wood_top", textures.get("up").getAsString());
		assertEquals(NS + "block/rubber_wood_top", textures.get("down").getAsString());
		assertEquals(NS + "block/rubber_wood_" + look, textures.get("north").getAsString());
		for (String face : List.of("south", "east", "west")) {
			assertEquals(NS + "block/rubber_wood", textures.get(face).getAsString(), face);
		}
	}

	@Test
	void woodDropsItselfAndResinOnOneChanceInSixUnlessPlaced() throws IOException {
		JsonArray pools = read(LOOT.resolve("rubber_wood.json")).getAsJsonArray("pools");
		assertEquals(2, pools.size());
		JsonObject self = pools.get(0).getAsJsonObject();
		assertEquals(NS + "rubber_wood", onlyEntry(self).get("name").getAsString());
		assertEquals("minecraft:survives_explosion", self.getAsJsonObject("condition").get("type").getAsString());

		JsonObject resin = pools.get(1).getAsJsonObject();
		assertEquals(NS + "sticky_resin", onlyEntry(resin).get("name").getAsString());
		JsonObject condition = resin.getAsJsonObject("condition");
		assertEquals("minecraft:all_of", condition.get("type").getAsString());
		List<JsonObject> terms = condition.getAsJsonArray("terms").asList().stream().map(JsonElement::getAsJsonObject).toList();
		JsonObject inverted = term(terms, "minecraft:inverted").getAsJsonObject("term");
		assertEquals("minecraft:match_block", inverted.get("type").getAsString());
		assertEquals(NS + "rubber_wood", inverted.get("blocks").getAsString());
		assertEquals("none", inverted.getAsJsonObject("state").get("resin").getAsString());
		assertEquals(1.0F / 6, term(terms, "minecraft:random_chance").get("chance").getAsFloat());
		term(terms, "minecraft:survives_explosion");
	}

	@Test
	void leavesDropThemselvesToShearsElseASaplingOnOneChanceInThirtyFive() throws IOException {
		JsonArray pools = read(LOOT.resolve("rubber_leaves.json")).getAsJsonArray("pools");
		assertEquals(1, pools.size(), "no sticks, no apples");
		JsonObject alternatives = onlyEntry(pools.get(0).getAsJsonObject());
		assertEquals("minecraft:alternatives", alternatives.get("type").getAsString());
		JsonArray children = alternatives.getAsJsonArray("children");
		assertEquals(2, children.size());
		JsonObject shears = children.get(0).getAsJsonObject();
		assertEquals(NS + "rubber_leaves", shears.get("name").getAsString());
		assertEquals("minecraft:tool/can_shear", shears.get("condition").getAsString());
		JsonObject sapling = children.get(1).getAsJsonObject();
		assertEquals(NS + "rubber_sapling", sapling.get("name").getAsString());
		assertFalse(sapling.has("functions"), "no Fortune bonus");
		List<JsonObject> terms = sapling.getAsJsonObject("condition").getAsJsonArray("terms").asList().stream()
				.map(JsonElement::getAsJsonObject).toList();
		assertEquals(1.0F / 35, term(terms, "minecraft:random_chance").get("chance").getAsFloat());
		term(terms, "minecraft:survives_explosion");
	}

	@Test
	void saplingDropsItself() throws IOException {
		JsonArray pools = read(LOOT.resolve("rubber_sapling.json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		assertEquals(NS + "rubber_sapling", onlyEntry(pools.get(0).getAsJsonObject()).get("name").getAsString());
	}

	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("minecraft/tags/block/logs.json", NS + "rubber_wood"),
				Arguments.of("minecraft/tags/block/logs_that_burn.json", NS + "rubber_wood"),
				Arguments.of("minecraft/tags/item/logs.json", NS + "rubber_wood"),
				Arguments.of("minecraft/tags/item/logs_that_burn.json", NS + "rubber_wood"),
				Arguments.of("minecraft/tags/block/leaves.json", NS + "rubber_leaves"),
				Arguments.of("minecraft/tags/item/leaves.json", NS + "rubber_leaves"),
				Arguments.of("minecraft/tags/block/saplings.json", NS + "rubber_sapling"),
				Arguments.of("minecraft/tags/item/saplings.json", NS + "rubber_sapling"),
				Arguments.of("minecraft/tags/block/mineable/axe.json", NS + "rubber_wood"),
				Arguments.of("minecraft/tags/block/mineable/hoe.json", NS + "rubber_leaves"));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsTheId(String file, String id) throws IOException {
		assertTrue(values(DATA.resolve(file)).contains(id), file + " lacks " + id);
	}

	@Test
	void woodSmeltsIntoOneJungleLog() throws IOException {
		JsonObject json = read(RECIPES.resolve("jungle_log_from_smelting_rubber_wood.json"));
		assertEquals("minecraft:smelting", json.get("type").getAsString());
		assertEquals(NS + "rubber_wood", json.get("ingredient").getAsString());
		JsonObject result = json.getAsJsonObject("result");
		assertEquals("minecraft:jungle_log", result.get("id").getAsString());
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1);
		assertEquals(200, json.get("cookingtime").getAsInt());
		assertEquals(0.0F, json.has("experience") ? json.get("experience").getAsFloat() : 0.0F);
	}

	@Test
	void woodCraftsIntoThreeJunglePlanks() throws IOException {
		JsonObject json = read(RECIPES.resolve("jungle_planks_from_rubber_wood.json"));
		assertEquals("minecraft:crafting_shapeless", json.get("type").getAsString());
		JsonArray ingredients = json.getAsJsonArray("ingredients");
		assertEquals(1, ingredients.size());
		assertEquals(NS + "rubber_wood", ingredients.get(0).getAsString());
		JsonObject result = json.getAsJsonObject("result");
		assertEquals("minecraft:jungle_planks", result.get("id").getAsString());
		assertEquals(3, result.get("count").getAsInt());
	}

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.rubber_wood", "Rubber Wood", "Madeira de Seringueira"),
				Arguments.of("block.good-old-times.rubber_leaves", "Rubber Tree Leaves", "Folhas de Seringueira"),
				Arguments.of("block.good-old-times.rubber_sapling", "Rubber Tree Sapling", "Muda de Seringueira"),
				Arguments.of("item.good-old-times.sticky_resin", "Sticky Resin", "Resina Pegajosa"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}

	@ParameterizedTest
	@ValueSource(strings = {"block/rubber_wood.png", "block/rubber_wood_top.png", "block/rubber_wood_wet.png", "block/rubber_wood_dry.png",
		"block/rubber_sapling.png", "item/sticky_resin.png"})
	void textureIsSixteenSquare(String path) throws IOException {
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve(path));
	}

	/** The game's oak leaves in the birch colour of 1.2.5, 8431445 (0x80A755), in the world and in the hand. */
	@Test
	void rubberLeavesUseTheGameLeavesTinted() throws IOException {
		JsonObject block = read(ASSETS.resolve("models/block/rubber_leaves.json"));
		assertEquals("minecraft:block/leaves", block.get("parent").getAsString(), "the parent carries the tint index");
		assertEquals("minecraft:block/oak_leaves", block.getAsJsonObject("textures").get("all").getAsString());
		JsonArray tints = read(ASSETS.resolve("items/rubber_leaves.json")).getAsJsonObject("model").getAsJsonArray("tints");
		assertEquals(1, tints.size());
		JsonObject tint = tints.get(0).getAsJsonObject();
		assertEquals("minecraft:constant", tint.get("type").getAsString());
		assertEquals(8431445, tint.get("value").getAsInt() & 0xFFFFFF);
		assertEquals(8431445, FoliageColor.FOLIAGE_BIRCH & 0xFFFFFF, "the colour the block is registered with");
		assertFalse(Files.exists(TEXTURES.resolve("block/rubber_leaves.png")), "no texture of our own");
	}

	private static JsonObject onlyEntry(JsonObject pool) {
		JsonArray entries = pool.getAsJsonArray("entries");
		assertEquals(1, entries.size());
		return entries.get(0).getAsJsonObject();
	}

	private static JsonObject term(List<JsonObject> terms, String type) {
		return terms.stream().filter(term -> term.get("type").getAsString().equals(type)).findFirst()
				.orElseThrow(() -> new AssertionError("no " + type + " in " + terms));
	}
}
