package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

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
}
