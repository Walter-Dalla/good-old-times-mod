package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the data of the novas written by {@code runDatagen} and the lang files as plain files. No game class is loaded. */
class Ee2NovaDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");
	private static final String[] NOVAS = {"nova_catalyst", "nova_cataclysm"};

	@Test
	void bothLanguagesHaveTheNames() throws IOException {
		JsonObject english = read(RESOURCES.resolve("lang/en_us.json"));
		JsonObject portuguese = read(RESOURCES.resolve("lang/pt_br.json"));
		assertEquals("Nova Catalyst", english.get("block.good-old-times.nova_catalyst").getAsString());
		assertEquals("Nova Cataclysm", english.get("block.good-old-times.nova_cataclysm").getAsString());
		assertEquals("Nova", english.get("entity.good-old-times.nova_primed").getAsString());
		assertEquals("Catalisador Nova", portuguese.get("block.good-old-times.nova_catalyst").getAsString());
		assertEquals("Cataclismo Nova", portuguese.get("block.good-old-times.nova_cataclysm").getAsString());
		assertEquals("Nova", portuguese.get("entity.good-old-times.nova_primed").getAsString());
	}

	/** EEMaps.java:1224-1225. */
	@Test
	void recipesAreTheOriginalOnes() throws IOException {
		recipe("nova_catalyst", "minecraft:tnt", "good-old-times:mobius_fuel");
		recipe("nova_cataclysm", "good-old-times:nova_catalyst", "good-old-times:aeternalis_fuel");
	}

	private static void recipe(String nova, String explosive, String fuel) throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + nova + ".json"));
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
		assertEquals(JsonParser.parseString("[\"" + explosive + "\", \"" + fuel + "\"]"), recipe.get("ingredients"));
		assertEquals(JsonParser.parseString("{\"count\": 2, \"id\": \"good-old-times:" + nova + "\"}"), recipe.get("result"));
	}

	@Test
	void eachDropsItself() throws IOException {
		for (String nova : NOVAS) {
			JsonObject pool = read(DATA.resolve("loot_table/blocks/" + nova + ".json")).getAsJsonArray("pools").get(0).getAsJsonObject();
			assertEquals("good-old-times:" + nova, pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
		}
	}

	/** TileNovaCatalyst.java:183-189 and TileNovaCataclysm.java:183-189: the same top and bottom, another side. */
	@Test
	void onlyTheSideTellsThemApart() throws IOException {
		for (String nova : NOVAS) {
			JsonObject textures = read(ASSETS.resolve("models/block/" + nova + ".json")).getAsJsonObject("textures");
			for (String face : new String[] {"top", "side", "bottom"}) {
				assertEquals("good-old-times:block/" + nova + "_" + face, textures.get(face).getAsString());
			}
			assertEquals("good-old-times:block/" + nova, read(ASSETS.resolve("items/" + nova + ".json")).getAsJsonObject("model").get("model").getAsString());
		}
		assertArrayEquals(texture("nova_catalyst_top"), texture("nova_cataclysm_top"));
		assertArrayEquals(texture("nova_catalyst_bottom"), texture("nova_cataclysm_bottom"));
		assertFalse(Arrays.equals(texture("nova_catalyst_side"), texture("nova_cataclysm_side")));
	}

	/** TileNovaCatalyst.java:264 with the lowest and the highest draw. */
	@Test
	void theFuseGoesFromAQuarterToThreeQuarters() {
		assertEquals(30, NovaLevel.CATALYST.drawFuse(bound -> 0));
		assertEquals(89, NovaLevel.CATALYST.drawFuse(bound -> bound - 1));
		assertEquals(40, NovaLevel.CATACLYSM.drawFuse(bound -> 0));
		assertEquals(119, NovaLevel.CATACLYSM.drawFuse(bound -> bound - 1));
	}

	private static byte[] texture(String name) throws IOException {
		return Files.readAllBytes(RESOURCES.resolve("textures/block/" + name + ".png"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
