package com.goodoldtimes.redpower.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/**
 * The volcano rule over a map-backed world: stone up to {@link #GROUND}, air above, a still lava
 * block at the origin. The expected counts, heights and distances were stepped from the reference
 * statements with the same dice.
 */
class VolcanoTest {
	private static final int GROUND = 10;
	private static final int PLENTY = 65535;
	/** Every draw at its highest: head 6, spread 2, every neighbour loses 1 of strength. */
	private static final Volcano.Dice HIGHEST = bound -> bound - 1;
	/** Every draw 0: head 3, spread 0, no neighbour loses strength. */
	private static final Volcano.Dice LOWEST = bound -> 0;

	enum Kind { AIR, STONE, LOG, LEAVES, SNOW, LAVA, BASALT }

	record Pos(int x, int y, int z) {
	}

	static final class MapWorld implements Volcano.World {
		final Map<Pos, Kind> blocks = new HashMap<>();
		final List<Integer> ticks = new ArrayList<>();
		int top = 125;
		int reach = 1000;
		/** From this x on, the ground is 5 blocks lower. */
		int ledgeX = Integer.MAX_VALUE;

		MapWorld() {
			blocks.put(new Pos(0, 0, 0), Kind.LAVA);
		}

		Kind at(int x, int y, int z) {
			Kind kind = blocks.get(new Pos(x, y, z));
			return kind != null ? kind : y <= (x >= ledgeX ? GROUND - 5 : GROUND) ? Kind.STONE : Kind.AIR;
		}

		@Override
		public boolean isStillLava(int x, int y, int z) {
			return at(x, y, z) == Kind.LAVA;
		}

		@Override
		public int surface(int x, int z) {
			int y = 200;
			while (at(x, y - 1, z) == Kind.AIR) {
				y--;
			}
			return y;
		}

		@Override
		public boolean isReplaceable(int x, int y, int z) {
			Kind kind = at(x, y, z);
			return kind == Kind.AIR || kind == Kind.SNOW || isTreePart(x, y, z);
		}

		@Override
		public boolean isTreePart(int x, int y, int z) {
			return at(x, y, z) == Kind.LOG || at(x, y, z) == Kind.LEAVES;
		}

		@Override
		public boolean isSnowLayer(int x, int y, int z) {
			return at(x, y, z) == Kind.SNOW;
		}

		@Override
		public boolean inReach(int x, int z) {
			return Math.abs(x) <= reach && Math.abs(z) <= reach;
		}

		@Override
		public int bottom() {
			return -64;
		}

		@Override
		public int top() {
			return top;
		}

		@Override
		public void setLava(int x, int y, int z) {
			blocks.put(new Pos(x, y, z), Kind.LAVA);
		}

		@Override
		public void setBasalt(int x, int y, int z) {
			blocks.put(new Pos(x, y, z), Kind.BASALT);
		}

		@Override
		public void clear(int x, int y, int z) {
			blocks.put(new Pos(x, y, z), Kind.AIR);
		}

		@Override
		public void tickLava(int x, int y, int z) {
			assertTrue(isStillLava(x, y, z));
			ticks.add(y);
		}

		List<Pos> all(Kind kind) {
			return blocks.entrySet().stream().filter(entry -> entry.getValue() == kind).map(Map.Entry::getKey).toList();
		}

		/** Basalt that is not the casing of the chimney. */
		long cone() {
			return all(Kind.BASALT).size() - 4L * (GROUND + 1);
		}

		long layer(int y) {
			return all(Kind.BASALT).stream().filter(pos -> pos.y() == y).count();
		}

		int basaltTop() {
			return all(Kind.BASALT).stream().mapToInt(Pos::y).max().orElseThrow();
		}

		int farthest() {
			return all(Kind.BASALT).stream().mapToInt(pos -> Math.max(Math.abs(pos.x()), Math.abs(pos.z()))).max().orElseThrow();
		}

		/** The lava is exactly the column of the origin, from it up to {@code lavaTop}. */
		void assertLavaColumn(int lavaTop) {
			assertEquals(lavaTop + 1, all(Kind.LAVA).size());
			for (int y = 0; y <= lavaTop; y++) {
				assertEquals(Kind.LAVA, at(0, y, 0), "lava at " + y);
			}
		}

		/** Ticked from the top lava down to the second block above the original ground. */
		void assertTicked(int from) {
			assertEquals(IntStream.iterate(from, y -> y >= GROUND + 2, y -> y - 1).boxed().toList(), ticks);
		}
	}

