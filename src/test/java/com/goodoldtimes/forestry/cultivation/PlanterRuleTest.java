package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.Blueprint.Cell;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A planter stepped with no game, over a world of block ids; order and limits read in Planter.doWork. */
class PlanterRuleTest {
	private static final String HUMUS = "good-old-times:humus";
	private static final String BOG_EARTH = "good-old-times:bog_earth";
	private static final String AIR = PlanterRule.AIR;
	private static final String WATER = PlanterRule.WATER;
	private static final String STONE = "minecraft:stone";
	private static final String CHEST = "minecraft:chest";
	private static final String SNOW = "minecraft:snow";
	private static final String SAND = "minecraft:sand";
	private static final String DIRT = "minecraft:dirt";
	private static final String GRASS = "minecraft:grass_block";
	private static final String FARMLAND = "minecraft:farmland";

	private record Pos(int x, int y, int z) {
	}

	/** Twelve slots of 64 and a world of air; {@code done} lists what the rule changed in it. */
	private static final class FakeHost implements PlanterRule.Host {
		final String[] items = new String[PlanterRule.SLOTS];
		final int[] counts = new int[PlanterRule.SLOTS];
		final Map<Pos, String> blocks = new HashMap<>();
		final Set<String> holy = new HashSet<>(Set.of(CHEST));
		final List<String> done = new ArrayList<>();
		int groundLooks;

		void put(int slot, String item, int count) {
			items[slot] = count == 0 ? null : item;
			counts[slot] = count;
		}

		String show(int slot) {
			return items[slot] == null ? "-" : items[slot] + " x" + counts[slot];
		}

		void block(int x, int y, int z, String id) {
			blocks.put(new Pos(x, y, z), id);
		}

		@Override
		public String itemAt(int slot) {
			return items[slot];
		}

		@Override
		public int countAt(int slot) {
			return counts[slot];
		}

		@Override
		public int maxAt(int slot) {
			return 64;
		}

		@Override
		public void add(int slot, String item, int count) {
			assertTrue(items[slot] == null || items[slot].equals(item) && counts[slot] + count <= 64);
			put(slot, item, counts[slot] + count);
		}

		@Override
		public void remove(int slot, int count) {
			assertTrue(counts[slot] >= count);
			put(slot, items[slot], counts[slot] - count);
		}

		@Override
		public String blockAt(int x, int y, int z) {
			return blocks.getOrDefault(new Pos(x, y, z), AIR);
		}

		@Override
		public boolean isHoly(int x, int y, int z) {
			return holy.contains(blockAt(x, y, z));
		}

		@Override
		public boolean isAirOrSnowLayerAbove(int x, int y, int z) {
			groundLooks++;
			String above = blockAt(x, y + 1, z);
			return above.equals(AIR) || above.equals(SNOW);
		}

		@Override
		public void removeWithDrops(int x, int y, int z) {
			done.add("clear " + blockAt(x, y, z) + " " + x + "," + y + "," + z);
			block(x, y, z, AIR);
		}

		@Override
		public void removeWithoutDrops(int x, int y, int z) {
			done.add("dig " + blockAt(x, y, z) + " " + x + "," + y + "," + z);
			block(x, y, z, AIR);
		}

		@Override
		public void setGround(int x, int y, int z, String blockId) {
			done.add("ground " + x + "," + y + "," + z);
			block(x, y, z, blockId);
		}

		@Override
		public void setWater(int x, int y, int z) {
			done.add("water " + x + "," + y + "," + z);
			block(x, y, z, WATER);
		}
	}

	private final FakeHost host = new FakeHost();

	private static void steps(PlanterRule rule, int count) {
		for (int i = 0; i < count; i++) {
			assertTrue(rule.work(), "every step uses its energy");
		}
	}

	/** A planter past its clearing: one step walks the empty site to its end, the next one marks it. */
	private PlanterRule cleared(PlanterKind kind) {
		Map<Pos, String> blocks = Map.copyOf(host.blocks);
		host.blocks.clear();
		PlanterRule rule = new PlanterRule(kind, host);
		steps(rule, 2);
		assertEquals(List.of(), host.done);
		host.blocks.putAll(blocks);
		return rule;
	}

	/** Puts the block on every cell of this sort. */
	private void fill(Blueprint blueprint, Cell cell, String block) {
		Blueprint.Walk walk = blueprint.walk();
		while (!walk.finished()) {
			if (walk.cell() == cell) {
				host.block(walk.x(), walk.y(), walk.z(), block);
			}
			walk.advance();
		}
	}

	@Test
	void everyStepUsesEnergy() {
		PlanterRule idle = new PlanterRule(PlanterKind.ARBORETUM, host);
		// walks the empty site, marks it cleared, then has no soil and no germling
		steps(idle, 50);
		assertEquals(List.of(), host.done);
	}

