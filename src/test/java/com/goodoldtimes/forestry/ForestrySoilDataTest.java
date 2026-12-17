package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the data of Forestry's humus and farm germlings written by {@code runDatagen} and the lang
 * files as plain JSON. No game class is loaded.
 */
class ForestrySoilDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	private static final List<String> GERMLINGS = List.of("sapling_germling", "rubber_germling", "mushroom_germling");
	/**
	 * What a planter spares whatever the machine area: the original's list, read by today's ids. The
	 * pipes and the cables are added from their kinds.
	 */
	private static final String HOLY = """
			good-old-times:humus good-old-times:bog_earth
			good-old-times:peat_fired_engine good-old-times:biogas_engine good-old-times:electrical_engine good-old-times:bio_generator
			good-old-times:rain_tank good-old-times:bottler good-old-times:fermenter good-old-times:still good-old-times:squeezer
			good-old-times:carpenter good-old-times:moistener good-old-times:forestry_centrifuge
			minecraft:redstone_torch minecraft:redstone_wall_torch minecraft:lever minecraft:bricks
			minecraft:stone_bricks minecraft:mossy_stone_bricks minecraft:cracked_stone_bricks minecraft:chiseled_stone_bricks
			minecraft:bedrock minecraft:chest minecraft:cobblestone minecraft:mossy_cobblestone minecraft:nether_bricks
			minecraft:torch minecraft:wall_torch
			minecraft:oak_planks minecraft:spruce_planks minecraft:birch_planks minecraft:jungle_planks minecraft:acacia_planks
			minecraft:dark_oak_planks minecraft:pale_oak_planks minecraft:crimson_planks minecraft:warped_planks
			minecraft:mangrove_planks minecraft:bamboo_planks minecraft:cherry_planks minecraft:poplar_planks
			good-old-times:redstone_engine good-old-times:steam_engine good-old-times:combustion_engine
			good-old-times:personal_safe good-old-times:trade_o_mat good-old-times:reinforced_stone good-old-times:reinforced_glass
			good-old-times:reinforced_door""";

	/** The machines of the planters, harvesters and mills, as they join the tag. */
	private static final Set<String> FARM_MACHINES = Set.of(NS + "arboretum", NS + "forestry_farm", NS + "pumpkin_farm", NS + "peat_bog",
			NS + "mushroom_farm", NS + "netherwart_farm", NS + "rubber_plantation", NS + "logger", NS + "combine", NS + "pumpkin_harvester",
			NS + "turbary", NS + "cacti_harvester", NS + "mushroom_picker", NS + "sugar_cane_harvester", NS + "infernal_combine",
			NS + "rubber_harvester", NS + "forester", NS + "rainmaker", NS + "forestry_treetap");

	private static String only(JsonObject blockstate) {
		JsonObject variants = blockstate.getAsJsonObject("variants");
		assertEquals(Set.of(""), variants.keySet());
		return variants.getAsJsonObject("").get("model").getAsString();
	}

	private static JsonObject model(String id) throws IOException {
		return ForestryDataTest.read(ASSETS.resolve("models/block/" + id + ".json"));
	}

	/** The names of the items of the one pool of a block's loot table. */
	private static List<String> drops(String id) throws IOException {
		JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size(), id);
		return pools.get(0).getAsJsonObject().getAsJsonArray("entries").asList().stream().map(JsonElement::getAsJsonObject)
				.map(entry -> entry.get("name").getAsString()).toList();
	}

	/** One model for every state, over a texture that exists; humus drops itself, a tree germling its sapling. */
	@Test
	void humusAndGermlingsHaveModelsAndLoot() throws IOException {
		assertEquals(NS + "block/humus", only(ForestryDataTest.read(ASSETS.resolve("blockstates/humus.json"))));
		assertEquals("minecraft:block/cube_all", model("humus").get("parent").getAsString());
		assertEquals(NS + "block/humus", model("humus").getAsJsonObject("textures").get("all").getAsString());
		assertTrue(Files.isRegularFile(ASSETS.resolve("items/humus.json")));
		for (String id : GERMLINGS) {
			assertEquals(NS + "block/" + id, only(ForestryDataTest.read(ASSETS.resolve("blockstates/" + id + ".json"))));
			assertEquals("minecraft:block/cross", model(id).get("parent").getAsString());
			assertEquals(NS + "block/" + id, model(id).getAsJsonObject("textures").get("cross").getAsString());
			assertTrue(Files.notExists(ASSETS.resolve("items/" + id + ".json")), id + " has an item");
		}
		for (String id : List.of("humus", "sapling_germling", "rubber_germling", "mushroom_germling")) {
			assertTrue(Files.isRegularFile(TEXTURES.resolve("block/" + id + ".png")), id);
		}
		assertEquals(List.of(NS + "humus"), drops("humus"));
		assertEquals(List.of("minecraft:oak_sapling"), drops("sapling_germling"));
		assertEquals(List.of(NS + "rubber_sapling"), drops("rubber_germling"));
	}

	/** One roll between the two, with no weight that favours either. */
	@Test
	void mushroomGermlingDropsEitherMushroom() throws IOException {
		assertEquals(List.of("minecraft:brown_mushroom", "minecraft:red_mushroom"), drops("mushroom_germling"));
		JsonObject pool = ForestryDataTest.read(DATA.resolve("loot_table/blocks/mushroom_germling.json")).getAsJsonArray("pools").get(0)
				.getAsJsonObject();
		assertEquals(1.0, pool.has("rolls") ? pool.get("rolls").getAsDouble() : 1.0);
		for (JsonElement entry : pool.getAsJsonArray("entries")) {
			assertEquals(1, entry.getAsJsonObject().has("weight") ? entry.getAsJsonObject().get("weight").getAsInt() : 1);
		}
	}

	@Test
	void humusRecipes() throws IOException {
		for (Map.Entry<String, String> recipe : Map.of("humus_from_compost", NS + "compost", "humus_from_fertilizer",
				NS + "forestry_fertilizer").entrySet()) {
			JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/" + recipe.getKey() + ".json"));
			assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
			assertEquals(List.of("###", "#X#", "###"), json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
			Map<String, String> key = new TreeMap<>();
			json.getAsJsonObject("key").entrySet().forEach(pair -> key.put(pair.getKey(), pair.getValue().getAsString()));
			assertEquals(Map.of("#", "minecraft:dirt", "X", recipe.getValue()), key);
			assertEquals(NS + "humus", json.getAsJsonObject("result").get("id").getAsString());
			assertEquals(8, json.getAsJsonObject("result").get("count").getAsInt());
		}
	}

	/** The farm machines, which come from their own areas, are the only other members. */
	@Test
	void holyTagHoldsTheOriginalListAndNoGermling() throws IOException {
		Set<String> expected = new TreeSet<>(Arrays.asList(HOLY.split("\\s+")));
		PipeKind.buildcraft().forEach(kind -> expected.add(NS + kind.id()));
		Stream.of(LogisticsPipeKind.values()).forEach(kind -> expected.add(NS + kind.id()));
		assertEquals(13, CableType.values().length);
		Stream.of(CableType.values()).forEach(type -> expected.add(NS + type.id()));
		Set<String> tag = new TreeSet<>();
		ForestryDataTest.read(DATA.resolve("tags/block/planter_holy.json")).getAsJsonArray("values")
				.forEach(value -> tag.add(value.getAsString()));
		for (String id : GERMLINGS) {
			assertTrue(!tag.contains(NS + id), id + " is holy");
		}
		Set<String> missing = new TreeSet<>(expected);
		missing.removeAll(tag);
		assertEquals(Set.of(), missing);
		Set<String> others = new TreeSet<>(tag);
		others.removeAll(expected);
		others.removeAll(FARM_MACHINES);
		assertEquals(Set.of(), others);
	}

	@Test
	void soilNames() throws IOException {
		names("en_us", Map.of("humus", "Humus", "sapling_germling", "Farm Sapling", "mushroom_germling", "Farm Mushroom",
				"rubber_germling", "Farm Rubber Tree Sapling"));
		names("pt_br", Map.of("humus", "Húmus", "sapling_germling", "Muda de Fazenda", "mushroom_germling", "Cogumelo de Fazenda",
				"rubber_germling", "Muda de Seringueira de Fazenda"));
	}

	private static void names(String language, Map<String, String> expected) throws IOException {
		JsonObject json = ForestryDataTest.read(LANG.resolve(language + ".json"));
		for (Map.Entry<String, String> name : expected.entrySet()) {
			assertEquals(name.getValue(), json.get("block.good-old-times." + name.getKey()).getAsString(), language + " " + name.getKey());
		}
	}
}
