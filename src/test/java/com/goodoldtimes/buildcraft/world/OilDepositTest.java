package com.goodoldtimes.buildcraft.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * The oil deposit rule (bc-energy-6) over a map-backed world: stone up to {@link #GROUND} (or the
 * height set per test), air above, every write recorded; and dice that answer from scripts and
 * record each roll.
 */
class OilDepositTest {
	private static final int GROUND = 64;
	private static final int X = 0;
	private static final int Z = 0;

	enum Kind { AIR, STONE, SAND, WATER, OIL, LEAVES }

	record Pos(int x, int y, int z) {
	}

	/** Stone up to {@code ground}, air above, with blocks set over it; writes are recorded in order. */
	static final class MapWorld implements OilDeposit.World {
		final int ground;
		final Map<Pos, Kind> blocks = new HashMap<>();
		final List<Pos> writes = new ArrayList<>();

		MapWorld(int ground) {
			this.ground = ground;
		}

		Kind at(int x, int y, int z) {
			Kind kind = blocks.get(new Pos(x, y, z));
			return kind != null ? kind : y <= ground ? Kind.STONE : Kind.AIR;
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			return at(x, y, z) == Kind.AIR;
		}

		@Override
		public boolean isOil(int x, int y, int z) {
			return at(x, y, z) == Kind.OIL;
		}

		@Override
		public boolean isWater(int x, int y, int z) {
			return at(x, y, z) == Kind.WATER;
		}

		@Override
		public boolean isSand(int x, int y, int z) {
			return at(x, y, z) == Kind.SAND;
		}

		@Override
		public boolean isCanopy(int x, int y, int z) {
			return at(x, y, z) == Kind.LEAVES;
		}

		@Override
		public int top(int x, int z) {
			int y = 200;
			while (y > -64 && isAir(x, y, z)) {
				y--;
			}
			return y;
		}

		@Override
		public void setOil(int x, int y, int z) {
			blocks.put(new Pos(x, y, z), Kind.OIL);
			writes.add(new Pos(x, y, z));
		}

		@Override
		public void setAir(int x, int y, int z) {
			blocks.put(new Pos(x, y, z), Kind.AIR);
			writes.add(new Pos(x, y, z));
		}
	}

	/** Scripted rolls: each queue first, then the default; every roll is recorded by kind. */
	static final class ScriptedDice implements OilDeposit.Dice {
		final Deque<Float> floats = new ArrayDeque<>();
		final Deque<Double> doubles = new ArrayDeque<>();
		final Deque<Integer> ints = new ArrayDeque<>();
		float defaultFloat = 0.99F;
		final List<String> calls = new ArrayList<>();

		@Override
		public float nextFloat() {
			calls.add("float");
			return floats.isEmpty() ? defaultFloat : floats.poll();
		}

		@Override
		public double nextDouble() {
			calls.add("double");
			assertFalse(doubles.isEmpty(), "unscripted double");
			return doubles.poll();
		}

		@Override
		public int nextInt(int bound) {
			calls.add("int " + bound);
			assertFalse(ints.isEmpty(), "unscripted int " + bound);
			int value = ints.poll();
			assertTrue(value >= 0 && value < bound, value + " outside " + bound);
			return value;
		}
	}

	private static final double MEDIUM = 0.001;
	private static final double LARGE = 0.00001;
	private static final double MISS = 0.5;

	/** Dice for a deposit: the two doubles, the centre offset, the radius offset, the pool radius offset. */
	private static ScriptedDice deposit(double medium, double large, int centre, int radius, int pool) {
		ScriptedDice dice = new ScriptedDice();
		dice.doubles.add(medium);
		dice.doubles.add(large);
		dice.ints.add(centre);
		dice.ints.add(radius);
		dice.ints.add(pool);
		return dice;
	}

	/** The oil blocks within distance {@code r} of {@code (X, cy, Z)}. */
	private static int oilInSphere(MapWorld world, int cy, int r) {
		int count = 0;
		for (int bx = -r; bx <= r; bx++) {
			for (int by = -r; by <= r; by++) {
				for (int bz = -r; bz <= r; bz++) {
					if (bx * bx + by * by + bz * bz <= r * r && world.isOil(X + bx, cy + by, Z + bz)) {
						count++;
					}
				}
			}
		}
		return count;
	}

