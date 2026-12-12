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
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the IC2 parts, upgrades and machine casings written by {@code runDatagen}, the lang files
 * and the textures as plain files (ic2-machines-3): models, textures, names, loot and mining
 * tag. No game class is loaded.
 */
class Ic2PartsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> items() {
		return Stream.of(
				Arguments.of("electronic_circuit", "Electronic Circuit", "Circuito Eletrônico"),
				Arguments.of("advanced_circuit", "Advanced Circuit", "Circuito Avançado"),
				Arguments.of("advanced_alloy", "Advanced Alloy", "Liga Avançada"),
				Arguments.of("carbon_fibre", "Raw Carbon Fibre", "Fibra de Carbono Bruta"),
				Arguments.of("carbon_mesh", "Raw Carbon Mesh", "Malha de Carbono Bruta"),
				Arguments.of("carbon_plate", "Carbon Plate", "Placa de Carbono"),
				Arguments.of("coal_ball", "Coal Ball", "Bola de Carvão"),
				Arguments.of("compressed_coal_ball", "Compressed Coal Ball", "Bola de Carvão Comprimida"),
				Arguments.of("coal_chunk", "Coal Chunk", "Pedaço de Carvão"),
				Arguments.of("plantball", "Plantball", "Bola de Plantas"),
				Arguments.of("compressed_plants", "Compressed Plants", "Plantas Comprimidas"),
				Arguments.of("hydrated_coal", "H. Coal", "Carvão H."),
				Arguments.of("scrap", "Scrap", "Sucata"),
				Arguments.of("uu_matter", "UU-Matter", "Matéria UU"),
				Arguments.of("iridium_ore", "Iridium Ore", "Minério de Irídio"),
				Arguments.of("overclocker_upgrade", "Overclocker Upgrade", "Melhoria de Overclock"),
				Arguments.of("transformer_upgrade", "Transformer Upgrade", "Melhoria de Transformador"),
				Arguments.of("energy_storage_upgrade", "Energy Storage Upgrade", "Melhoria de Armazenamento de Energia"));
	}

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> blocks() {
		return Stream.of(
				Arguments.of("machine_block", "Machine Block", "Bloco de Máquina"),
				Arguments.of("advanced_machine_block", "Advanced Machine Block", "Bloco de Máquina Avançado"));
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

	@ParameterizedTest
	@MethodSource("items")
	void itemHasFlatModelTextureAndNames(String id, String english, String portuguese) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "item/" + id, model.get("model").getAsString(), id);
		JsonObject flat = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, flat.getAsJsonObject("textures").get("layer0").getAsString(), id);
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + id + ".png"));
		assertEquals(english, name("item.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("item.good-old-times." + id, "pt_br"), "pt_br " + id);
	}

	@ParameterizedTest
	@MethodSource("blocks")
	void blockHasCubeTextureAndNames(String id, String english, String portuguese) throws IOException {
		JsonObject state = read(ASSETS.resolve("blockstates/" + id + ".json"));
		assertEquals(NS + "block/" + id, state.getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString(), id);
		JsonObject cube = read(ASSETS.resolve("models/block/" + id + ".json"));
		assertEquals("minecraft:block/cube_all", cube.get("parent").getAsString(), id);
		assertEquals(NS + "block/" + id, cube.getAsJsonObject("textures").get("all").getAsString(), id);
		assertEquals(NS + "block/" + id, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("block/" + id + ".png"));
		assertEquals(english, name("block.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("block.good-old-times." + id, "pt_br"), "pt_br " + id);
	}

	@ParameterizedTest
	@ValueSource(strings = {"machine_block", "advanced_machine_block"})
	void lootTableDropsTheBlockItself(String id) throws IOException {
		JsonObject json = read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json"));
		assertEquals("minecraft:block", json.get("type").getAsString());
		JsonArray pools = json.getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("minecraft:item", entry.get("type").getAsString());
		assertEquals(NS + id, entry.get("name").getAsString());
		assertFalse(entry.has("functions"), "the drop is the plain block");
	}

	@ParameterizedTest
	@ValueSource(strings = {"machine_block", "advanced_machine_block"})
	void blockIsMinedWithAPickaxe(String id) throws IOException {
		List<String> values = new ArrayList<>();
		read(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json")).getAsJsonArray("values")
				.forEach(value -> values.add(value.getAsString()));
		assertTrue(values.contains(NS + id), "mineable/pickaxe holds " + values);
	}
}
