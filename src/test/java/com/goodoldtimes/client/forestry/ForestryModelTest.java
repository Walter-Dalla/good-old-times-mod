package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.List;

import com.goodoldtimes.client.core.SheetPixels;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import org.junit.jupiter.api.Test;

/**
 * The block models of the Forestry engines and of the bio generator's item against the boxes the
 * renderers draw, the original's: every pixel of every face reads the same place of the same sheet.
 */
class ForestryModelTest {
	private static final List<String> ENGINES = List.of("peat_fired_engine", "biogas_engine", "electrical_engine");
	/** The boiler as the original renderer draws it. */
	private static final ModelPart BOILER = SheetPixels.part(0, 0, 0, 16, 6, 16);

	@Test
	void theEnginesReadTheirSheetsAsTheMovingParts() throws IOException {
		for (String engine : ENGINES) {
			List<CuboidModelElement> base = SheetPixels.elements(engine + "_base");
			assertEquals(1, base.size(), engine);
			assertSamePixels(base.getFirst(), engine + "_base", 0, BOILER);
			List<CuboidModelElement> item = SheetPixels.elements(engine);
			assertEquals(6, item.size(), engine);
			assertSamePixels(item.get(0), engine + "_base", 0, BOILER);
			assertSamePixels(item.get(1), engine + "_piston", 9, ForestryEngineRenderer.PISTON);
			assertSamePixels(item.get(2), engine + "_extension", 5, ForestryEngineRenderer.SLICE);
			assertSamePixels(item.get(3), engine + "_extension", 7, ForestryEngineRenderer.SLICE);
			assertSamePixels(item.get(4), engine + "_extension", 9, ForestryEngineRenderer.SLICE);
			assertSamePixels(item.get(5), "forestry_engine_trunk_low", 4, ForestryEngineRenderer.TRUNK);
		}
	}

	@Test
	void theEnginesTurnTheirSheetsAsTheOriginal() throws IOException {
		for (String engine : ENGINES) {
			SheetPixels.assertTurnedAsTheOriginal(engine, BOILER, SheetPixels.sheet("block/" + engine + "_base"), true);
			SheetPixels.assertTurnedAsTheOriginal(engine, ForestryEngineRenderer.PISTON, SheetPixels.sheet("block/" + engine + "_piston"), false);
			SheetPixels.assertTurnedAsTheOriginal(engine, ForestryEngineRenderer.TRUNK, SheetPixels.sheet("block/forestry_engine_trunk_low"), false);
		}
	}

	@Test
	void theBioGeneratorsItemReadsItsSheetsAsTheOriginal() throws IOException {
		List<CuboidModelElement> item = SheetPixels.elements("bio_generator");
		assertEquals(4, item.size());
		assertSamePixels(item.get(0), "bio_generator_base", 0, SheetPixels.part(0, 0, 0, 16, 4, 16));
		assertSamePixels(item.get(1), "bio_generator_base", 12, SheetPixels.part(0, 12, 0, 16, 4, 16));
		assertSamePixels(item.get(2), "bio_generator_tank_empty", 0, SheetPixels.part(2, 0, 2, 12, 16, 6));
		assertSamePixels(item.get(3), "bio_generator_tank_product_empty", 0, SheetPixels.part(2, 0, 8, 12, 16, 6));
	}

	private static void assertSamePixels(CuboidModelElement element, String sheet, int bottom, ModelPart part) throws IOException {
		var image = SheetPixels.sheet("block/" + sheet);
		SheetPixels.assertSamePixels(sheet, element, image, bottom, part, image);
	}
}
