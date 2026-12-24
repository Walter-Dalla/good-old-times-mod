package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.client.core.SheetPixels;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * The engines' block models (the base slab in the world, the whole engine of the item) against the
 * renderer's parts: every pixel of every face reads the same place of the same sheet, and both
 * turn it to each facing as the original did.
 */
class EngineModelTest {
	/** Height of the base slab, where every moving part starts, in pixels. */
	private static final int BASE_HEIGHT = 4;
	/** The item's boxes are on whole pixels: this far, at most, from where the renderer draws them. */
	private static final float WHOLE_PIXEL = 0.01F;
	private static final List<String> KINDS = List.of("redstone_engine", "steam_engine", "combustion_engine");

	@Test
	void theBaseSlabReadsItsSheetAsTheMovingSlab() throws IOException {
		for (String kind : KINDS) {
			List<CuboidModelElement> elements = SheetPixels.elements(kind + "_base");
			assertEquals(1, elements.size(), kind);
			assertEquals(Set.of(Direction.values()), elements.getFirst().faces().keySet(), kind);
			assertSamePixels(kind, elements.getFirst(), 0);
		}
	}

	@Test
	void theItemShowsTheStrokeAtAQuarter() throws IOException {
		assertEquals(0.25F, EngineRenderer.ITEM_PROGRESS);
		List<EngineRenderer.Box> boxes = EngineRenderer.boxes(EngineRenderer.ITEM_PROGRESS);
		assertEquals(List.of(EngineRenderer.SLAB, EngineRenderer.CHAMBER, EngineRenderer.CHAMBER, EngineRenderer.CHAMBER, EngineRenderer.TRUNK),
				boxes.stream().map(EngineRenderer.Box::part).toList());
		assertEquals(3.995F, boxes.getFirst().offset(), 1e-5F);
		for (String kind : KINDS) {
			List<CuboidModelElement> elements = SheetPixels.elements(kind);
			assertEquals(1 + boxes.size(), elements.size(), kind);
			assertSamePixels(kind, elements.getFirst(), 0);
			for (int i = 0; i < boxes.size(); i++) {
				EngineRenderer.Box box = boxes.get(i);
				CuboidModelElement element = elements.get(1 + i);
				int bottom = BASE_HEIGHT + Math.round(box.offset());
				assertEquals(BASE_HEIGHT + box.offset(), bottom, WHOLE_PIXEL, kind);
				assertSame(box.part(), part(element), kind);
				assertSamePixels(kind, element, bottom);
			}
		}
	}

	@Test
	void bothTurnTheSheetsAsTheOriginal() throws IOException {
		for (String kind : KINDS) {
			SheetPixels.assertTurnedAsTheOriginal(kind, EngineRenderer.SLAB, SheetPixels.sheet("entity/engine/" + kind), true);
			SheetPixels.assertTurnedAsTheOriginal(kind, EngineRenderer.TRUNK, SheetPixels.sheet("entity/engine/trunk_blue"), false);
		}
	}

	/** The name of the texture of the element's faces, the same on all of them. */
	private static String textureName(CuboidModelElement element) {
		List<String> names = element.faces().values().stream().map(CuboidFace::texture).distinct().toList();
		assertEquals(1, names.size(), names.toString());
		return names.getFirst();
	}

	private static ModelPart part(CuboidModelElement element) {
		String name = textureName(element);
		return switch (name) {
			case "#base" -> EngineRenderer.SLAB;
			case "#chamber" -> EngineRenderer.CHAMBER;
			case "#trunk" -> EngineRenderer.TRUNK;
			default -> throw new AssertionError(name);
		};
	}

	private static void assertSamePixels(String kind, CuboidModelElement element, int bottom) throws IOException {
		String name = textureName(element);
		String blockSheet = name.equals("#base") ? kind + "_base" : "buildcraft_engine_" + name.substring(1);
		String entitySheet = switch (name) {
			case "#base" -> kind;
			case "#chamber" -> "chamber";
			default -> "trunk_blue";
		};
		SheetPixels.assertSamePixels(kind + " " + name, element, SheetPixels.sheet("block/" + blockSheet), bottom, part(element),
				SheetPixels.sheet("entity/engine/" + entitySheet));
	}
}
