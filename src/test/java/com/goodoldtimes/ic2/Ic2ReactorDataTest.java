package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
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
import com.google.gson.JsonPrimitive;

/**
 * Reads the reactor's data written by {@code runDatagen} and the lang files as plain files: the
 * flat model and texture of each part of the grid, the models and drops of the two blocks, the
 * screen sheets and the names in both languages. No game class is loaded.
 */
class Ic2ReactorDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Lang key, English text, Portuguese text. */
	static Stream<Arguments> names() {
		String item = "item.good-old-times.";
		return Stream.of(
				Arguments.of(item + "uranium_cell", "Uranium Cell", "Célula de Urânio"),
				Arguments.of(item + "reactor_plating", "Reactor Plating", "Placa de Reator"),
				Arguments.of(item + "heat_disperser", "Heat Disperser", "Dissipador de Calor"),
				Arguments.of(item + "depleted_isotope_cell", "Depleted Isotope Cell", "Célula de Isótopo Esgotado"),
				Arguments.of(item + "re_enriched_uranium_cell", "Re-Enriched Uranium Cell", "Célula de Urânio Reenriquecido"),
				Arguments.of(item + "near_depleted_uranium_cell", "Near-Depleted Uranium Cell", "Célula de Urânio Quase Esgotado"),
				Arguments.of("block.good-old-times.nuclear_reactor", "Nuclear Reactor", "Reator Nuclear"),
				Arguments.of("block.good-old-times.reactor_chamber", "Reactor Chamber", "Câmara de Reator"));
	}

	/** Block id, the item its loot table drops. */
	static Stream<Arguments> drops() {
		return Stream.of(
				Arguments.of("nuclear_reactor", NS + "ic2_generator"),
				Arguments.of("reactor_chamber", NS + "machine_block"));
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
	@ValueSource(strings = {"uranium_cell", "reactor_plating", "heat_disperser", "depleted_isotope_cell", "re_enriched_uranium_cell",
			"near_depleted_uranium_cell"})
	void partHasFlatModelAndTexture(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "item/" + id, model.get("model").getAsString());
		JsonObject flat = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString());
		assertEquals(NS + "item/" + id, flat.getAsJsonObject("textures").get("layer0").getAsString());
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + id + ".png"));
	}

	/** Mined, the reactor drops a generator and the chamber a machine block. */
	@ParameterizedTest
	@MethodSource("drops")
	void blockDropsWhatTheOriginalDropped(String block, String drop) throws IOException {
		JsonObject table = read(DATA.resolve("loot_table/blocks/" + block + ".json"));
		JsonObject entry = table.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
		assertEquals(drop, entry.get("name").getAsString());
	}

	/** The reactor has an idle and an active look, with the matching side and top textures; the chamber one look. */
	@Test
	void blocksHaveTheirModels() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/nuclear_reactor.json")).getAsJsonObject("variants");
		assertEquals(NS + "block/nuclear_reactor", variants.getAsJsonObject("active=false").get("model").getAsString());
		assertEquals(NS + "block/nuclear_reactor_active", variants.getAsJsonObject("active=true").get("model").getAsString());
		for (String look : new String[] {"", "_active"}) {
			JsonObject reactor = read(ASSETS.resolve("models/block/nuclear_reactor" + look + ".json")).getAsJsonObject("textures");
			assertEquals(NS + "block/nuclear_reactor_side" + look, reactor.get("side").getAsString());
			assertEquals(NS + "block/nuclear_reactor_top" + look, reactor.get("top").getAsString());
			assertEquals(NS + "block/nuclear_reactor_bottom", reactor.get("bottom").getAsString());
		}
		JsonObject chamber = read(ASSETS.resolve("models/block/reactor_chamber.json")).getAsJsonObject("textures");
		assertEquals(NS + "block/reactor_chamber_side", chamber.get("side").getAsString());
		assertEquals(NS + "block/reactor_chamber_top", chamber.get("top").getAsString());
		assertEquals(NS + "block/reactor_chamber_bottom", chamber.get("bottom").getAsString());
		for (String texture : new String[] {"nuclear_reactor_side", "nuclear_reactor_side_active", "nuclear_reactor_top",
				"nuclear_reactor_top_active", "nuclear_reactor_bottom", "reactor_chamber_side", "reactor_chamber_top", "reactor_chamber_bottom"}) {
			Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("block/" + texture + ".png"));
		}
		for (int size = 3; size <= 9; size++) {
			assertTrue(Files.isRegularFile(TEXTURES.resolve("gui/container/nuclear_reactor_" + size + ".png")), "screen of size " + size);
		}
	}

	/** The radiation damage type exists, never scales, armor does not reduce it, and its death messages are in both languages. */
	@Test
	void radiationIsADamageTypeThatBypassesArmor() throws IOException {
		Path resources = Path.of("src/main/resources/data");
		JsonObject type = read(resources.resolve("good-old-times/damage_type/radiation.json"));
		assertEquals("radiation", type.get("message_id").getAsString());
		assertEquals("never", type.get("scaling").getAsString());
		JsonObject tag = read(resources.resolve("minecraft/tags/damage_type/bypasses_armor.json"));
		assertFalse(tag.get("replace").getAsBoolean());
		assertTrue(tag.getAsJsonArray("values").contains(new JsonPrimitive(NS + "radiation")), "bypasses_armor holds " + tag);
		assertEquals("%1$s took a lethal dose of radiation", name("death.attack.radiation", "en_us"));
		assertEquals("%1$s recebeu uma dose letal de radiação", name("death.attack.radiation", "pt_br"));
		assertEquals("%1$s took a lethal dose of radiation while fighting %2$s", name("death.attack.radiation.player", "en_us"));
		assertEquals("%1$s recebeu uma dose letal de radiação enquanto lutava contra %2$s", name("death.attack.radiation.player", "pt_br"));
	}

	/**
	 * The reactor's sounds, read in the sources: the state property of the output band with its
	 * limits 40 and 80, and one state-based loop for the block that answers nothing at 0 and the
	 * reactor loop with the low, medium or high geiger counter at 1, 2 and 3.
	 */
	@Test
	void reactorLoopsFollowTheOutputLevel() throws IOException {
		Path sources = Path.of("src/main/java/com/goodoldtimes/ic2");
		String block = Files.readString(sources.resolve("ReactorBlock.java")).replaceAll("\\s+", " ");
		assertTrue(block.contains("OUTPUT_LEVEL = IntegerProperty.create(\"output_level\", 0, 3);"), "ReactorBlock has no output_level 0..3");
		assertTrue(block.contains("MEDIUM_OUTPUT = 40;") && block.contains("HIGH_OUTPUT = 80;"), "the bands do not start at 40 and 80");
		assertTrue(block.contains("builder.add(ACTIVE, OUTPUT_LEVEL);"), "OUTPUT_LEVEL is not in the state");
		String reactor = Files.readString(sources.resolve("Ic2Reactor.java"));
		assertEquals(1, reactor.lines().filter(line -> line.strip().startsWith("Ic2Sounds.blockLoop(")).count(), "one loop registration");
		String flat = reactor.replaceAll("\\s+", " ");
		assertTrue(flat.contains("Ic2Sounds.blockLoop(NUCLEAR_REACTOR, state -> REACTOR_LOOPS.get(state.getValue(ReactorBlock.OUTPUT_LEVEL)));"),
				"the reactor's loop does not follow OUTPUT_LEVEL");
		assertTrue(flat.contains("REACTOR_LOOPS = List.of( List.of(), "
				+ "List.of(Ic2Sounds.NUCLEAR_REACTOR_LOOP, Ic2Sounds.GEIGER_LOW_EU), "
				+ "List.of(Ic2Sounds.NUCLEAR_REACTOR_LOOP, Ic2Sounds.GEIGER_MED_EU), "
				+ "List.of(Ic2Sounds.NUCLEAR_REACTOR_LOOP, Ic2Sounds.GEIGER_HIGH_EU));"), "the loops of the levels differ");
	}

	/** The spec's "Receitas" table, each recipe compared whole with the file {@code runDatagen} wrote. */
	@Test
	void reactorRecipesAreWrittenAsTheTableSays() throws IOException {
		String alloy = NS + "advanced_alloy";
		String circuit = NS + "advanced_circuit";
		String copper = "#c:ingots/copper";
		String uranium = "#c:ingots/uranium";
		String coal = "#c:dusts/coal";
		String plating = NS + "reactor_plating";
		String cell = NS + "empty_cell";
		assertRecipe("nuclear_reactor", shaped(result("nuclear_reactor", 1), new String[] {"AcA", "CGC", "AcA"},
				"A", alloy, "c", circuit, "C", NS + "reactor_chamber", "G", NS + "ic2_generator"));
		assertRecipe("reactor_chamber", shaped(result("reactor_chamber", 1), new String[] {"ACA", "PMP", "APA"},
				"A", alloy, "C", NS + "heat_disperser", "P", plating, "M", NS + "machine_block"));
		assertRecipe("reactor_plating", shaped(result("reactor_plating", 1), new String[] {" C ", "CAC", " C "}, "C", copper, "A", alloy));
		assertRecipe("heat_disperser", shaped(result("heat_disperser", 1), new String[] {"ici", "CPC"},
				"i", copper, "c", circuit, "C", NS + "coolant_cell", "P", plating));
		assertRecipe("uranium_cell", shapeless(result("uranium_cell", 1), cell, uranium));
		assertRecipe("near_depleted_uranium_cell", shaped(result("near_depleted_uranium_cell", 8), new String[] {"CCC", "CUC", "CCC"},
				"C", cell, "U", uranium));
		assertRecipe("uranium_cell_from_re_enriched_uranium_cell", shapeless(result("uranium_cell", 1), NS + "re_enriched_uranium_cell", coal));
		JsonObject isotope = result("depleted_isotope_cell", 1);
		JsonObject components = new JsonObject();
		components.addProperty("minecraft:damage", 9999);
		isotope.add("components", components);
		assertRecipe("depleted_isotope_cell", shapeless(isotope, NS + "near_depleted_uranium_cell", coal));
	}

	private static void assertRecipe(String name, JsonObject expected) throws IOException {
		assertEquals(expected, read(DATA.resolve("recipe/" + name + ".json")), "recipe " + name);
	}

	private static JsonObject result(String id, int count) {
		JsonObject result = new JsonObject();
		if (count != 1) {
			result.addProperty("count", count);
		}
		result.addProperty("id", NS + id);
		return result;
	}

	/** A shaped recipe; {@code key} alternates symbol and ingredient. */
	private static JsonObject shaped(JsonObject result, String[] pattern, String... key) {
		JsonObject recipe = new JsonObject();
		recipe.addProperty("type", "minecraft:crafting_shaped");
		JsonObject keys = new JsonObject();
		for (int i = 0; i < key.length; i += 2) {
			keys.addProperty(key[i], key[i + 1]);
		}
		recipe.add("key", keys);
		JsonArray rows = new JsonArray();
		for (String row : pattern) {
			rows.add(row);
		}
		recipe.add("pattern", rows);
		recipe.add("result", result);
		return recipe;
	}

	private static JsonObject shapeless(JsonObject result, String... ingredients) {
		JsonObject recipe = new JsonObject();
		recipe.addProperty("type", "minecraft:crafting_shapeless");
		JsonArray list = new JsonArray();
		for (String ingredient : ingredients) {
			list.add(ingredient);
		}
		recipe.add("ingredients", list);
		recipe.add("result", result);
		return recipe;
	}

	@ParameterizedTest
	@MethodSource("names")
	void partIsNamedInBothLanguages(String key, String english, String portuguese) throws IOException {
		assertEquals(english, name(key, "en_us"), "en_us " + key);
		assertEquals(portuguese, name(key, "pt_br"), "pt_br " + key);
	}
}