	@Test
	void clearingSkipsAirAndStopsAtTheFirstBlock() {
		host.block(5, 0, 5, STONE);
		host.block(5, 0, 6, DIRT);
		host.block(-6, 9, -6, STONE);
		PlanterRule rule = new PlanterRule(PlanterKind.ARBORETUM, host);
		steps(rule, 1);
		assertEquals(List.of("clear minecraft:stone 5,0,5"), host.done);
		steps(rule, 1);
		assertEquals(List.of("clear minecraft:stone 5,0,5", "clear minecraft:dirt 5,0,6"), host.done);
		steps(rule, 1);
		assertEquals("clear minecraft:stone -6,9,-6", host.done.getLast());
	}

	@Test
	void clearingSparesHolyAndIgnoredCells() {
		host.block(-6, 0, -6, CHEST);
		host.block(-7, 0, -7, STONE);
		host.block(0, 1, 0, STONE);
		host.block(6, 1, 6, STONE);
		PlanterRule rule = new PlanterRule(PlanterKind.ARBORETUM, host);
		// each spared block ends a step too
		steps(rule, 3);
		assertEquals(List.of(), host.done);
		steps(rule, 1);
		assertEquals(List.of("clear minecraft:stone 6,1,6"), host.done);
		assertEquals(CHEST, host.blockAt(-6, 0, -6));
		assertEquals(STONE, host.blockAt(-7, 0, -7));
		assertEquals(STONE, host.blockAt(0, 1, 0));
	}

	@Test
	void clearedIsForGood() {
		PlanterRule rule = new PlanterRule(PlanterKind.ARBORETUM, host);
		host.put(0, HUMUS, 64);
		steps(rule, 2);
		// the step that marks the site cleared does nothing else
		assertEquals(List.of(), host.done);
		host.block(5, 5, 5, STONE);
		steps(rule, 400);
		assertEquals(STONE, host.blockAt(5, 5, 5));
		assertTrue(host.done.contains("ground -6,0,-6"));
	}

	@Test
	void waterNeedsFourGroundOrWasteNeighbours() {
		host.block(-7, 0, -6, FARMLAND);
		host.block(-5, 0, -6, DIRT);
		host.block(-6, 0, -7, FARMLAND);
		host.block(-6, 0, -5, GRASS);
		// nothing may change the neighbours while the water is watched
		for (int x = -7; x <= -5; x++) {
			for (int z = -7; z <= -5; z++) {
				host.block(x, 1, z, STONE);
			}
		}
		PlanterRule rule = cleared(PlanterKind.FORESTRY_FARM);
		steps(rule, 1);
		assertEquals(AIR, host.blockAt(-6, 0, -6));
		host.block(-6, 0, -5, DIRT);
		steps(rule, 1);
		assertEquals(List.of("water -6,0,-6"), host.done);
		steps(rule, 3);
		assertEquals(List.of("water -6,0,-6"), host.done);
	}

	@Test
	void oneWaterPerStepWhateverWasThere() {
		fill(PlanterKind.PEAT_BOG.soil(), Cell.GROUND, BOG_EARTH);
		fill(PlanterKind.PEAT_BOG.soil(), Cell.WATER, STONE);
		PlanterRule rule = cleared(PlanterKind.PEAT_BOG);
		steps(rule, 1);
		assertEquals(List.of("water -6,0,-6"), host.done);
		steps(rule, 15);
		assertEquals(16, host.done.size());
		assertEquals("water 6,0,6", host.done.getLast());
		steps(rule, 30);
		assertEquals(16, host.done.size());
	}

