package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.HarvesterKind.Cell;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The forester, with no game: when it is armed, what it grows, the catalyst and the walk. */
class ForesterRuleTest {
	private static final String OAK_SAPLING = "minecraft:oak_sapling";
	private static final String SAPLING_GERMLING = "good-old-times:sapling_germling";
	private static final String RUBBER_GERMLING = "good-old-times:rubber_germling";
	private static final String RUBBER_WOOD = "good-old-times:rubber_wood";
	private static final String WHEAT = "minecraft:wheat";
	private static final String PROPAGULE = "minecraft:mangrove_propagule";
	/** The first and the last cell of a pass that this test plants in. */
	private static final Cell FIRST = new Cell(-10, -1, -9);
	private static final Cell LAST = new Cell(10, 1, 10);

	private static final class FakeHost implements ForesterRule.Host {
		private static final Map<String, String> GROWN = Map.of(OAK_SAPLING, "minecraft:oak_log",
				"minecraft:birch_sapling", "minecraft:birch_log", SAPLING_GERMLING, "minecraft:oak_log",
				RUBBER_GERMLING, RUBBER_WOOD, WHEAT, WHEAT, PROPAGULE, "minecraft:mangrove_roots");

		final Map<Cell, String> blocks = new HashMap<>();
		final Map<Cell, Integer> ages = new HashMap<>();
		final List<Cell> grown = new ArrayList<>();
		final Set<Cell> looked = new HashSet<>();
		final Set<Cell> noRoom = new HashSet<>();
		int charge;
		float speed;
		String item = ForesterRule.CATALYST;
		int count = 10;

		@Override
		public String idAt(int dx, int dy, int dz) {
			looked.add(new Cell(dx, dy, dz));
			return blocks.getOrDefault(new Cell(dx, dy, dz), "minecraft:air");
		}

		@Override
		public boolean isNaturalLog(int dx, int dy, int dz) {
			return idAt(dx, dy, dz).matches("minecraft:.*_log");
		}

		@Override
		public boolean isSapling(int dx, int dy, int dz) {
			return idAt(dx, dy, dz).endsWith("_sapling") || idAt(dx, dy, dz).equals(PROPAGULE);
		}

		@Override
		public int ageAt(int dx, int dy, int dz) {
			return ages.getOrDefault(new Cell(dx, dy, dz), 0);
		}

		@Override
		public int charge() {
			return charge;
		}

		@Override
		public void arm(float speed) {
			charge = 1;
			this.speed = speed;
		}

		@Override
		public String item() {
			return count == 0 ? null : item;
		}

		@Override
		public void useOne() {
			count--;
		}

		@Override
		public void grow(int dx, int dy, int dz) {
			Cell cell = new Cell(dx, dy, dz);
			grown.add(cell);
			if (!noRoom.contains(cell)) {
				blocks.computeIfPresent(cell, (at, id) -> GROWN.get(id));
				ages.put(cell, 7);
			}
		}
	}

	private final FakeHost host = new FakeHost();
	private final ForesterRule forester = new ForesterRule(host);

	@Test
	void idleStepStillUsesEnergy() {
		host.count = 0;
		assertTrue(forester.work());
		assertEquals(0, host.charge, "nothing to arm it");
	}

	@Test
	void armsOnlyWithCatalyst() {
		host.item = "minecraft:bone_meal";
		assertTrue(forester.work());
		assertEquals(0, host.charge);
		host.item = ForesterRule.CATALYST;
		assertTrue(forester.work());
		assertEquals(1, host.charge);
		assertEquals(0.01F, host.speed);
		assertEquals(10, host.count, "arming uses none");
		assertFalse(forester.work(), "no energy while it turns");
	}

