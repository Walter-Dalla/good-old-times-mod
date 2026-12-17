package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.Blueprint.Cell;
import com.goodoldtimes.forestry.cultivation.PlanterKind.Layout;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** The seven planters; the counts are measured over the planes of the original's planters. */
class PlanterKindTest {
	/** The game's saplings tag holds the rubber sapling as well. */
	private static final Predicate<String> SAPLINGS = Set.of("minecraft:oak_sapling",
			"minecraft:mangrove_propagule", "good-old-times:rubber_sapling")::contains;

	/** How many cells of this sort the lowest layer has. */
	private static int count(Blueprint blueprint, Cell cell) {
		Blueprint.Walk walk = blueprint.walk();
		int layer = walk.y();
		int count = 0;
		while (!walk.finished() && walk.y() == layer) {
			if (walk.cell() == cell) {
				count++;
			}
			walk.advance();
		}
		return count;
	}

	private static void assertCells(PlanterKind kind, int ground, int water, int plants) {
		assertEquals(ground, count(kind.soil(), Cell.GROUND), kind + " ground");
		assertEquals(water, count(kind.soil(), Cell.WATER), kind + " water");
		assertEquals(plants, count(kind.plantation(), Cell.PLANT), kind + " plants");
	}

	/** The box, "from -> to" counted from the planter, and the cells of one layer. */
	private static void assertSite(PlanterKind kind, String box, int clear, int ignored) {
		Blueprint.Walk walk = kind.site().walk();
		String from = walk.x() + "," + walk.y() + "," + walk.z();
		String to = "";
		while (!walk.finished()) {
			to = walk.x() + "," + walk.y() + "," + walk.z();
			walk.advance();
		}
		assertEquals(box, from + " -> " + to, kind.toString());
		assertEquals(clear, count(kind.site(), Cell.CLEAR), kind + " clear");
		assertEquals(ignored, count(kind.site(), Cell.IGNORE), kind + " ignored");
	}

	@Test
	void cellCountsOfEveryKind() {
		assertCells(PlanterKind.ARBORETUM, 88, 0, 44);
		assertCells(PlanterKind.RUBBER_PLANTATION, 88, 0, 44);
		assertCells(PlanterKind.MUSHROOM_FARM, 88, 0, 44);
		assertCells(PlanterKind.FORESTRY_FARM, 128, 16, 128);
		assertCells(PlanterKind.PUMPKIN_FARM, 126, 4, 62);
		assertCells(PlanterKind.NETHERWART_FARM, 128, 0, 128);
		assertEquals(128, count(PlanterKind.PEAT_BOG.soil(), Cell.GROUND));
		assertEquals(16, count(PlanterKind.PEAT_BOG.soil(), Cell.WATER));
		assertNull(PlanterKind.PEAT_BOG.plantation());
	}

	@Test
	void sitePlanes() {
		assertSite(PlanterKind.ARBORETUM, "-7,0,-7 -> 7,9,7", 120, 105);
		assertSite(PlanterKind.RUBBER_PLANTATION, "-7,0,-7 -> 7,9,7", 120, 105);
		assertSite(PlanterKind.FORESTRY_FARM, "-7,0,-7 -> 7,5,7", 176, 49);
		assertSite(PlanterKind.PEAT_BOG, "-7,0,-7 -> 7,5,7", 176, 49);
		assertSite(PlanterKind.NETHERWART_FARM, "-7,0,-7 -> 7,5,7", 176, 49);
		assertSite(PlanterKind.MUSHROOM_FARM, "-8,0,-8 -> 8,9,8", 240, 49);
		assertSite(PlanterKind.PUMPKIN_FARM, "-6,-1,-6 -> 6,5,6", 130, 39);
	}

	@Test
	void arboretumAtOriginLaysARingFromMinusSixToSix() {
		Blueprint.Walk soil = PlanterKind.ARBORETUM.soil().walk();
		while (!soil.finished()) {
			boolean inner = Math.abs(soil.x()) <= 4 && Math.abs(soil.z()) <= 4;
			assertTrue(Math.abs(soil.x()) <= 6 && Math.abs(soil.z()) <= 6 && soil.y() == 0);
			assertEquals(inner ? Cell.IGNORE : Cell.GROUND, soil.cell(), soil.x() + "," + soil.z());
			soil.advance();
		}
		assertEquals(1, PlanterKind.ARBORETUM.plantation().walk().y());
	}

	/** Every plant stands right over a ground cell, and the planter's own cell is never touched. */
	@Test
	void plantsStandOverTheGroundAndNothingTouchesThePlanter() {
		for (PlanterKind kind : PlanterKind.values()) {
			for (Blueprint blueprint : kind.plantation() == null ? List.of(kind.site(), kind.soil())
					: List.of(kind.site(), kind.soil(), kind.plantation())) {
				Blueprint.Walk walk = blueprint.walk();
				while (!walk.finished()) {
					if (walk.x() == 0 && walk.z() == 0) {
						assertEquals(Cell.IGNORE, walk.cell(), kind.toString());
					}
					walk.advance();
				}
			}
			if (kind.plantation() != null) {
				Blueprint.Walk ground = kind.soil().walk();
				Blueprint.Walk plants = kind.plantation().walk();
				assertEquals(ground.y() + 1, plants.y(), kind.toString());
				while (!plants.finished()) {
					assertEquals(ground.x() + "," + ground.z(), plants.x() + "," + plants.z());
					assertTrue(plants.cell() != Cell.PLANT || ground.cell() == Cell.GROUND, kind.toString());
					ground.advance();
					plants.advance();
				}
			}
		}
	}