	@Test
	void soilLooksAtTenCellsPerStep() {
		// stone in every ground cell but with stone above: looked at and left
		fill(PlanterKind.ARBORETUM.soil(), Cell.GROUND, STONE);
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 6; z++) {
				host.block(x, 1, z, STONE);
			}
		}
		PlanterRule rule = cleared(PlanterKind.ARBORETUM);
		host.put(0, HUMUS, 64);
		steps(rule, 1);
		assertEquals(10, host.groundLooks);
		steps(rule, 1);
		assertEquals(20, host.groundLooks);
		// the third step meets 8 ground cells and 2 of the middle
		steps(rule, 1);
		assertEquals(28, host.groundLooks);
		// 169 cells: the 17th step looks at the last 9 and the 18th starts over
		steps(rule, 14);
		assertEquals(88, host.groundLooks);
		steps(rule, 1);
		assertEquals(98, host.groundLooks);
	}

	@Test
	void soilIsLaidOneBlockPerStep() {
		PlanterRule rule = cleared(PlanterKind.ARBORETUM);
		host.put(2, HUMUS, 3);
		steps(rule, 5);
		assertEquals(List.of("ground -6,0,-6", "ground -6,0,-5", "ground -6,0,-4"), host.done);
		assertEquals(HUMUS, host.blockAt(-6, 0, -6));
		assertEquals("-", host.show(2));
		host.put(4, HUMUS, 3);
		steps(rule, 5);
		assertEquals(3, host.done.size(), "soil in a germling slot is not used");
	}

	@Test
	void soilReplacesAnyBlockEvenAHolyOne() {
		host.block(-6, 0, -6, CHEST);
		host.block(-6, 0, -5, CHEST);
		host.block(-6, 1, -5, SNOW);
		host.block(-6, 0, -4, CHEST);
		host.block(-6, 1, -4, STONE);
		PlanterRule rule = cleared(PlanterKind.ARBORETUM);
		steps(rule, 3);
		assertEquals(CHEST, host.blockAt(-6, 0, -6), "with no soil it stays");
		host.put(3, HUMUS, 10);
		steps(rule, 3);
		assertEquals(List.of("ground -6,0,-6", "ground -6,0,-5", "ground -6,0,-3"), host.done);
		assertEquals(CHEST, host.blockAt(-6, 0, -4), "a solid block above protects it");
		assertEquals("good-old-times:humus x7", host.show(3));
	}

	@Test
	void wasteIsCollectedEvenWithoutSoil() {
		host.block(-6, 0, -6, SAND);
		host.block(-6, 0, -5, SAND);
		PlanterRule rule = cleared(PlanterKind.ARBORETUM);
		steps(rule, 3);
		// the walk stays on the dug cell until there is soil
		assertEquals(List.of("dig minecraft:sand -6,0,-6"), host.done);
		assertEquals("minecraft:sand x1", host.show(8));
		host.put(0, HUMUS, 2);
		steps(rule, 2);
		assertEquals(List.of("dig minecraft:sand -6,0,-6", "ground -6,0,-6",
				"dig minecraft:sand -6,0,-5", "ground -6,0,-5"), host.done);
		assertEquals("minecraft:sand x2", host.show(8));
	}

	@Test
	void wasteIsLostWhenTheSlotsAreFull() {
		host.block(-6, 0, -6, SAND);
		host.block(-6, 0, -5, SAND);
		PlanterRule rule = cleared(PlanterKind.ARBORETUM);
		host.put(0, HUMUS, 2);
		host.put(8, SAND, 64);
		host.put(9, STONE, 1);
		host.put(10, SAND, 63);
		host.put(11, SAND, 64);
		steps(rule, 2);
		assertEquals("minecraft:sand x64", host.show(8));
		assertEquals("minecraft:stone x1", host.show(9));
		assertEquals("minecraft:sand x64", host.show(10));
		assertEquals("minecraft:sand x64", host.show(11));
		assertEquals(HUMUS, host.blockAt(-6, 0, -5));
	}

	@Test
	void grassCountsAsWasteWhenTheWasteIsDirt() {
		host.block(-7, 0, -7, GRASS);
		PlanterRule farm = cleared(PlanterKind.FORESTRY_FARM);
		host.put(0, DIRT, 1);
		steps(farm, 1);
		assertEquals(List.of("dig minecraft:grass_block -7,0,-7", "ground -7,0,-7"), host.done);
		assertEquals("minecraft:sand x1", host.show(8));
		assertEquals(FARMLAND, host.blockAt(-7, 0, -7));

		host.done.clear();
		host.blocks.clear();
		host.put(8, null, 0);
		host.block(-6, 0, -6, GRASS);
		PlanterRule arboretum = cleared(PlanterKind.ARBORETUM);
		host.put(0, HUMUS, 1);
		steps(arboretum, 1);
		assertEquals(List.of("ground -6,0,-6"), host.done);
		assertEquals("-", host.show(8));
	}

	@Test
	void arboretumTakesBogEarthForItsGroundAndPeatBogTakesHumus() {
		fill(PlanterKind.ARBORETUM.soil(), Cell.GROUND, BOG_EARTH);
		PlanterRule arboretum = cleared(PlanterKind.ARBORETUM);
		host.put(0, HUMUS, 64);
		steps(arboretum, 40);
		assertEquals(List.of(), host.done);

		host.blocks.clear();
		fill(PlanterKind.PEAT_BOG.soil(), Cell.GROUND, HUMUS);
		fill(PlanterKind.PEAT_BOG.soil(), Cell.WATER, WATER);
		host.block(-6, 0, -6, AIR);
		PlanterRule bog = cleared(PlanterKind.PEAT_BOG);
		host.put(0, BOG_EARTH, 64);
		steps(bog, 60);
		// humus beside the hole also holds its water
		assertEquals(List.of("water -6,0,-6"), host.done);
	}
}
