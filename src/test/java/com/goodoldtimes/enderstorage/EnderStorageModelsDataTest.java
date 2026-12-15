package com.goodoldtimes.enderstorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the EnderStorage item models written by {@code runDatagen} as plain files: the chest item
 * is drawn by its special model renderer and the pouch is the bag and three button dots. No game
 * class is loaded.
 */
class EnderStorageModelsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path ITEMS = ASSETS.resolve("items");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures/item/ender_pouch");
	private static final String POUCH = "good-old-times:item/ender_pouch/";
	/** The colours 0…15 in the frequency's order. */
	private static final List<String> COLOURS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** A special model whose renderer is {@code good-old-times:ender_chest}, over a base model that exists. */
	@Test
	void chestItemIsDrawnAsTheChest() throws IOException {
		JsonObject model = read(ITEMS.resolve("ender_chest.json")).getAsJsonObject("model");
		assertEquals("minecraft:special", model.get("type").getAsString());
		assertEquals("good-old-times:ender_chest", model.getAsJsonObject("model").get("type").getAsString());
		String base = model.get("base").getAsString();
		assertTrue(base.startsWith("good-old-times:"), base);
		assertTrue(Files.isRegularFile(ASSETS.resolve("models/" + base.substring("good-old-times:".length()) + ".json")), base);
	}

	/**
	 * Four layers as the original's sprite: the bag (open while {@code good-old-times:ender_open}),
	 * then for button {@code index} 0, 1, 2 a range dispatch on {@code good-old-times:ender_colour}
	 * with one entry per colour 0…15 showing {@code button_<index + 1>_<colour name>}.
	 */
	@Test
	void pouchIsTheBagAndThreeButtonDots() throws IOException {
		JsonObject model = read(ITEMS.resolve("ender_pouch.json")).getAsJsonObject("model");
		assertEquals("minecraft:composite", model.get("type").getAsString());
		JsonArray layers = model.getAsJsonArray("models");
		assertEquals(4, layers.size());

		JsonObject bag = layers.get(0).getAsJsonObject();
		assertEquals("minecraft:condition", bag.get("type").getAsString());
		assertEquals("good-old-times:ender_open", bag.get("property").getAsString());
		assertEquals(POUCH + "open", plain(bag.getAsJsonObject("on_true")));
		assertEquals(POUCH + "closed", plain(bag.getAsJsonObject("on_false")));

		for (int index = 0; index < 3; index++) {
			JsonObject dot = layers.get(index + 1).getAsJsonObject();
			assertEquals("minecraft:range_dispatch", dot.get("type").getAsString());
			assertEquals("good-old-times:ender_colour", dot.get("property").getAsString());
			assertEquals(index, dot.get("index").getAsInt());
			JsonArray entries = dot.getAsJsonArray("entries");
			assertEquals(COLOURS.size(), entries.size());
			for (int colour = 0; colour < COLOURS.size(); colour++) {
				JsonObject entry = entries.get(colour).getAsJsonObject();
				assertEquals(colour, entry.get("threshold").getAsFloat());
				assertEquals(POUCH + "button_" + (index + 1) + "_" + COLOURS.get(colour), plain(entry.getAsJsonObject("model")));
			}
		}
	}

	/** One flat model per pouch texture: the two bags and 3 × 16 dots, each on its own texture. */
	@Test
	void pouchHasFiftyFlatModels() throws IOException {
		List<String> names = new ArrayList<>(List.of("open", "closed"));
		for (int button = 1; button <= 3; button++) {
			for (String colour : COLOURS) {
				names.add("button_" + button + "_" + colour);
			}
		}
		assertEquals(50, names.size());
		for (String name : names) {
			JsonObject model = read(ASSETS.resolve("models/item/ender_pouch/" + name + ".json"));
			assertEquals("minecraft:item/generated", model.get("parent").getAsString(), name);
			assertEquals(POUCH + name, model.getAsJsonObject("textures").get("layer0").getAsString(), name);
			assertTrue(Files.isRegularFile(TEXTURES.resolve(name + ".png")), name);
		}
	}

	/** The model id of a {@code minecraft:model} item model. */
	private static String plain(JsonObject itemModel) {
		assertEquals("minecraft:model", itemModel.get("type").getAsString());
		return itemModel.get("model").getAsString();
	}
}