	@Test
	void arboretumPlantsRubberAsRubberGermling() {
		PlanterKind arboretum = PlanterKind.ARBORETUM;
		assertEquals("good-old-times:rubber_germling", arboretum.germlingFor("good-old-times:rubber_sapling", SAPLINGS));
		assertEquals("good-old-times:sapling_germling", arboretum.germlingFor("minecraft:oak_sapling", SAPLINGS));
		assertEquals("good-old-times:sapling_germling", arboretum.germlingFor("minecraft:mangrove_propagule", SAPLINGS));
		assertNull(arboretum.germlingFor("minecraft:wheat_seeds", SAPLINGS));
		PlanterKind rubber = PlanterKind.RUBBER_PLANTATION;
		assertEquals("good-old-times:rubber_germling", rubber.germlingFor("good-old-times:rubber_sapling", SAPLINGS));
		assertNull(rubber.germlingFor("minecraft:oak_sapling", SAPLINGS));
	}

	@Test
	void germlingsOfTheOtherKinds() {
		assertEquals("minecraft:wheat", PlanterKind.FORESTRY_FARM.germlingFor("minecraft:wheat_seeds", SAPLINGS));
		assertEquals("minecraft:pumpkin_stem", PlanterKind.PUMPKIN_FARM.germlingFor("minecraft:pumpkin_seeds", SAPLINGS));
		assertEquals("minecraft:melon_stem", PlanterKind.PUMPKIN_FARM.germlingFor("minecraft:melon_seeds", SAPLINGS));
		assertEquals("good-old-times:mushroom_germling", PlanterKind.MUSHROOM_FARM.germlingFor("minecraft:red_mushroom", SAPLINGS));
		assertEquals("good-old-times:mushroom_germling", PlanterKind.MUSHROOM_FARM.germlingFor("minecraft:brown_mushroom", SAPLINGS));
		assertEquals("minecraft:nether_wart", PlanterKind.NETHERWART_FARM.germlingFor("minecraft:nether_wart", SAPLINGS));
		for (PlanterKind kind : List.of(PlanterKind.FORESTRY_FARM, PlanterKind.PUMPKIN_FARM,
				PlanterKind.PEAT_BOG, PlanterKind.MUSHROOM_FARM, PlanterKind.NETHERWART_FARM)) {
			assertNull(kind.germlingFor("minecraft:oak_sapling", SAPLINGS), kind.toString());
		}
	}

	private static void assertMaterials(PlanterKind kind, String id, String soilItem, String ground,
			String wasteBlock, String wasteItem, Layout layout) {
		assertEquals(List.of(id, soilItem, ground, wasteBlock, wasteItem, layout), List.of(kind.id(), kind.soilItem(),
				kind.ground(), kind.wasteBlock(), kind.wasteItem(), kind.layout()));
	}

	@Test
	void materialsAndLayouts() {
		String humus = "good-old-times:humus";
		String bog = "good-old-times:bog_earth";
		String sand = "minecraft:sand";
		String dirt = "minecraft:dirt";
		assertMaterials(PlanterKind.ARBORETUM, "arboretum", humus, humus, sand, sand, Layout.ALL);
		assertMaterials(PlanterKind.RUBBER_PLANTATION, "rubber_plantation", humus, humus, sand, sand, Layout.ALL);
		assertMaterials(PlanterKind.FORESTRY_FARM, "forestry_farm", dirt, "minecraft:farmland", dirt, sand, Layout.SOIL_GERMLINGS);
		assertMaterials(PlanterKind.PUMPKIN_FARM, "pumpkin_farm", dirt, "minecraft:farmland", dirt, sand, Layout.ALL);
		assertMaterials(PlanterKind.PEAT_BOG, "peat_bog", bog, bog, dirt, dirt, Layout.SOIL_WASTE);
		assertMaterials(PlanterKind.MUSHROOM_FARM, "mushroom_farm", "minecraft:mycelium", "minecraft:mycelium", dirt, dirt, Layout.ALL);
		assertMaterials(PlanterKind.NETHERWART_FARM, "netherwart_farm", "minecraft:soul_sand", "minecraft:soul_sand", dirt, sand, Layout.SOIL_GERMLINGS);
	}

	@Test
	void farmWasteIsSandAndBogWasteIsDirt() {
		assertEquals("minecraft:sand", PlanterKind.FORESTRY_FARM.wasteItem());
		assertEquals("minecraft:dirt", PlanterKind.PEAT_BOG.wasteItem());
	}

	@Test
	void humusAndBogEarthPassForEachOther() {
		assertTrue(PlanterKind.ARBORETUM.isGround("good-old-times:bog_earth"));
		assertTrue(PlanterKind.PEAT_BOG.isGround("good-old-times:humus"));
		assertTrue(PlanterKind.FORESTRY_FARM.isGround("minecraft:farmland"));
		assertFalse(PlanterKind.FORESTRY_FARM.isGround("good-old-times:humus"));
		assertFalse(PlanterKind.ARBORETUM.isGround("minecraft:mycelium"));
	}
}