	@Test
	void outsideADesertBothMissesWriteNothingAndRollTwoDoubles() {
		MapWorld world = new MapWorld(GROUND);
		ScriptedDice dice = new ScriptedDice();
		dice.doubles.add(MISS);
		dice.doubles.add(MISS);
		OilDeposit.populate(world, dice, X, Z, false);
		assertEquals(List.of(), world.writes);
		assertEquals(List.of("double", "double"), dice.calls);
	}

	@Test
	void mediumDepositOfRadiusFourFillsItsSphere() {
		MapWorld world = new MapWorld(GROUND);
		OilDeposit.populate(world, deposit(MEDIUM, MISS, 0, 0, 0), X, Z, false);
		assertEquals(257, oilInSphere(world, 20, 4));
		assertFalse(world.isOil(X + 5, 20, Z), "oil beyond the radius");
		assertFalse(world.isOil(X + 3, 20 + 3, Z), "oil beyond the radius");
	}

	@Test
	void mediumDepositOfRadiusSevenFillsItsSphere() {
		MapWorld world = new MapWorld(GROUND);
		OilDeposit.populate(world, deposit(MEDIUM, MISS, 5, 3, 0), X, Z, false);
		assertEquals(1419, oilInSphere(world, 25, 7));
	}

	@Test
	void largeDepositOfRadiusEightFillsItsSphereAndWinsOverMedium() {
		MapWorld world = new MapWorld(GROUND);
		ScriptedDice dice = deposit(MEDIUM, LARGE, 9, 0, 0);
		OilDeposit.populate(world, dice, X, Z, false);
		assertEquals(2109, oilInSphere(world, 29, 8));
		assertEquals(List.of("double", "double", "int 10", "int 9", "int 20"), dice.calls.subList(0, 5));
	}

	@Test
	void mediumSpoutStandsFourAboveTheSurfaceAndTheColumnReachesTheSphere() {
		MapWorld world = new MapWorld(GROUND);
		OilDeposit.populate(world, deposit(MEDIUM, MISS, 0, 0, 0), X, Z, false);
		for (int h = GROUND + 1; h <= GROUND + 4; h++) {
			assertTrue(world.isOil(X, h, Z), "no oil at " + h);
		}
		assertTrue(world.isAir(X, GROUND + 5, Z), "the spout is higher than 4");
		for (int y = 20; y < GROUND; y++) {
			assertTrue(world.isOil(X, y, Z), "no oil in the column at " + y);
		}
	}

	@Test
	void largeSpoutStandsThirtyAboveTheSurface() {
		MapWorld world = new MapWorld(GROUND);
		OilDeposit.populate(world, deposit(MISS, LARGE, 0, 0, 0), X, Z, false);
		for (int h = GROUND + 1; h <= GROUND + 30; h++) {
			assertTrue(world.isOil(X, h, Z), "no oil at " + h);
		}
		assertTrue(world.isAir(X, GROUND + 31, Z), "the spout is higher than 30");
	}

	@Test
	void canopyIsSkippedWhenLookingForTheSurface() {
		MapWorld world = new MapWorld(GROUND);
		world.blocks.put(new Pos(X, GROUND + 3, Z), Kind.LEAVES);
		OilDeposit.populate(world, deposit(MEDIUM, MISS, 0, 0, 0), X, Z, false);
		assertTrue(world.isOil(X, GROUND + 4, Z), "the spout should start above the ground, through the leaves");
		assertTrue(world.isAir(X, GROUND + 5, Z), "the spout started on the leaves");
	}

	@Test
	void largePoolIsCappedAtSixteenBlocksFromTheCentre() {
		MapWorld world = new MapWorld(GROUND);
		ScriptedDice dice = deposit(MISS, LARGE, 0, 0, 19);
		dice.defaultFloat = 0.0F;
		OilDeposit.populate(world, dice, X, Z, false);
		int farthest = 0;
		for (Pos pos : world.writes) {
			assertTrue(Math.abs(pos.x() - X) <= 16 && Math.abs(pos.z() - Z) <= 16, "write beyond 16: " + pos);
			if (pos.y() >= GROUND - 1) {
				farthest = Math.max(farthest, Math.max(Math.abs(pos.x() - X), Math.abs(pos.z() - Z)));
			}
		}
		assertEquals(16, farthest, "the pool should reach the cap");
		long pools = dice.calls.stream().filter("int 20"::equals).count();
		assertEquals(1, pools, "the pool radius is still drawn");
	}

