package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.HarvesterKind.Cell;
import com.goodoldtimes.forestry.cultivation.HarvesterKind.Crop;
import com.goodoldtimes.forestry.cultivation.HarvesterKind.Cut;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The nine harvesters, with no game: their crops, when each is ripe, what a cut gives, the next cell. */
class HarvesterKindTest {
	private static final String WOOD = "good-old-times:rubber_wood";
	private static final String OAK = "minecraft:oak_log";
	private static final String BIRCH = "minecraft:birch_log";

	/** Blocks by offset; anything not written is air. */
	static final class FakeBlocks implements HarvesterKind.Blocks {
		private record Placed(String id, int age) {
		}

		private final Map<Cell, Placed> placed = new HashMap<>();

		FakeBlocks put(int dx, int dy, int dz, String id) {
			return put(dx, dy, dz, id, 0);
		}

		FakeBlocks put(int dx, int dy, int dz, String id, int age) {
			placed.put(new Cell(dx, dy, dz), new Placed(id, age));
			return this;
		}

		@Override
		public String idAt(int dx, int dy, int dz) {
			Placed block = placed.get(new Cell(dx, dy, dz));
			return block == null ? "minecraft:air" : block.id();
		}

		@Override
		public boolean isNaturalLog(int dx, int dy, int dz) {
			String id = idAt(dx, dy, dz);
			return id.startsWith("minecraft:") && id.endsWith("_log");
		}

		@Override
		public boolean isSapling(int dx, int dy, int dz) {
			return idAt(dx, dy, dz).endsWith("_sapling");
		}

		@Override
		public int ageAt(int dx, int dy, int dz) {
			return placed.get(new Cell(dx, dy, dz)).age();
		}
	}

	private static FakeBlocks column(String... upwards) {
		FakeBlocks blocks = new FakeBlocks();
		for (int y = 0; y < upwards.length; y++) {
			blocks.put(0, y, 0, upwards[y]);
		}
		return blocks;
	}

	private static Set<HarvesterKind> kinds(java.util.function.Predicate<HarvesterKind> which) {
		return Arrays.stream(HarvesterKind.values()).filter(which).collect(Collectors.toSet());
	}

	@Test
	void nineKindsByIdWithTheirCrops() {
		assertEquals(List.of("logger", "combine", "pumpkin_harvester", "turbary", "cacti_harvester",
				"mushroom_picker", "sugar_cane_harvester", "infernal_combine", "rubber_harvester"),
				Arrays.stream(HarvesterKind.values()).map(HarvesterKind::id).toList());
		assertEquals(List.of(
				List.of(Crop.LOG, Crop.RUBBER), List.of(Crop.WHEAT), List.of(Crop.GOURD), List.of(Crop.PEAT),
				List.of(Crop.CACTUS), List.of(Crop.MUSHROOM), List.of(Crop.SUGAR_CANE),
				List.of(Crop.NETHER_WART), List.of(Crop.RUBBER)),
				Arrays.stream(HarvesterKind.values()).map(HarvesterKind::crops).toList());
	}

	@Test
	void nextLogIsTheTopOneElseTheLowest() {
		FakeBlocks logs = column(OAK, OAK, OAK, OAK);
		FakeBlocks rubber = column(WOOD, WOOD, WOOD, WOOD);
		FakeBlocks mushroom = column("minecraft:mushroom_stem", "minecraft:mushroom_stem",
				"minecraft:red_mushroom_block", "minecraft:brown_mushroom_block");
		Map<Crop, FakeBlocks> runs = Map.of(Crop.LOG, logs, Crop.RUBBER, rubber, Crop.MUSHROOM, mushroom);
		runs.forEach((crop, blocks) -> {
			assertEquals(new Cell(0, 3, 0), crop.next(blocks, 0, 1, 0), crop + " with a run above");
			assertEquals(new Cell(0, 0, 0), crop.next(blocks, 0, 3, 0), crop + " at the top");
		});
		assertNull(Crop.LOG.next(column(OAK), 0, 0, 0), "a lone log");
	}

