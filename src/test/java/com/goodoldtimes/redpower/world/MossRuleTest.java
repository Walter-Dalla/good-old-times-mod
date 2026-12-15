package com.goodoldtimes.redpower.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** The moss and crack rules around a block at the origin, in an empty roofed world. */
class MossRuleTest {
	private static final Pos NORTH = new Pos(0, 0, -1);
	private static final Pos SOUTH = new Pos(0, 0, 1);
	private static final Pos WEST = new Pos(-1, 0, 0);
	private static final Pos EAST = new Pos(1, 0, 0);

	enum Block { COBBLE, STONE_BRICK, MOSSY_COBBLE, MOSSY_STONE_BRICK, STONE, WATER, LAVA }

	record Pos(int x, int y, int z) {
		Pos above() {
			return new Pos(x, y + 1, z);
		}
	}

	/** Air unless set; nothing sees the sky unless listed. */
	static final class MapWorld implements MossRule.World {
		final Map<Pos, Block> blocks = new HashMap<>();
		final Set<Pos> sky = new HashSet<>();

		@Override
		public MossRule.Kind kind(int x, int y, int z) {
			Block block = blocks.get(new Pos(x, y, z));
			return block == Block.COBBLE ? MossRule.Kind.COBBLE
					: block == Block.STONE_BRICK ? MossRule.Kind.STONE_BRICK : MossRule.Kind.OTHER;
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			return !blocks.containsKey(new Pos(x, y, z));
		}

		@Override
		public boolean seesSky(int x, int y, int z) {
			return sky.contains(new Pos(x, y, z));
		}

		@Override
		public boolean isWater(int x, int y, int z) {
			return blocks.get(new Pos(x, y, z)) == Block.WATER;
		}

		@Override
		public boolean isLava(int x, int y, int z) {
			return blocks.get(new Pos(x, y, z)) == Block.LAVA;
		}

		@Override
		public void setMossy(int x, int y, int z, MossRule.Kind kind) {
			blocks.put(new Pos(x, y, z), kind == MossRule.Kind.COBBLE ? Block.MOSSY_COBBLE : Block.MOSSY_STONE_BRICK);
		}
	}

	/** Always the same answer; counts the draws. */
	static final class FixedDice implements MossRule.Dice {
		final int answer;
		int draws;

		FixedDice(int answer) {
			this.answer = answer;
		}

		@Override
		public int nextInt(int bound) {
			assertEquals(2, bound);
			draws++;
			return answer;
		}
	}

	private final MapWorld world = new MapWorld();
	private final FixedDice yes = new FixedDice(0);
	private final FixedDice no = new FixedDice(1);

	/** Cobblestone on the four sides, each with water on its outer side. */
	private void wetCobbleAround() {
		for (Pos side : new Pos[] {NORTH, SOUTH, WEST, EAST}) {
			world.blocks.put(side, Block.COBBLE);
			world.blocks.put(new Pos(side.x() * 2, 0, side.z() * 2), Block.WATER);
		}
	}

	private void spread(MossRule.Dice dice) {
		MossRule.spread(world, dice, 0, 0, 0);
	}

	private boolean cracks(MossRule.Dice dice) {
		return MossRule.cracks(world, dice, 0, 0, 0);
	}

	private void assertMossy(Pos... mossy) {
		Set<Pos> found = new HashSet<>();
		world.blocks.forEach((pos, block) -> {
			if (block == Block.MOSSY_COBBLE || block == Block.MOSSY_STONE_BRICK) {
				found.add(pos);
			}
		});
		assertEquals(Set.of(mossy), found);
	}

	@Test
	void wetNeighboursAllTurnMossyInOneTick() {
		wetCobbleAround();
		spread(yes);
		assertMossy(NORTH, SOUTH, WEST, EAST);
		assertEquals(4, yes.draws);
	}

	@Test
	void eachKindTurnsIntoItsOwnMossyBlock() {
		wetCobbleAround();
		world.blocks.put(EAST, Block.STONE_BRICK);
		world.blocks.put(WEST, Block.STONE);
		spread(yes);
		assertEquals(Block.MOSSY_COBBLE, world.blocks.get(NORTH));
		assertEquals(Block.MOSSY_STONE_BRICK, world.blocks.get(EAST));
		assertEquals(Block.STONE, world.blocks.get(WEST));
	}

	@Test
	void coveredSourceDoesNothing() {
		wetCobbleAround();
		world.blocks.put(new Pos(0, 1, 0), Block.STONE);
		spread(yes);
		assertMossy();
	}

	@Test
	void sourceUnderTheSkyDoesNothing() {
		wetCobbleAround();
		world.sky.add(new Pos(0, 1, 0));
		spread(yes);
		assertMossy();
	}

	@Test
	void coveredNeighbourIsSkippedAndTheOthersGoOn() {
		wetCobbleAround();
		world.blocks.put(NORTH.above(), Block.STONE);
		world.sky.add(NORTH.above());
		spread(yes);
		assertMossy(SOUTH, WEST, EAST);
	}

	@Test
	void neighbourUnderTheSkyEndsTheTick() {
		wetCobbleAround();
		world.sky.add(WEST.above());
		spread(yes);
		assertMossy(NORTH, SOUTH);
	}

	@Test
	void otherBlockUnderTheSkyDoesNotEndTheTick() {
		wetCobbleAround();
		world.blocks.put(NORTH, Block.STONE);
		world.sky.add(NORTH.above());
		spread(yes);
		assertMossy(SOUTH, WEST, EAST);
	}

	@Test
	void dryNeighbourNeverConvertsNorDraws() {
		world.blocks.put(NORTH, Block.COBBLE);
		world.blocks.put(new Pos(0, -1, -1), Block.WATER);
		world.blocks.put(new Pos(0, 0, -2), Block.LAVA);
		spread(yes);
		assertMossy();
		assertEquals(0, yes.draws);
	}

	@Test
	void lostDrawConvertsNothing() {
		wetCobbleAround();
		spread(no);
		assertMossy();
		assertEquals(4, no.draws);
	}

	@Test
	void brickCracksBetweenLavaAndWater() {
		world.blocks.put(new Pos(0, 1, 0), Block.LAVA);
		world.blocks.put(new Pos(0, -1, 0), Block.WATER);
		assertTrue(cracks(yes));
		assertFalse(cracks(no));
		assertEquals(1, no.draws);
	}

	@Test
	void brickCracksFromItsSides() {
		world.blocks.put(EAST, Block.LAVA);
		world.blocks.put(NORTH, Block.WATER);
		assertTrue(cracks(yes));
	}

	@Test
	void brickNeedsBothLiquids() {
		world.blocks.put(EAST, Block.LAVA);
		assertFalse(cracks(yes));
		world.blocks.put(EAST, Block.WATER);
		assertFalse(cracks(yes));
		assertEquals(0, yes.draws);
	}
}
