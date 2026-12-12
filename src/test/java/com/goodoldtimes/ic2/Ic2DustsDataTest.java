package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the IC2 dusts and ingots data written by {@code runDatagen}, the lang files and the
 * textures as plain files (ic2-machines-2): the furnace recipes, the common tags, the item models
 * and names. No game class is loaded.
 */
class Ic2DustsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path RECIPES = DATA.resolve("good-old-times/recipe");
	private static final Path ITEMS = Path.of("src/main/generated/assets/good-old-times/items");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> ids() {
		return Stream.of(
				Arguments.of("coal_dust", "Coal Dust", "Pó de Carvão"),
				Arguments.of("iron_dust", "Iron Dust", "Pó de Ferro"),
				Arguments.of("gold_dust", "Gold Dust", "Pó de Ouro"),
				Arguments.of("copper_dust", "Copper Dust", "Pó de Cobre"),
				Arguments.of("tin_dust", "Tin Dust", "Pó de Estanho"),
				Arguments.of("bronze_dust", "Bronze Dust", "Pó de Bronze"),
				Arguments.of("silver_dust", "Silver Dust", "Pó de Prata"),
				Arguments.of("clay_dust", "Clay Dust", "Pó de Argila"),
				Arguments.of("small_iron_dust", "Small Pile of Iron Dust", "Pitada de Pó de Ferro"),
				Arguments.of("hydrated_coal_dust", "Hydrated Coal Dust", "Pó de Carvão Hidratado"),
				Arguments.of("refined_iron_ingot", "Refined Iron", "Ferro Refinado"),
				Arguments.of("mixed_metal_ingot", "Mixed Metal Ingot", "Lingote de Metal Misto"),
				Arguments.of("uranium_ingot", "Refined Uranium", "Urânio Refinado"));
	}

	/** Recipe id, type, ingredient, result, cooking time. */
	static Stream<Arguments> recipes() {
		List<Arguments> rows = new ArrayList<>();
		String[][] both = {
			{"minecraft:iron_ingot", NS + "refined_iron_ingot"},
			{NS + "iron_dust", "minecraft:iron_ingot"},
			{NS + "gold_dust", "minecraft:gold_ingot"},
			{NS + "copper_dust", "minecraft:copper_ingot"},
			{NS + "tin_dust", NS + "tin_ingot"},
			{NS + "bronze_dust", NS + "bronze_ingot"},
			{NS + "silver_dust", NS + "silver_ingot"}};
		for (String[] pair : both) {
			String name = path(pair[1]) + "_from_%s_" + path(pair[0]);
			rows.add(Arguments.of(name.formatted("smelting"), "minecraft:smelting", pair[0], pair[1], 200));
			rows.add(Arguments.of(name.formatted("blasting"), "minecraft:blasting", pair[0], pair[1], 100));
		}
		rows.add(Arguments.of("coal_dust_from_smelting_hydrated_coal_dust", "minecraft:smelting",
				NS + "hydrated_coal_dust", NS + "coal_dust", 200));
		return rows.stream();
	}

	/** Tag file under {@code data/}, the ids it holds. */
	static Stream<Arguments> tags() {
		List<Arguments> rows = new ArrayList<>();
		List<String> dusts = List.of("coal", "iron", "gold", "copper", "tin", "bronze", "silver", "clay");
		for (String dust : dusts) {
			rows.add(Arguments.of("c/tags/item/dusts/" + dust + ".json", List.of(NS + dust + "_dust")));
		}
		rows.add(Arguments.of("c/tags/item/dusts.json", dusts.stream().map(dust -> NS + dust + "_dust").toList()));
		rows.add(Arguments.of("c/tags/item/ingots/refined_iron.json", List.of(NS + "refined_iron_ingot")));
		rows.add(Arguments.of("c/tags/item/ingots/uranium.json", List.of(NS + "uranium_ingot")));
		return rows.stream();
	}

	private static String path(String id) {
		return id.substring(id.indexOf(':') + 1);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void fifteenFurnaceRecipes() {
		assertEquals(15, recipes().count());
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void furnaceRecipeMatchesTheTable(String id, String type, String ingredient, String result, int time) throws IOException {
		JsonObject json = read(RECIPES.resolve(id + ".json"));
		assertEquals(type, json.get("type").getAsString(), id);
		assertEquals(ingredient, json.get("ingredient").getAsString(), id);
		JsonObject output = json.getAsJsonObject("result");
		assertEquals(result, output.get("id").getAsString(), id);
		assertEquals(1, output.has("count") ? output.get("count").getAsInt() : 1, id);
		assertEquals(time, json.get("cookingtime").getAsInt(), id);
		assertEquals(0.0F, json.has("experience") ? json.get("experience").getAsFloat() : 0.0F, id);
	}

	@Test
	void hydratedCoalDustIsNotBlasted() {
		assertFalse(Files.exists(RECIPES.resolve("coal_dust_from_blasting_hydrated_coal_dust.json")));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsExactlyTheListedIds(String file, List<String> expected) throws IOException {
		List<String> values = new ArrayList<>();
		for (JsonElement value : read(DATA.resolve(file)).getAsJsonArray("values")) {
			values.add(value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString());
		}
		assertEquals(expected.stream().sorted().toList(), values.stream().sorted().toList(), file);
	}

	@ParameterizedTest
	@MethodSource("ids")
	void itemHasModelTextureAndNames(String id, String english, String portuguese) throws IOException {
		JsonObject model = read(ITEMS.resolve(id + ".json")).getAsJsonObject("model");
		assertEquals("minecraft:model", model.get("type").getAsString(), id);
		assertEquals(NS + "item/" + id, model.get("model").getAsString(), id);
		assertSixteenSquare(TEXTURES.resolve("item/" + id + ".png"));
		assertEquals(english, read(LANG.resolve("en_us.json")).get("item.good-old-times." + id).getAsString(), "en_us " + id);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get("item.good-old-times." + id).getAsString(), "pt_br " + id);
	}

	/** Width and height from the IHDR chunk of the PNG. */
	static void assertSixteenSquare(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		byte[] bytes = Files.readAllBytes(file);
		assertTrue(bytes.length >= 24, "too short for a PNG: " + file);
		assertEquals("IHDR", new String(bytes, 12, 4, StandardCharsets.US_ASCII), "not a PNG: " + file);
		ByteBuffer header = ByteBuffer.wrap(bytes, 16, 8);
		assertEquals(16, header.getInt(), "width of " + file);
		assertEquals(16, header.getInt(), "height of " + file);
	}
}