	/** A desert chunk whose random column (scripted at offset 0, 0: block (2, 2)) tops at {@code y} with {@code kind}. */
	private static MapWorld desertColumn(int y, Kind kind) {
		MapWorld world = new MapWorld(y - 1);
		world.blocks.put(new Pos(X + 2, y, Z + 2), kind);
		return world;
	}

	private static ScriptedDice desertDice(float roll) {
		ScriptedDice dice = new ScriptedDice();
		dice.floats.add(roll);
		dice.ints.add(0);
		dice.ints.add(0);
		dice.doubles.add(MISS);
		dice.doubles.add(MISS);
		return dice;
	}

	@Test
	void desertPoolOnSandAboveSixtyFive() {
		MapWorld world = desertColumn(70, Kind.SAND);
		OilDeposit.populate(world, desertDice(0.98F), X, Z, true);
		assertTrue(world.isOil(X + 2, 69, Z + 2), "no oil under the pool's centre");
		assertTrue(world.isAir(X + 2, 70, Z + 2), "the sand at the pool's centre should turn to air");
	}

	@Test
	void noDesertPoolOnSandAtSixtyFive() {
		MapWorld world = desertColumn(65, Kind.SAND);
		OilDeposit.populate(world, desertDice(0.98F), X, Z, true);
		assertEquals(List.of(), world.writes);
	}

	@Test
	void noDesertPoolOnStone() {
		MapWorld world = desertColumn(70, Kind.STONE);
		OilDeposit.populate(world, desertDice(0.98F), X, Z, true);
		assertEquals(List.of(), world.writes);
	}

	@Test
	void desertRollAtOrBelowTheChanceDrawsNoColumn() {
		MapWorld world = desertColumn(70, Kind.SAND);
		ScriptedDice dice = new ScriptedDice();
		dice.floats.add(0.97F);
		dice.doubles.add(MISS);
		dice.doubles.add(MISS);
		OilDeposit.populate(world, dice, X, Z, true);
		assertEquals(List.of(), world.writes);
		assertEquals(List.of("float", "double", "double"), dice.calls);
	}

	/**
	 * The order of the rolls of a desert chunk with a pool of radius 3: the pool roll, the column,
	 * one float per pool block (the centre, then 4 × (2w + 1) on ring w, with no hole to fill when
	 * every ring roll fails), then the two deposit doubles.
	 */
	@Test
	void desertChunkWithAPoolRollsInTheOriginalOrder() {
		MapWorld world = desertColumn(70, Kind.SAND);
		ScriptedDice dice = desertDice(0.98F);
		OilDeposit.populate(world, dice, X, Z, true);
		List<String> expected = new ArrayList<>(List.of("float", "int 10", "int 10"));
		expected.addAll(Collections.nCopies(1 + 12 + 20 + 28, "float"));
		expected.addAll(List.of("double", "double"));
		assertEquals(expected, dice.calls);
	}

	@Test
	void forcedPoolBlockOnWaterBecomesOil() {
		MapWorld world = new MapWorld(GROUND);
		world.blocks.put(new Pos(X, GROUND, Z), Kind.WATER);
		ScriptedDice dice = new ScriptedDice();
		OilDeposit.setOilWithChance(world, dice, 1.0F, X, GROUND, Z, true);
		assertTrue(world.isOil(X, GROUND, Z));
		assertTrue(world.isOil(X, GROUND - 1, Z));
		assertEquals(List.of("float"), dice.calls, "the forced set still rolls");
	}

	@Test
	void poolBlockNeedsOilBelowOrBeside() {
		MapWorld world = new MapWorld(GROUND);
		ScriptedDice dice = new ScriptedDice();
		dice.defaultFloat = 0.0F;
		OilDeposit.setOilWithChance(world, dice, 0.5F, X, GROUND, Z, false);
		assertEquals(List.of(), world.writes);
		world.blocks.put(new Pos(X + 1, GROUND - 1, Z), Kind.OIL);
		OilDeposit.setOilWithChance(world, dice, 0.5F, X, GROUND, Z, false);
		assertTrue(world.isAir(X, GROUND, Z), "the stone target should turn to air");
		assertTrue(world.isOil(X, GROUND - 1, Z));
	}
}
