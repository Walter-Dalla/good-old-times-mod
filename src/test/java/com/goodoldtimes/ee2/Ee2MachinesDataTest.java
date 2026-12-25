package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/** Reads the data of the machines written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class Ee2MachinesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");
	private static final List<String> IDS = List.of("energy_condenser", "dark_matter_furnace", "red_matter_furnace");

	@Test
	void bothLanguagesHaveTheNames() throws IOException {
		assertNames("energy_condenser", "Energy Condenser", "Condensador de Energia");
		assertNames("dark_matter_furnace", "DM Furnace", "Fornalha de Matéria Escura");
		assertNames("red_matter_furnace", "RM Furnace", "Fornalha de Matéria Vermelha");
	}

	/** EEMaps.java:1189. */
	@Test
	void theCondenserRecipeIsTheOriginalOne() throws IOException {
		assertRecipe("energy_condenser", "[\"ODO\", \"DAD\", \"ODO\"]",
				"{\"O\": \"minecraft:obsidian\", \"D\": \"minecraft:diamond\", \"A\": \"good-old-times:alchemical_chest\"}");
	}

	/** EEMaps.java:1182-1183. */
	@Test
	void theFurnaceRecipesAreTheOriginalOnes() throws IOException {
		assertRecipe("dark_matter_furnace", "[\"DDD\", \"DFD\", \"DDD\"]",
				"{\"D\": \"good-old-times:dark_matter_block\", \"F\": \"minecraft:furnace\"}");
		assertRecipe("red_matter_furnace", "[\" R \", \"RFR\"]",
				"{\"R\": \"good-old-times:red_matter_block\", \"F\": \"good-old-times:dark_matter_furnace\"}");
	}

	/** TileDMFurnace.java:554-562 and TileRMFurnace.java:548-556: one front, burning or not, and the matter block around it. */
	@Test
	void theFurnacesShowTheMatterBlockAroundTheirFront() throws IOException {
		for (String matter : List.of("dark_matter", "red_matter")) {
			JsonObject textures = read(ASSETS.resolve("models/block/" + matter + "_furnace.json")).getAsJsonObject("textures");
			assertEquals("good-old-times:block/" + matter + "_furnace_front", textures.get("front").getAsString());
			assertEquals("good-old-times:block/" + matter + "_block", textures.get("side").getAsString());
			assertEquals("good-old-times:block/" + matter + "_block", textures.get("top").getAsString());
			assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/block/" + matter + "_furnace_front.png")));
			assertEquals(4, read(ASSETS.resolve("blockstates/" + matter + "_furnace.json")).getAsJsonObject("variants").size());
		}
	}

	@Test
	void theyDropThemselvesToAPickaxe() throws IOException {
		for (String id : IDS) {
			JsonObject loot = read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json"));
			JsonObject entry = loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
			assertEquals("good-old-times:" + id, entry.get("name").getAsString());
			assertTrue(read(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json")).getAsJsonArray("values")
					.contains(new JsonPrimitive("good-old-times:" + id)));
		}
	}

	/** TileCondenser.java:884-893: the front, the sides, and the top below as well. */
	@Test
	void theCondenserItemIsACube() throws IOException {
		JsonObject textures = read(ASSETS.resolve("models/block/energy_condenser_item.json")).getAsJsonObject("textures");
		for (String[] face : new String[][] {{"front", "front"}, {"side", "side"}, {"top", "top"}, {"bottom", "top"}}) {
			assertEquals("good-old-times:block/energy_condenser_" + face[1], textures.get(face[0]).getAsString());
			assertTrue(Files.isRegularFile(RESOURCES.resolve("textures/block/energy_condenser_" + face[1] + ".png")));
		}
	}

	private static void assertNames(String id, String english, String portuguese) throws IOException {
		assertEquals(english, read(RESOURCES.resolve("lang/en_us.json")).get("block.good-old-times." + id).getAsString());
		assertEquals(portuguese, read(RESOURCES.resolve("lang/pt_br.json")).get("block.good-old-times." + id).getAsString());
	}

	private static void assertRecipe(String id, String pattern, String key) throws IOException {
		JsonObject recipe = read(DATA.resolve("good-old-times/recipe/" + id + ".json"));
		assertEquals(JsonParser.parseString(pattern), recipe.get("pattern"));
		assertEquals(JsonParser.parseString(key), recipe.get("key"));
		assertEquals(JsonParser.parseString("{\"id\": \"good-old-times:" + id + "\"}"), recipe.get("result"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
