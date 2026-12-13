package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.builders.FillerPattern.Bounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Fill, remove and flatten. Every expected sequence was stepped in jshell from the reference
 * statements over the same toy world; a placed cell becomes stone, a broken one air.
 */
class FillerPatternTest {
	enum Block { STONE, BEDROCK, WATER, LAVA }

	/** A sparse world: a missing cell is air. Logs {@code P x,y,z} for a place, {@code B x,y,z} for a break. */
	static final class FakeWorld implements FillerCells {
		final Map<List<Integer>, Block> blocks = new HashMap<>();
		final List<String> log = new ArrayList<>();
		int machineX;
		int machineY;
		int machineZ;
		int bottomY = 0;
		int topY = 128;

		FakeWorld set(int x, int y, int z, Block block) {
			blocks.put(List.of(x, y, z), block);
			return this;
		}

		Block get(int x, int y, int z) {
			return blocks.get(List.of(x, y, z));
		}

		@Override
		public boolean soft(int x, int y, int z) {
			Block block = get(x, y, z);
			return block == null || block == Block.WATER;
		}

		@Override
		public boolean unbreakable(int x, int y, int z) {
			Block block = get(x, y, z);
			return block == Block.BEDROCK || block == Block.LAVA;
		}

		@Override
		public void place(int x, int y, int z) {
			log.add("P" + x + "," + y + "," + z);
			set(x, y, z, Block.STONE);
		}

		@Override
		public void breakBlock(int x, int y, int z) {
			log.add("B" + x + "," + y + "," + z);
			blocks.remove(List.of(x, y, z));
		}

		@Override
		public int machineX() {
			return machineX;
		}

		@Override
		public int machineY() {
			return machineY;
		}

		@Override
		public int machineZ() {
			return machineZ;
		}

		@Override
		public int bottomY() {
			return bottomY;
		}

		@Override
		public int topY() {
			return topY;
		}

		/** Calls the pattern with material until it is done; the number of calls, then the log. */
		String run(FillerPattern pattern, Bounds box) {
			int calls = 0;
			boolean done = false;
			while (!done && calls < 500) {
				done = pattern.iterate(this, box, true);
				calls++;
			}
			return calls + " " + String.join(" ", log);
		}
	}

	@Test
	void fillTakesTheFirstSoftCellByHeightThenXThenZ() {
		FakeWorld world = new FakeWorld().set(1, 1, 0, Block.STONE).set(0, 2, 1, Block.WATER);
		assertEquals("12 P0,1,0 P0,1,1 P1,1,1 P2,1,0 P2,1,1 P0,2,0 P0,2,1 P1,2,0 P1,2,1 P2,2,0 P2,2,1",
				world.run(FillerPattern.FILL, new Bounds(0, 1, 0, 2, 2, 1)));
	}

	@Test
	void withoutMaterialAPatternWithWorkLeftPlacesNothingAndIsNotDone() {
		FakeWorld world = new FakeWorld();
		assertFalse(FillerPattern.FILL.iterate(world, new Bounds(0, 1, 0, 2, 2, 1), false));
		assertFalse(FillerPattern.FLATTEN.iterate(world, new Bounds(0, 3, 0, 1, 4, 1), false));
		assertEquals(List.of(), world.log);
	}

	@Test
	void aFullBoxIsDoneAtOnce() {
		FakeWorld world = new FakeWorld().set(0, 0, 0, Block.STONE);
		assertTrue(FillerPattern.FILL.iterate(world, new Bounds(0, 0, 0, 0, 0, 0), true));
		assertEquals(List.of(), world.log);
	}

	@Test
	void removeBreaksTheLastBlockOfTheLowestLayerAndSkipsBedrockLavaAndWater() {
		FakeWorld world = new FakeWorld()
				.set(0, 0, 0, Block.STONE).set(1, 0, 1, Block.STONE).set(1, 0, 0, Block.BEDROCK)
				.set(0, 1, 1, Block.LAVA).set(1, 1, 1, Block.STONE)
				.set(0, 2, 0, Block.STONE).set(1, 2, 0, Block.WATER);
		assertEquals("5 B1,0,1 B0,0,0 B1,1,1 B0,2,0", world.run(FillerPattern.REMOVE, new Bounds(0, 0, 0, 1, 2, 1)));
		assertEquals(Block.BEDROCK, world.get(1, 0, 0));
		assertEquals(Block.LAVA, world.get(0, 1, 1));
		assertEquals(Block.WATER, world.get(1, 2, 0));
	}

	@Test
	void flattenFillsTheDeepestHolesFirstThenClearsUpToTheTopWhateverTheBoxTop() {
		FakeWorld world = new FakeWorld();
		for (int x = 0; x < 2; x++) {
			for (int z = 0; z < 2; z++) {
				world.set(x, 0, z, Block.STONE);
			}
		}
		world.set(0, 1, 0, Block.STONE).set(0, 1, 1, Block.STONE).set(1, 1, 0, Block.STONE)
				.set(0, 3, 0, Block.STONE).set(1, 5, 1, Block.STONE).set(0, 128, 1, Block.STONE)
				.set(1, 129, 0, Block.STONE).set(1, 4, 0, Block.BEDROCK);
		assertEquals("9 P1,1,1 P1,2,1 P1,2,0 P0,2,1 P0,2,0 B0,3,0 B1,5,1 B0,128,1",
				world.run(FillerPattern.FLATTEN, new Bounds(0, 3, 0, 1, 4, 1)));
		assertEquals(Block.STONE, world.get(1, 129, 0), "above the top is left alone");
		assertEquals(Block.BEDROCK, world.get(1, 4, 0));
	}

	@Test
	void flattenFillsAnOpenColumnFromTheBottomUp() {
		FakeWorld world = new FakeWorld();
		world.bottomY = -3;
		assertEquals("4 P0,-3,0 P0,-2,0 P0,-1,0", world.run(FillerPattern.FLATTEN, new Bounds(0, 0, 0, 0, 0, 0)));
	}

	@Test
	void idsFollowTheOriginalRegistrationOrder() {
		assertEquals(1, FillerPattern.FILL.id());
		assertEquals(2, FillerPattern.FLATTEN.id());
		assertEquals(3, FillerPattern.REMOVE.id());
		assertEquals(4, FillerPattern.WALLS.id());
		assertEquals(5, FillerPattern.PYRAMID.id());
		assertEquals(6, FillerPattern.STAIRS.id());
	}
}
