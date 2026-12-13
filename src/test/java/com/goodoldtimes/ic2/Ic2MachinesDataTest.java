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

	@Test
	void scaffoldIsInTheRecyclerBlacklist() throws IOException {
		JsonArray values = read(DATA.resolve("tags/item/recycler_blacklist.json")).getAsJsonArray("values");
		List<String> ids = new ArrayList<>();
		values.forEach(value -> ids.add(value.getAsString()));
		assertEquals(List.of("minecraft:glass_pane", "minecraft:stick", "minecraft:snowball", NS + "scaffold"), ids);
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
		for (String look : List.of("", "_active")) {
			JsonObject textures = read(ASSETS.resolve("models/block/" + id + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "block/" + id + "_front" + look, textures.get("north").getAsString(), id + look);
			assertEquals(NS + "block/" + id + "_side" + look, textures.get("east").getAsString(), id + look);
		}
		JsonObject item = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString(), id);
		assertEquals(english, name("block.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("block.good-old-times." + id, "pt_br"), "pt_br " + id);
	}
}