	private final MapWorld world = new MapWorld();

	private void erupt(Volcano.Dice dice, int budget) {
		assertTrue(Volcano.place(world, dice, 0, 0, 0, budget));
	}

	@Test
	void originNotLavaFailsAndWritesNothing() {
		world.blocks.clear();
		assertFalse(Volcano.place(world, HIGHEST, 0, 0, 0, 100));
		assertTrue(world.blocks.isEmpty());
	}

	@Test
	void budgetZeroMakesOnlyTheCasedChimney() {
		erupt(LOWEST, 0);
		world.assertLavaColumn(GROUND + 1);
		assertEquals(44, world.all(Kind.BASALT).size());
		for (int y = 0; y <= GROUND; y++) {
			assertEquals(Kind.BASALT, world.at(-1, y, 0));
			assertEquals(Kind.BASALT, world.at(1, y, 0));
			assertEquals(Kind.BASALT, world.at(0, y, -1));
			assertEquals(Kind.BASALT, world.at(0, y, 1));
		}
		assertTrue(world.ticks.isEmpty());
	}

	@Test
	void coneRisesInLayers() {
		erupt(HIGHEST, 200);
		world.assertLavaColumn(15);
		assertEquals(200, world.cone());
		assertEquals(60, world.layer(11));
		assertEquals(60, world.layer(12));
		assertEquals(60, world.layer(13));
		assertEquals(20, world.layer(14));
		assertEquals(5, world.farthest());
		world.assertTicked(15);
	}

	@Test
	void layerThatLosesNoStrengthSpreadsUntilTheBudgetEnds() {
		erupt(LOWEST, 200);
		world.assertLavaColumn(12);
		assertEquals(200, world.layer(11));
		assertEquals(200, world.cone());
		assertEquals(10, world.farthest());
		world.assertTicked(12);
	}

	@Test
	void randomLossFollowsTheOrderOfTheDraws() {
		Random random = new Random(42);
		int[] draws = {0};
		erupt(bound -> {
			draws[0]++;
			return random.nextInt(bound);
		}, 500);
		assertEquals(500, world.layer(11));
		assertEquals(14, world.farthest());
		assertEquals(503, draws[0]);
	}

	@Test
	void blockThatFallsAStepIsRaisedToTheSpread() {
		world.ledgeX = 5;
		world.top = 12;
		erupt(HIGHEST, PLENTY);
		assertEquals(63, world.cone());
		assertEquals(59, world.layer(11));
		assertEquals(6, world.farthest());
	}

	@Test
	void blockThatFallsAStepKeepsItsStrengthWhenTheSpreadIsZero() {
		world.ledgeX = 5;
		world.top = 12;
		erupt(bound -> bound == Volcano.SPREAD_DRAW ? 0 : bound - 1, PLENTY);
		assertEquals(60, world.cone());
		assertEquals(59, world.layer(11));
		assertEquals(5, world.farthest());
	}

	@Test
	void coneNeverLeavesTheReach() {
		world.reach = 4;
		world.top = 30;
		erupt(LOWEST, PLENTY);
		assertEquals(4, world.farthest());
		assertEquals(80, world.layer(11));
		assertEquals(1520, world.cone());
	}

	@Test
	void craterStopsAtTheTop() {
		world.top = 20;
		erupt(HIGHEST, PLENTY);
		world.assertLavaColumn(21);
		assertEquals(19, world.basaltTop());
		assertEquals(540, world.cone());
		world.assertTicked(21);
	}

	@Test
	void treeOnTheSlopeIsRemoved() {
		for (int y = 11; y <= 15; y++) {
			world.blocks.put(new Pos(2, y, 0), y <= 13 ? Kind.LOG : Kind.LEAVES);
		}
		erupt(HIGHEST, 60);
		assertEquals(60, world.layer(11));
		assertEquals(Kind.BASALT, world.at(2, 11, 0));
		assertTrue(world.all(Kind.LOG).isEmpty());
		assertTrue(world.all(Kind.LEAVES).isEmpty());
	}

	@Test
	void snowLayerGoesWithoutTheBlockAbove() {
		world.blocks.put(new Pos(2, 11, 0), Kind.SNOW);
		world.blocks.put(new Pos(2, 12, 0), Kind.LOG);
		erupt(HIGHEST, 60);
		assertEquals(Kind.BASALT, world.at(2, 11, 0));
		assertEquals(Kind.LOG, world.at(2, 12, 0));
	}
}
