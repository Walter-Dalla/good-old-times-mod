package com.goodoldtimes.enderstorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the EnderStorage data written by {@code runDatagen} and the lang files as plain files: the
 * chest's loot table keeps its frequency, the chest and pouch recipes, and the names. No game class
 * is loaded.
 */
class EnderStorageDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path RECIPES = DATA.resolve("recipe");
	/** The colours 0…15 in the frequency's order, as the wool ids name them. */
	private static final List<String> COLOURS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String CHEST_KEY = "block.good-old-times.ender_chest";
	private static final String POUCH_KEY = "item.good-old-times.ender_pouch";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** One pool, one entry: the chest itself, with a {@code copy_components} that includes the frequency. */
	@Test
	void chestDropsItselfWithItsFrequency() throws IOException {
		JsonObject table = read(DATA.resolve("loot_table/blocks/ender_chest.json"));
		assertEquals("minecraft:block", table.get("type").getAsString());
		JsonArray pools = table.getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("good-old-times:ender_chest", entry.get("name").getAsString());
		JsonObject copy = modifier(entry, "minecraft:copy_components");
		assertEquals("block_entity", copy.get("source").getAsString());
		boolean frequency = false;
		for (JsonElement id : copy.getAsJsonArray("include")) {
			frequency |= id.getAsString().equals("good-old-times:ender_frequency");
		}
		assertTrue(frequency, "the frequency is not copied: " + copy);
	}

	@Test
	void chestNames() throws IOException {
		assertEquals("Ender Chest", read(LANG.resolve("en_us.json")).get(CHEST_KEY).getAsString());
		assertEquals("Baú do Ender", read(LANG.resolve("pt_br.json")).get(CHEST_KEY).getAsString());
	}

	@Test
	void pouchNames() throws IOException {
		assertEquals("Ender Pouch", read(LANG.resolve("en_us.json")).get(POUCH_KEY).getAsString());
		assertEquals("Bolsa do Ender", read(LANG.resolve("pt_br.json")).get(POUCH_KEY).getAsString());
	}

	/** The mod's recipes named {@code ender_*} are the 16 chests, the 16 pouches and the recolouring, nothing more. */
	@Test
	void recipeFolderHoldsTheThirtyThreeEnderRecipes() throws IOException {
		Set<String> expected = new TreeSet<>();
		for (String colour : COLOURS) {
			expected.add("ender_chest_" + colour + ".json");
			expected.add("ender_pouch_" + colour + ".json");
		}
		expected.add("ender_chest_dye.json");
		Set<String> found = new TreeSet<>();
		try (Stream<Path> files = Files.list(RECIPES)) {
			files.map(file -> file.getFileName().toString()).filter(name -> name.startsWith("ender_")).forEach(found::add);
		}
		assertEquals(33, expected.size());
		assertEquals(expected, found);
	}

	/** Chest: blaze rods, the wool, obsidian, a chest and a pearl; born with the wool's colour on all three buttons. */
	@Test
	void eachChestRecipeTakesTheColourOfItsWool() throws IOException {
		for (int i = 0; i < COLOURS.size(); i++) {
			String colour = COLOURS.get(i);
			JsonObject recipe = read(RECIPES.resolve("ender_chest_" + colour + ".json"));
			assertShaped(recipe, colour, List.of("bWb", "OCO", "bpb"), "good-old-times:ender_chest", i);
			JsonObject key = recipe.getAsJsonObject("key");
			assertEquals("minecraft:blaze_rod", key.get("b").getAsString(), colour);
			assertEquals("minecraft:obsidian", key.get("O").getAsString(), colour);
			assertEquals("minecraft:chest", key.get("C").getAsString(), colour);
			assertEquals("minecraft:ender_pearl", key.get("p").getAsString(), colour);
		}
	}

	/** Pouch: blaze powder, leather, a pearl and the wool; born with the wool's colour on all three dots. */
	@Test
	void eachPouchRecipeTakesTheColourOfItsWool() throws IOException {
		for (int i = 0; i < COLOURS.size(); i++) {
			String colour = COLOURS.get(i);
			JsonObject recipe = read(RECIPES.resolve("ender_pouch_" + colour + ".json"));
			assertShaped(recipe, colour, List.of("blb", "lpl", "bWb"), "good-old-times:ender_pouch", i);
			JsonObject key = recipe.getAsJsonObject("key");
			assertEquals("minecraft:blaze_powder", key.get("b").getAsString(), colour);
			assertEquals("minecraft:leather", key.get("l").getAsString(), colour);
			assertEquals("minecraft:ender_pearl", key.get("p").getAsString(), colour);
		}
	}

	@Test
	void recolouringIsItsOwnRecipeType() throws IOException {
		assertEquals("good-old-times:ender_chest_dye", read(RECIPES.resolve("ender_chest_dye.json")).get("type").getAsString());
	}

	/** A shaped recipe with {@code pattern}, W = the wool of {@code colour}, one {@code result} on frequency {@code index} × 273 (the colour on all three). */
	private static void assertShaped(JsonObject recipe, String colour, List<String> pattern, String result, int index) {
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), colour);
		List<String> rows = new ArrayList<>();
		recipe.getAsJsonArray("pattern").forEach(row -> rows.add(row.getAsString()));
		assertEquals(pattern, rows, colour);
		assertEquals("minecraft:" + colour + "_wool", recipe.getAsJsonObject("key").get("W").getAsString(), colour);
		JsonObject output = recipe.getAsJsonObject("result");
		assertEquals(result, output.get("id").getAsString(), colour);
		assertTrue(!output.has("count") || output.get("count").getAsInt() == 1, colour + ": count " + output.get("count"));
		assertEquals(index * 273, output.getAsJsonObject("components").get("good-old-times:ender_frequency").getAsInt(), colour);
	}

	/** The entry's modifier of {@code type}, whether the entry has one modifier or a list. */
	private static JsonObject modifier(JsonObject entry, String type) {
		JsonElement modifiers = entry.get("modifier");
		assertTrue(modifiers != null, "no modifier: " + entry);
		JsonArray list = modifiers.isJsonArray() ? modifiers.getAsJsonArray() : new JsonArray();
		if (!modifiers.isJsonArray()) {
			list.add(modifiers);
		}
		for (JsonElement modifier : list) {
			if (modifier.getAsJsonObject().get("type").getAsString().equals(type)) {
				return modifier.getAsJsonObject();
			}
		}
		throw new AssertionError("no " + type + " in " + entry);
	}
}