	@Test
	void runEndsAtTheFirstOtherBlock() {
		FakeBlocks gap = column(OAK, OAK, "minecraft:air", OAK);
		assertEquals(new Cell(0, 1, 0), Crop.LOG.next(gap, 0, 0, 0));
		assertEquals(new Cell(0, 0, 0), Crop.LOG.next(gap, 0, 1, 0));
		assertNull(Crop.LOG.next(column(OAK, WOOD), 0, 0, 0), "rubber wood is another crop");
		assertNull(Crop.LOG.next(column("good-old-times:sapling_germling", OAK), 0, 1, 0), "a germling is no log");
		assertEquals(new Cell(0, 1, 0), Crop.LOG.next(column(OAK, BIRCH), 0, 0, 0), "any natural log is the same crop");
	}

	@Test
	void plantsThatAreNoTreeHaveNoNextCell() {
		for (Crop crop : Set.of(Crop.WHEAT, Crop.GOURD, Crop.PEAT, Crop.CACTUS, Crop.SUGAR_CANE, Crop.NETHER_WART)) {
			assertNull(crop.next(column("minecraft:cactus", "minecraft:cactus", "minecraft:cactus"), 0, 1, 0), crop.name());
		}
	}

	@Test
	void loggerCutsRubberWood() {
		FakeBlocks blocks = column(WOOD, "good-old-times:rubber_germling");
		assertEquals(Crop.RUBBER, HarvesterKind.LOGGER.cropAt(blocks, 0, 0, 0));
		assertTrue(Crop.RUBBER.isRipe(blocks, 0, 0, 0));
		assertEquals(Crop.RUBBER, HarvesterKind.LOGGER.cropAt(blocks, 0, 1, 0));
		assertFalse(Crop.RUBBER.isRipe(blocks, 0, 1, 0), "a germling is not cut");
		assertNull(HarvesterKind.RUBBER_HARVESTER.cropAt(column(OAK), 0, 0, 0), "oak is not for the rubber harvester");
	}

	@Test
	void rubberWoodGivesOnlyTheWood() {
		assertEquals(new Cut(WOOD, "minecraft:air"), Crop.RUBBER.cut());
		assertFalse(Crop.RUBBER.cut().givesOwnDrops());
	}

	@Test
	void loggerKeepsEachTreesOwnLog() {
		for (String log : List.of(OAK, BIRCH, "minecraft:cherry_log")) {
			assertEquals(Crop.LOG, HarvesterKind.LOGGER.cropAt(column(log), 0, 0, 0), log);
			assertTrue(Crop.LOG.isRipe(column(log), 0, 0, 0), log);
		}
		assertTrue(Crop.LOG.cut().givesOwnDrops());
		assertEquals("minecraft:air", Crop.LOG.cut().leaves());
	}

	@Test
	void saplingsAreTheLoggersCropButNeverRipe() {
		for (String plant : List.of("minecraft:oak_sapling", "minecraft:birch_sapling", "good-old-times:sapling_germling")) {
			assertEquals(Crop.LOG, HarvesterKind.LOGGER.cropAt(column(plant), 0, 0, 0), plant);
			assertFalse(Crop.LOG.isRipe(column(plant), 0, 0, 0), plant);
		}
		assertNull(HarvesterKind.LOGGER.cropAt(column("good-old-times:rubber_sapling"), 0, 0, 0));
	}

	@Test
	void onlyLoggerAndRubberHarvesterAreSideSensitive() {
		assertEquals(Set.of(HarvesterKind.LOGGER, HarvesterKind.RUBBER_HARVESTER), kinds(HarvesterKind::sideSensitive));
	}

	@Test
	void lowAreaForCactiCaneAndPeat() {
		assertEquals(Set.of(HarvesterKind.CACTI_HARVESTER, HarvesterKind.SUGAR_CANE_HARVESTER, HarvesterKind.TURBARY),
				kinds(kind -> kind.sizeY() == 6));
		assertEquals(6, kinds(kind -> kind.sizeY() == 13).size());
	}