	@Test
	void searchGoesOnFromTheLastCellAtTheNextFiring() {
		Cell middle = new Cell(0, 0, 0);
		host.blocks.put(FIRST, OAK_SAPLING);
		host.blocks.put(middle, OAK_SAPLING);
		forester.fire();
		assertEquals(List.of(FIRST), host.grown);
		host.blocks.put(FIRST, OAK_SAPLING);

		ForesterRule loaded = new ForesterRule(host);
		loaded.load(forester.save());
		loaded.fire();
		assertEquals(List.of(FIRST, middle), host.grown, "not the first one again, even after a reload");
		loaded.fire();
		assertEquals(2, host.grown.size(), "the pass ends with nothing more to grow");
		assertEquals(new AreaCursor.Saved(0, 0, 0, false), loaded.save());
		loaded.fire();
		assertEquals(List.of(FIRST, middle, FIRST), host.grown, "a new pass");
	}

	@Test
	void walksTheWholeAreaInOneFiring() {
		forester.fire();
		assertEquals(21 * 3 * 21 - 1, host.looked.size(), "every cell but the start corner");
		assertTrue(host.looked.containsAll(Set.of(FIRST, LAST)));
		assertFalse(host.looked.contains(new Cell(-10, -1, -10)));
	}

	@Test
	void oneCatalystPerGrownCrop() {
		host.blocks.put(FIRST, OAK_SAPLING);
		host.blocks.put(new Cell(-10, -1, -8), "minecraft:birch_sapling");
		host.blocks.put(new Cell(-10, -1, -7), SAPLING_GERMLING);
		host.blocks.put(LAST, RUBBER_GERMLING);
		for (int firing = 1; firing <= 4; firing++) {
			forester.fire();
			assertEquals(firing, host.grown.size());
			assertEquals(10 - firing, host.count);
		}
		assertEquals(RUBBER_WOOD, host.blocks.get(LAST));
	}

	@Test
	void withoutCatalystTheSearchDoesNotMove() {
		host.count = 0;
		host.blocks.put(FIRST, OAK_SAPLING);
		forester.fire();
		assertEquals(List.of(), host.grown);
		assertEquals(new AreaCursor.Saved(0, 0, 0, false), forester.save());
	}

	@Test
	void failedGrowthUsesNoCatalyst() {
		host.blocks.put(FIRST, OAK_SAPLING);
		host.blocks.put(LAST, RUBBER_GERMLING);
		host.noRoom.addAll(Set.of(FIRST, LAST));
		forester.fire();
		assertEquals(List.of(FIRST, LAST), host.grown, "the search goes on past a failed growth");
		assertEquals(10, host.count);
	}

	@Test
	void treeThatLeavesNoLogStillUsesTheCatalyst() {
		host.blocks.put(FIRST, PROPAGULE);
		host.blocks.put(LAST, OAK_SAPLING);
		forester.fire();
		assertEquals(List.of(FIRST), host.grown, "the search ends at the tree");
		assertEquals(9, host.count);
	}

	@Test
	void mushroomGermlingIsNotGrown() {
		host.blocks.put(FIRST, "good-old-times:mushroom_germling");
		host.blocks.put(LAST, "minecraft:nether_wart");
		forester.fire();
		assertEquals(List.of(), host.grown);
		assertEquals(10, host.count);
	}

	@Test
	void rubberSaplingOfIc2IsNotGrown() {
		host.blocks.put(FIRST, "good-old-times:rubber_sapling");
		assertTrue(host.isSapling(FIRST.dx(), FIRST.dy(), FIRST.dz()), "it wears the tag");
		forester.fire();
		assertEquals(List.of(), host.grown);
	}

	@Test
	void wheatGoesToAgeSeven() {
		host.blocks.put(FIRST, WHEAT);
		for (int age = 0; age < 7; age++) {
			host.ages.put(FIRST, age);
			forester.load(new AreaCursor.Saved(0, 0, 0, false));
			forester.fire();
			assertEquals(7, host.ages.get(FIRST), "from age " + age);
			assertEquals(9 - age, host.count);
		}
		forester.load(new AreaCursor.Saved(0, 0, 0, false));
		forester.fire();
		assertEquals(7, host.grown.size(), "ripe wheat is left alone");
	}

	@Test
	void pipesInsertCatalystAndTakeNothing() {
		assertTrue(forester.canInsert(ForesterRule.CATALYST));
		assertFalse(forester.canInsert(OAK_SAPLING));
		assertFalse(forester.canExtract());
	}
}
