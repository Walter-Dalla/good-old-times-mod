package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the machine data written by {@code runDatagen} and the lang files as plain JSON
 * (ic2-machines-23): the recycler's blacklist, what each machine drops (the drop table of
 * {@code docs/modpack/industrialcraft-2-maquinas.md}), the block state and models of each machine,
 * and both names. No game class is loaded.
 */
class Ic2MachinesDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Id, what it drops, English name, Portuguese name. */
	static Stream<Arguments> machines() {
		return Stream.of(
				Arguments.of("macerator", "machine_block", "Macerator", "Macerador"),
				Arguments.of("extractor", "machine_block", "Extractor", "Extrator"),
				Arguments.of("compressor", "machine_block", "Compressor", "Compressor"),
				Arguments.of("electric_furnace", "electric_furnace", "Electric Furnace", "Forno Elétrico"),
				Arguments.of("recycler", "machine_block", "Recycler", "Reciclador"),
				Arguments.of("iron_furnace", "iron_furnace", "Iron Furnace", "Forno de Ferro"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	/** Asserts the texture of each face of a model whose front looks north; {@code faces} as down, up, south, north, west, east. */
	private static void assertFaces(String id, String look, String faces) throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/" + id + look + ".json")).getAsJsonObject("textures");
		String[] names = faces.split(" ");
		List<String> sides = List.of("down", "up", "south", "north", "west", "east");
		assertEquals(sides.size(), names.length, faces);
		for (int i = 0; i < names.length; i++) {
			assertEquals(NS + "block/" + id + "_" + names[i], textures.get(sides.get(i)).getAsString(), id + look + " " + sides.get(i));
		}
	}

	/** The tiles of the original sheet, one per face (down, up, south, north, west, east), idle and working. */
	@ParameterizedTest
	@CsvSource({
		"macerator, bottom top side front side side, bottom top_on side front side side",
		"extractor, bottom top side front side side, bottom top side_on front_on side_on side_on",
		"compressor, bottom top side front side side, bottom top side front_on side side",
		"electric_furnace, bottom top side front bottom top, bottom top side front_on side side",
		"recycler, bottom top side front side side, bottom top side front_on side side",
		"iron_furnace, bottom top side front side side, bottom top side front_on side side"})
	void machineHasATextureForEachFace(String id, String idle, String working) throws IOException {
		assertFaces(id, "", idle);
		assertFaces(id, "_active", working);
	}

	/** The MFE has its own top and bottom, the same in both looks. */
	@Test
	void mfeHasItsOwnTopAndBottom() throws IOException {
		for (String look : List.of("", "_active")) {
			JsonObject textures = read(ASSETS.resolve("models/block/mfe" + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "block/mfe_top", textures.get("up").getAsString(), look);
			assertEquals(NS + "block/mfe_bottom", textures.get("down").getAsString(), look);
			for (String side : List.of("south", "west", "east")) {
				assertEquals(NS + "block/mfe_side" + look, textures.get(side).getAsString(), look + " " + side);
			}
			assertEquals(NS + "block/mfe_front" + look, textures.get("north").getAsString(), look);
		}
		for (String face : List.of("top", "bottom")) {
			assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/good-old-times/textures/block/mfe_" + face + ".png")), face);
		}
	}

	/** Facing up or down, the front is on that face, the top on the north face and the bottom on the south one. */
	@ParameterizedTest
	@CsvSource({"north,0,0", "east,0,90", "south,0,180", "west,0,270", "down,90,0", "up,270,180"})
	void mfeTurnsAsInTheOriginal(String facing, int x, int y) throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/mfe.json")).getAsJsonObject("variants");
		assertEquals(12, variants.size());
		for (boolean active : new boolean[] {false, true}) {
			JsonObject variant = variants.getAsJsonObject("active=" + active + ",facing=" + facing);
			assertEquals(NS + "block/mfe" + (active ? "_active" : ""), variant.get("model").getAsString(), facing);
			assertEquals(x, variant.has("x") ? variant.get("x").getAsInt() : 0, facing + " x");
			assertEquals(y, variant.has("y") ? variant.get("y").getAsInt() : 0, facing + " y");
			assertTrue(variant.get("uvlock").getAsBoolean(), facing);
		}
	}

	@Test
	void recyclerBlacklistHasTheScaffoldAndTheBees() throws IOException {
		JsonArray values = read(DATA.resolve("tags/item/recycler_blacklist.json")).getAsJsonArray("values");
		List<String> ids = new ArrayList<>();
		values.forEach(value -> ids.add(value.getAsString()));
		assertEquals(List.of("minecraft:glass_pane", "minecraft:stick", "minecraft:snowball", NS + "scaffold",
				NS + "bee_queen", NS + "bee_princess", NS + "bee_drone"), ids);
	}

	@ParameterizedTest
	@MethodSource("machines")
	void machineDropsWhatTheDocSays(String id, String drop, String english, String portuguese) throws IOException {
		JsonArray pools = read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size(), id);
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size(), id);
		assertEquals(NS + drop, entries.get(0).getAsJsonObject().get("name").getAsString(), id);
	}

	@ParameterizedTest
	@MethodSource("machines")
	void machineHasFacingModelsAndNames(String id, String drop, String english, String portuguese) throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(8, variants.size(), id + " variants");
		assertEquals(NS + "block/" + id, variants.getAsJsonObject("active=false,facing=north").get("model").getAsString(), id);
		assertEquals(NS + "block/" + id + "_active", variants.getAsJsonObject("active=true,facing=south").get("model").getAsString(), id);
		assertEquals(180, variants.getAsJsonObject("active=true,facing=south").get("y").getAsInt(), id);
		variants.asMap().forEach((state, variant) ->
				assertTrue(variant.getAsJsonObject().get("uvlock").getAsBoolean(), id + " " + state + " turns its top"));
		JsonObject item = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString(), id);
		assertEquals(english, name("block.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("block.good-old-times." + id, "pt_br"), "pt_br " + id);
	}
}
