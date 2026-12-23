package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.CropSpecies;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the crop data written by {@code runDatagen} and the textures as plain files: a model and a
 * texture for every species and size of {@link CropSpecies}, the sticks, the block states and the
 * loot. No game class is loaded.
 */
class Ic2CropsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String plantName(CropCard card, int size) {
		return "crop/" + card.name().toLowerCase(Locale.ROOT).replace(' ', '_') + "_" + size;
	}

	/** The model {@code block/<name>} is the game's crop shape with the texture of the same name, and the texture exists. */
	private static void assertCropModel(String name) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/" + name + ".json"));
		assertEquals("minecraft:block/crop", model.get("parent").getAsString(), "parent of " + name);
		assertEquals("good-old-times:block/" + name, model.getAsJsonObject("textures").get("crop").getAsString(), "texture of " + name);
		assertTrue(Files.isRegularFile(TEXTURES.resolve("block/" + name + ".png")), "missing texture of " + name);
	}

	@Test
	void everySpeciesHasAModelForEachSize() throws IOException {
		for (CropCard card : CropSpecies.all()) {
			for (int size = 1; size <= card.maxSize(); size++) {
				assertCropModel(plantName(card, size));
			}
		}
	}

	/**
	 * The eight plants of today's game (ids 20 to 27, 28 species in all) have a model and a texture per
	 * size, and the block's species property reaches the last of them (state value 28).
	 */
	@Test
	void modernSpeciesHaveAModelPerSize() throws IOException {
		assertTrue(CropSpecies.all().size() >= 28, "species registered");
		String[] names = {"carrot", "potato", "beetroot", "sweet_berry", "glow_berry", "bamboo", "torchflower", "pitcher_plant"};
		int[] largest = {3, 4, 4, 4, 3, 3, 3, 5};
		int images = 0;
		for (int i = 0; i < names.length; i++) {
			assertEquals(largest[i], CropSpecies.byId(20 + i).maxSize(), names[i]);
			for (int size = 1; size <= largest[i]; size++) {
				assertCropModel("crop/" + names[i] + "_" + size);
				images++;
			}
		}
		assertEquals(29, images);
		JsonObject variants = read(ASSETS.resolve("blockstates/crop.json")).getAsJsonObject("variants");
		assertEquals("good-old-times:block/crop/pitcher_plant_5",
				variants.getAsJsonObject("double=false,size=5,species=28").get("model").getAsString());
		assertEquals("good-old-times:block/crop/carrot_3",
				variants.getAsJsonObject("double=false,size=7,species=21").get("model").getAsString());
	}

	@Test
	void theSingleAndTheDoubleStickHaveTheirModels() throws IOException {
		assertCropModel("crop/stick");
		assertCropModel("crop/double_stick");
	}

	@Test
	void everyStateOfTheBlockHasAModel() throws IOException {
		int largest = CropSpecies.all().stream().mapToInt(CropCard::maxSize).max().orElseThrow();
		JsonObject variants = read(ASSETS.resolve("blockstates/crop.json")).getAsJsonObject("variants");
		assertEquals((CropSpecies.all().size() + 1) * largest * 2, variants.size(), "states of the crop sticks");
		assertEquals("good-old-times:block/crop/stick",
				variants.getAsJsonObject("double=false,size=1,species=0").get("model").getAsString());
		assertEquals("good-old-times:block/crop/double_stick",
				variants.getAsJsonObject("double=true,size=1,species=0").get("model").getAsString());
		CropCard wheat = CropSpecies.WHEAT;
		assertEquals("good-old-times:block/" + plantName(wheat, 7),
				variants.getAsJsonObject("double=false,size=7,species=" + (wheat.id() + 1)).get("model").getAsString());
		CropCard weed = CropSpecies.WEED;
		assertEquals("good-old-times:block/" + plantName(weed, 3),
				variants.getAsJsonObject("double=false,size=7,species=" + (weed.id() + 1)).get("model").getAsString(),
				"a size past the species' largest shows its largest");
	}

	@Test
	void theSticksDropThemselves() throws IOException {
		String loot = read(DATA.resolve("loot_table/blocks/crop.json")).toString();
		assertTrue(loot.contains("\"name\":\"good-old-times:crop\""), loot);
	}

	/**
	 * The crop-matron: the 1.95b recipe (circuit, chest, circuit / stick, casing, stick / three
	 * sticks), a machine casing as loot, one cube turned four ways with its own top and
	 * bottom, which do not turn, and its screen texture.
	 */
	@Test
	void cropmatronRecipeLootAndModelsAreWritten() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/cropmatron.json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals("[\"cBc\",\"CMC\",\"CCC\"]", recipe.get("pattern").toString());
		JsonObject key = recipe.getAsJsonObject("key");
		assertEquals("\"good-old-times:electronic_circuit\"", key.get("c").toString());
		assertEquals("\"minecraft:chest\"", key.get("B").toString());
		assertEquals("\"good-old-times:crop\"", key.get("C").toString());
		assertEquals("\"good-old-times:machine_block\"", key.get("M").toString());
		assertEquals("good-old-times:cropmatron", recipe.getAsJsonObject("result").get("id").getAsString());

		String loot = read(DATA.resolve("loot_table/blocks/cropmatron.json")).toString();
		assertTrue(loot.contains("\"name\":\"good-old-times:machine_block\"") && !loot.contains("good-old-times:cropmatron"), loot);

		JsonObject model = read(ASSETS.resolve("models/block/cropmatron.json"));
		assertEquals("minecraft:block/cube", model.get("parent").getAsString());
		JsonObject textures = model.getAsJsonObject("textures");
		assertEquals("good-old-times:block/cropmatron_front", textures.get("north").getAsString());
		assertEquals("good-old-times:block/cropmatron_top", textures.get("up").getAsString());
		assertEquals("good-old-times:block/cropmatron_bottom", textures.get("down").getAsString());
		for (String face : new String[] {"south", "east", "west"}) {
			assertEquals("good-old-times:block/cropmatron_side", textures.get(face).getAsString(), face);
		}
		for (String face : new String[] {"front", "side", "top", "bottom"}) {
			BufferedImage image = ImageIO.read(TEXTURES.resolve("block/cropmatron_" + face + ".png").toFile());
			assertEquals("16x16", image.getWidth() + "x" + image.getHeight(), face);
		}
		assertTrue(Files.isRegularFile(TEXTURES.resolve("gui/container/cropmatron.png")), "missing screen texture");
		JsonObject variants = read(ASSETS.resolve("blockstates/cropmatron.json")).getAsJsonObject("variants");
		assertEquals(8, variants.size(), "states of the crop-matron");
		for (String state : variants.keySet()) {
			assertEquals("good-old-times:block/cropmatron", variants.getAsJsonObject(state).get("model").getAsString(), state);
			assertTrue(variants.getAsJsonObject(state).get("uvlock").getAsBoolean(), state + " turns its top");
		}
		assertTrue(Files.isRegularFile(ASSETS.resolve("items/cropmatron.json")), "missing item model");
	}

	/**
	 * The cropnalyzer: the 1.95b recipe (two insulated copper cables / redstone, glass, redstone /
	 * redstone, circuit, redstone), a flat item model and its item and screen textures.
	 */
	@Test
	void cropnalyzerRecipeAndModelAreWritten() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/cropnalyzer.json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals("[\"cc \",\"RGR\",\"RCR\"]", recipe.get("pattern").toString());
		JsonObject key = recipe.getAsJsonObject("key");
		assertEquals("\"good-old-times:copper_cable\"", key.get("c").toString());
		assertEquals("\"minecraft:redstone\"", key.get("R").toString());
		assertEquals("\"minecraft:glass\"", key.get("G").toString());
		assertEquals("\"good-old-times:electronic_circuit\"", key.get("C").toString());
		assertEquals("good-old-times:cropnalyzer", recipe.getAsJsonObject("result").get("id").getAsString());
		assertEquals(1, recipe.getAsJsonObject("result").has("count") ? recipe.getAsJsonObject("result").get("count").getAsInt() : 1);

		JsonObject model = read(ASSETS.resolve("models/item/cropnalyzer.json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString());
		assertEquals("good-old-times:item/cropnalyzer", model.getAsJsonObject("textures").get("layer0").getAsString());
		assertTrue(Files.isRegularFile(ASSETS.resolve("items/cropnalyzer.json")), "missing item definition");
		for (String texture : new String[] {"item/cropnalyzer", "gui/container/cropnalyzer"}) {
			assertTrue(Files.isRegularFile(TEXTURES.resolve(texture + ".png")), "missing texture " + texture);
		}
	}
}