	@Test
	void cactusNeedsTwoOfItsKindBelow() {
		Map<Crop, String> columns = Map.of(Crop.CACTUS, "minecraft:cactus", Crop.SUGAR_CANE, "minecraft:sugar_cane");
		columns.forEach((crop, id) -> {
			FakeBlocks blocks = column(id, id, id, id);
			assertFalse(crop.isRipe(blocks, 0, 0, 0), id);
			assertFalse(crop.isRipe(blocks, 0, 1, 0), id);
			assertTrue(crop.isRipe(blocks, 0, 2, 0), id);
			assertTrue(crop.isRipe(blocks, 0, 3, 0), id);
			assertTrue(crop.cut().givesOwnDrops(), id);
		});
		assertFalse(Crop.CACTUS.isRipe(column("minecraft:sugar_cane", "minecraft:cactus", "minecraft:cactus"), 0, 2, 0));
	}

	@Test
	void matureBogBecomesDirtAndOnePeat() {
		for (int maturity = 0; maturity < 3; maturity++) {
			assertNull(HarvesterKind.TURBARY.cropAt(
					new FakeBlocks().put(0, 0, 0, "good-old-times:bog_earth", maturity), 0, 0, 0), "maturity " + maturity);
		}
		FakeBlocks mature = new FakeBlocks().put(0, 0, 0, "good-old-times:bog_earth", 3);
		assertEquals(Crop.PEAT, HarvesterKind.TURBARY.cropAt(mature, 0, 0, 0));
		assertTrue(Crop.PEAT.isRipe(mature, 0, 0, 0));
		assertEquals(new Cut("good-old-times:peat", "minecraft:dirt"), Crop.PEAT.cut());
	}

	@Test
	void wheatAndNetherWartByAge() {
		for (int age = 0; age <= 7; age++) {
			FakeBlocks wheat = new FakeBlocks().put(0, 0, 0, "minecraft:wheat", age);
			assertEquals(Crop.WHEAT, HarvesterKind.COMBINE.cropAt(wheat, 0, 0, 0));
			assertEquals(age == 7, Crop.WHEAT.isRipe(wheat, 0, 0, 0), "wheat " + age);
		}
		for (int age = 0; age <= 3; age++) {
			FakeBlocks wart = new FakeBlocks().put(0, 0, 0, "minecraft:nether_wart", age);
			assertEquals(Crop.NETHER_WART, HarvesterKind.INFERNAL_COMBINE.cropAt(wart, 0, 0, 0));
			assertEquals(age == 3, Crop.NETHER_WART.isRipe(wart, 0, 0, 0), "nether wart " + age);
		}
	}

	@Test
	void gourdsAreAlwaysRipe() {
		for (String id : List.of("minecraft:pumpkin", "minecraft:melon")) {
			assertEquals(Crop.GOURD, HarvesterKind.PUMPKIN_HARVESTER.cropAt(column(id), 0, 0, 0), id);
			assertTrue(Crop.GOURD.isRipe(column(id), 0, 0, 0), id);
		}
		assertNull(HarvesterKind.PUMPKIN_HARVESTER.cropAt(column("minecraft:pumpkin_stem"), 0, 0, 0));
	}

	@Test
	void mushroomGermlingIsNotRipe() {
		FakeBlocks germling = column("good-old-times:mushroom_germling");
		assertEquals(Crop.MUSHROOM, HarvesterKind.MUSHROOM_PICKER.cropAt(germling, 0, 0, 0));
		assertFalse(Crop.MUSHROOM.isRipe(germling, 0, 0, 0));
		assertNull(HarvesterKind.MUSHROOM_PICKER.cropAt(column("minecraft:brown_mushroom"), 0, 0, 0));
	}

	@Test
	void otherSaplingsAreNotWindfall() {
		Set<String> rubber = Set.of("good-old-times:rubber_sapling", "good-old-times:sticky_resin");
		Set<String> tree = Set.of("minecraft:oak_sapling", "minecraft:apple", "minecraft:golden_apple");
		Set<String> never = Set.of("minecraft:birch_sapling", "minecraft:enchanted_golden_apple", OAK, WOOD);
		for (HarvesterKind kind : HarvesterKind.values()) {
			for (String item : rubber) {
				assertEquals(kind.sideSensitive(), kind.isWindfall(item), kind + " " + item);
			}
			for (String item : tree) {
				assertEquals(kind == HarvesterKind.LOGGER, kind.isWindfall(item), kind + " " + item);
			}
			for (String item : never) {
				assertFalse(kind.isWindfall(item), kind + " " + item);
			}
		}
	}
}
