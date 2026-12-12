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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the generator data written by {@code runDatagen} and the lang files as plain files
 * (ic2-machines-27): loot, block states, models, item models and names. No game class is loaded.
 */
class Ic2GeneratorsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Id, what it drops when mined, English name, Portuguese name. */
	static Stream<Arguments> generators() {
		return Stream.of(
				Arguments.of("ic2_generator", "ic2_generator", "Generator", "Gerador"),
				Arguments.of("geothermal_generator", "ic2_generator", "Geothermal Generator", "Gerador Geotérmico"),
				Arguments.of("water_mill", "water_mill", "Water Mill", "Moinho de Água"),
				Arguments.of("ic2_solar_panel", "ic2_generator", "Solar Panel", "Painel Solar"),
				Arguments.of("wind_mill", "ic2_generator", "Wind Mill", "Moinho de Vento"));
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

	/** The water mill drops itself; the other four drop a fuel generator, the one their recipe used. */
	@ParameterizedTest
	@MethodSource("generators")
	void lootTableDropsTheGeneratorOfItsKind(String id, String drop, String english, String portuguese) throws IOException {
		JsonObject json = read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json"));
		assertEquals("minecraft:block", json.get("type").getAsString());
		JsonArray pools = json.getAsJsonArray("pools");
		assertEquals(1, pools.size(), id);
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size(), id);
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("minecraft:item", entry.get("type").getAsString(), id);
		assertEquals(NS + drop, entry.get("name").getAsString(), id);
		assertFalse(entry.has("functions"), "the drop is one plain item");
	}

	/** Eight variants: the idle or lit cube, turned to each horizontal facing (north unturned). */
	@ParameterizedTest
	@MethodSource("generators")
	void blockStateTurnsTheCubeToItsFacing(String id, String drop, String english, String portuguese) throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
		assertEquals(8, variants.size(), id);
		String[] facings = {"north", "east", "south", "west"};
		for (boolean active : new boolean[] {false, true}) {
			for (int turn = 0; turn < facings.length; turn++) {
				JsonObject variant = variants.getAsJsonObject("active=" + active + ",facing=" + facings[turn]);
				assertEquals(NS + "block/" + id + (active ? "_active" : ""), variant.get("model").getAsString(), id);
				int y = variant.has("y") ? variant.get("y").getAsInt() : 0;
				assertEquals(turn * 90, y, id + " facing " + facings[turn]);
			}
		}
	}

	/** The front on the north face, the side on the others (the solar panel's cells on top), the lit look with the active pair. */
	@ParameterizedTest
	@MethodSource("generators")
	void modelsPutTheFrontNorth(String id, String drop, String english, String portuguese) throws IOException {
		for (String look : List.of("", "_active")) {
			JsonObject model = read(ASSETS.resolve("models/block/" + id + look + ".json"));
			assertEquals("minecraft:block/cube", model.get("parent").getAsString(), id + look);
			JsonObject textures = model.getAsJsonObject("textures");
			assertEquals(NS + "block/" + id + "_front" + look, textures.get("north").getAsString(), id + look);
			for (String face : List.of("south", "east", "west", "down")) {
				assertEquals(NS + "block/" + id + "_side" + look, textures.get(face).getAsString(), id + look + " " + face);
			}
			String top = id.equals("ic2_solar_panel") ? NS + "block/ic2_solar_panel_top" : NS + "block/" + id + "_side" + look;
			assertEquals(top, textures.get("up").getAsString(), id + look + " up");
		}
		JsonObject item = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "block/" + id, item.get("model").getAsString(), id);
	}

	@ParameterizedTest
	@MethodSource("generators")
	void blockHasNames(String id, String drop, String english, String portuguese) throws IOException {
		assertEquals(english, name("block.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("block.good-old-times." + id, "pt_br"), "pt_br " + id);
	}

	@Test
	void outputTooltipHasNames() throws IOException {
		assertEquals("Output: %s EU/t", name("tooltip.good-old-times.generator.output", "en_us"));
		assertEquals("Saída: %s EU/t", name("tooltip.good-old-times.generator.output", "pt_br"));
	}

	@Test
	void generatorsAreMinedWithAPickaxe() throws IOException {
		List<String> values = new ArrayList<>();
		read(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json")).getAsJsonArray("values")
				.forEach(value -> values.add(value.getAsString()));
		generators().forEach(arguments -> {
			String id = (String) arguments.get()[0];
			assertTrue(values.contains(NS + id), id + " is not in mineable/pickaxe");
		});
	}
}
