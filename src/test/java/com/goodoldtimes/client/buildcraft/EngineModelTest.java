package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.client.core.SheetPixels;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * The engines' block models (the base slab in the world, the whole engine of the item) against the
 * renderer's parts: every pixel of every face reads the same place of the same sheet, and both
 * turn it to each facing as the original did.
 */
class EngineModelTest {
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
	void theItemShowsTheEngineAQuarterIntoItsStroke() throws IOException {
		// at 3.995 pixels the slab is drawn at 4, and the third bellows box is inside it
		assertEquals(3, EngineRenderer.chambers(EngineRenderer.step(0.25F)));
		int slab = 4 + Math.round(EngineRenderer.step(0.25F));
		for (String kind : KINDS) {
			List<CuboidModelElement> elements = SheetPixels.elements(kind);
			assertEquals(5, elements.size(), kind);
			assertSamePixels(kind, elements.get(0), 0);
			assertSamePixels(kind, elements.get(1), 4);
			assertSamePixels(kind, elements.get(2), 4 + EngineRenderer.CHAMBER_PITCH);
			assertSamePixels(kind, elements.get(3), 4);
			assertSamePixels(kind, elements.get(4), slab);
		}
	}

	@Test
	void bothTurnTheSheetsAsTheOriginal() throws IOException {
		for (String kind : KINDS) {
			SheetPixels.assertTurnedAsTheOriginal(kind, EngineRenderer.SLAB, SheetPixels.sheet("entity/engine/" + kind), true);
			SheetPixels.assertTurnedAsTheOriginal(kind, EngineRenderer.TRUNK, SheetPixels.sheet("entity/engine/trunk_blue"), false);
		}
	}

	private static void assertSamePixels(String kind, CuboidModelElement element, int bottom) throws IOException {
		String name = element.faces().values().iterator().next().texture();
		ModelPart part = switch (name) {
			case "#base" -> EngineRenderer.SLAB;
			case "#chamber" -> EngineRenderer.CHAMBER;
			case "#trunk" -> EngineRenderer.TRUNK;
			default -> throw new AssertionError(name);
		};
		String blockSheet = name.equals("#base") ? kind + "_base" : "buildcraft_engine_" + name.substring(1);
		String entitySheet = switch (name) {
			case "#base" -> kind;
			case "#chamber" -> "chamber";
			default -> "trunk_blue";
		};
		SheetPixels.assertSamePixels(kind + " " + name, element, SheetPixels.sheet("block/" + blockSheet), bottom, part,
				SheetPixels.sheet("entity/engine/" + entitySheet));
	}
}
