package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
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
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the treetap, sticky resin and rubber data written by {@code runDatagen}, the lang files and
 * the textures as plain files (ic2-machines-17): the rubber smelting, the treetap recipe, the
 * resin sheet's loot and model, names and textures. No game class is loaded.
 */
class Ic2TreetapDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void stickyResinSmeltsIntoRubberInTheFurnaceOnly() throws IOException {
		JsonObject json = read(DATA.resolve("recipe/rubber_from_smelting_sticky_resin.json"));
		assertEquals("minecraft:smelting", json.get("type").getAsString());
		assertEquals(NS + "sticky_resin", json.get("ingredient").getAsString());
		JsonObject result = json.getAsJsonObject("result");
		assertEquals(NS + "rubber", result.get("id").getAsString());
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1);
		assertEquals(200, json.get("cookingtime").getAsInt());
		assertEquals(0.0F, json.has("experience") ? json.get("experience").getAsFloat() : 0.0F);
		assertFalse(Files.exists(DATA.resolve("recipe/rubber_from_blasting_sticky_resin.json")));
	}

	@Test
	void anyPlanksMakeATreetap() throws IOException {
		JsonObject json = read(DATA.resolve("recipe/treetap.json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		List<String> pattern = json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList();
		assertEquals(List.of(" P ", "PPP", "P  "), pattern);
		JsonObject key = json.getAsJsonObject("key");
		assertEquals(1, key.size());
		assertEquals("#minecraft:planks", key.get("P").getAsString());
		JsonObject result = json.getAsJsonObject("result");
		assertEquals(NS + "treetap", result.get("id").getAsString());
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1);
	}

	@Test
	void resinSheetGivesItsResinBackOnFourChancesInFive() throws IOException {
		JsonArray pools = read(DATA.resolve("loot_table/blocks/resin_sheet.json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonObject pool = pools.get(0).getAsJsonObject();
		assertEquals("minecraft:survives_explosion", pool.getAsJsonObject("condition").get("type").getAsString());
		JsonArray entries = pool.getAsJsonArray("entries");
		assertEquals(1, entries.size());
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals(NS + "sticky_resin", entry.get("name").getAsString());
		JsonObject chance = entry.getAsJsonObject("condition");
		assertEquals("minecraft:random_chance", chance.get("type").getAsString());
		assertEquals(0.8F, chance.get("chance").getAsFloat());
	}

	@Test
	void resinSheetIsATwoPixelLayerWithNoItem() throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/resin_sheet.json"));
		assertEquals("minecraft:block/snow_height2", model.get("parent").getAsString());
		assertEquals(NS + "block/resin_sheet", model.getAsJsonObject("textures").get("texture").getAsString());
		assertTrue(Files.isRegularFile(ASSETS.resolve("blockstates/resin_sheet.json")));
		assertFalse(Files.exists(ASSETS.resolve("items/resin_sheet.json")), "the sheet has no item");
	}

	@Test
	void treetapIsHeldLikeATool() throws IOException {
		JsonObject model = read(ASSETS.resolve("models/item/treetap.json"));
		assertEquals("minecraft:item/handheld", model.get("parent").getAsString());
	}

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.treetap", "Treetap", "Torneira de Seiva"),
				Arguments.of("item.good-old-times.sticky_resin", "Sticky Resin", "Resina Pegajosa"),
				Arguments.of("item.good-old-times.rubber", "Rubber", "Borracha"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void nameIsInBothLangFiles(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), "en_us " + key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), "pt_br " + key);
	}

	@ParameterizedTest
	@ValueSource(strings = {"item/treetap.png", "item/sticky_resin.png", "item/rubber.png", "block/resin_sheet.png"})
	void textureIsSixteenSquare(String path) throws IOException {
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve(path));
	}
}
