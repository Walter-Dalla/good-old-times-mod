package com.goodoldtimes.ic2.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.device.TerraformRule.Kind;
import com.goodoldtimes.ic2.device.TerraformRule.Outcome;

/** The terraformer's aim, energy and active look; the expected numbers were stepped in jshell. */
class TerraformRuleTest {
	/** An in-memory world: air everywhere but the blocks set; records the calls a program makes besides blocks. */
	static final class FakeWorld implements TerraformRule.World {
		/** The kinds the fake treats as full opaque cubes. */
		static final Set<Kind> SOLID = EnumSet.of(Kind.STONE, Kind.DIRT, Kind.GRASS_BLOCK, Kind.SAND, Kind.GRAVEL, Kind.MYCELIUM,
				Kind.PLANKS, Kind.LOG, Kind.RUBBER_WOOD, Kind.SNOW_BLOCK, Kind.PUMPKIN, Kind.MUSHROOM_BLOCK, Kind.OTHER);

		final Map<List<Integer>, Kind> blocks = new HashMap<>();
		final Map<List<Integer>, String> biomes = new HashMap<>();
		final List<List<Integer>> saplingsGrown = new ArrayList<>();
		final List<List<Integer>> mushroomsGrown = new ArrayList<>();
		final List<List<Integer>> ripened = new ArrayList<>();
		/** Each {@link #setLike}: x, y, z, then the log's x, y, z. */
		final List<List<Integer>> likes = new ArrayList<>();
		boolean mushroomsGrow = true;
		boolean raining;

		FakeWorld put(int x, int y, int z, Kind kind) {
			set(x, y, z, kind);
			return this;
		}

		@Override
		public int minY() {
			return 0;
		}

		@Override
		public Kind kind(int x, int y, int z) {
			return blocks.getOrDefault(List.of(x, y, z), Kind.AIR);
		}

		@Override
		public boolean solid(int x, int y, int z) {
			return SOLID.contains(kind(x, y, z));
		}

		@Override
		public void set(int x, int y, int z, Kind kind) {
			if (kind == Kind.AIR) {
				blocks.remove(List.of(x, y, z));
			} else {
				blocks.put(List.of(x, y, z), kind);
			}
		}

		@Override
		public void setLike(int x, int y, int z, Kind kind, int fromX, int fromY, int fromZ) {
			set(x, y, z, kind);
			likes.add(List.of(x, y, z, fromX, fromY, fromZ));
		}

		@Override
		public boolean canHoldSnowLayer(int x, int y, int z) {
			return kind(x, y, z) == Kind.AIR && solid(x, y - 1, z);
		}

		@Override
		public void growSapling(int x, int y, int z) {
			saplingsGrown.add(List.of(x, y, z));
		}

		@Override
		public boolean growMushroom(int x, int y, int z) {
			mushroomsGrown.add(List.of(x, y, z));
			if (mushroomsGrow) {
				set(x, y, z, Kind.MUSHROOM_BLOCK);
			}
			return mushroomsGrow;
		}

		@Override
		public void ripen(int x, int y, int z) {
			ripened.add(List.of(x, y, z));
		}

		@Override
		public void startRain() {
			raining = true;
		}

		@Override
		public String biomeAt(int x, int z) {
			return biomes.getOrDefault(List.of(x, z), "minecraft:plains");
		}

		@Override
		public void setBiome(int x, int z, String biome) {
			biomes.put(List.of(x, z), biome);
		}
	}

	/** A program that answers a fixed result and records where it was aimed. */
	private static final class Scripted implements TerraformRule.Program {
		final List<int[]> aims = new ArrayList<>();
		boolean hits;

		Scripted(boolean hits) {
			this.hits = hits;
		}

		@Override
		public int range() {
			return 40;
		}

		@Override
		public int cost() {
			return 4000;
		}

		@Override
		public boolean terraform(TerraformRule.World world, int x, int z, int y, Random random) {
			aims.add(new int[] {x, z, y});
			return hits;
		}
	}

	@Test
	void aFreshAimMovesEachAxisByTwoDrawsOfAFifthOfTheRange() {
		TerraformRule rule = new TerraformRule();
		rule.setEnergy(10_000);
		Scripted program = new Scripted(true);
		rule.tick(new FakeWorld(), program, 100, 64, -20, new Random(42L));
		assertEquals(95, program.aims.get(0)[0]);
		assertEquals(-12, program.aims.get(0)[1]);
		assertEquals(64, program.aims.get(0)[2]);
	}

	@Test
	void afterAHitTheNextAimMovesFromItByATenthOfTheRange() {
		TerraformRule rule = new TerraformRule();
		rule.setEnergy(10_000);
		Scripted program = new Scripted(true);
		Random random = new Random(42L);
		rule.tick(new FakeWorld(), program, 100, 64, -20, random);
		rule.tick(new FakeWorld(), program, 100, 64, -20, random);
		assertEquals(95, program.aims.get(1)[0]);
		assertEquals(-9, program.aims.get(1)[1]);
		assertTrue(rule.hasLastHit());
		assertEquals(95, rule.lastX());
		assertEquals(-9, rule.lastZ());
	}

	@Test
	void aThousandFreshAimsStayWithinAFifthOfTheRange() {
		Random random = new Random(42L);
		for (int i = 0; i < 1000; i++) {
			TerraformRule rule = new TerraformRule();
			rule.setEnergy(10_000);
			Scripted program = new Scripted(false);
			rule.tick(new FakeWorld(), program, 0, 64, 0, random);
			int[] aim = program.aims.get(0);
			assertTrue(Math.abs(aim[0]) <= 8 && Math.abs(aim[1]) <= 8, "aim " + aim[0] + ", " + aim[1]);
		}
	}

	@Test
	void aThousandAimsAfterHitsStayWithinATenthOfTheRangeOfTheLastHit() {
		TerraformRule rule = new TerraformRule();
		rule.setEnergy(TerraformRule.CAPACITY);
		Scripted program = new Scripted(true);
		Random random = new Random(42L);
		for (int i = 0; i < 1000; i++) {
			rule.setEnergy(TerraformRule.CAPACITY);
			rule.tick(new FakeWorld(), program, 0, 64, 0, random);
		}
		for (int i = 1; i < 1000; i++) {
			int[] before = program.aims.get(i - 1);
			int[] aim = program.aims.get(i);
			assertTrue(Math.abs(aim[0] - before[0]) <= 4 && Math.abs(aim[1] - before[1]) <= 4, "step " + i);
		}
	}

	@Test
	void aThousandAimsAfterMissesStayWithinTheRangeWithTheFailuresCappedAtFour() {
		TerraformRule rule = new TerraformRule();
		Scripted program = new Scripted(false);
		Random random = new Random(42L);
		int widest = 0;
		for (int i = 0; i < 1000; i++) {
			rule.setEnergy(TerraformRule.CAPACITY);
			rule.tick(new FakeWorld(), program, 0, 64, 0, random);
			int[] aim = program.aims.get(i);
			widest = Math.max(widest, Math.max(Math.abs(aim[0]), Math.abs(aim[1])));
			assertTrue(widest <= 40, "aim " + aim[0] + ", " + aim[1]);
		}
		assertTrue(widest > 32, "the spread reaches past four fifths of the range once the failures are capped");
	}

	@Test
	void aHitPaysThePriceAndAMissATenth() {
		TerraformRule rule = new TerraformRule();
		rule.setEnergy(10_000);
		Scripted program = new Scripted(true);
		assertEquals(Outcome.HIT, rule.tick(new FakeWorld(), program, 0, 64, 0, new Random(1L)));
		assertEquals(6000, rule.energy());
		assertEquals(0, rule.failedAttempts());
		program.hits = false;
		assertEquals(Outcome.MISS, rule.tick(new FakeWorld(), program, 0, 64, 0, new Random(1L)));
		assertEquals(5600, rule.energy());
		assertEquals(1, rule.failedAttempts());
		assertFalse(rule.hasLastHit());
	}

	@Test
	void lessEnergyThanThePriceOrNoProgramDoesNothing() {
		TerraformRule rule = new TerraformRule();
		rule.setEnergy(3999);
		Scripted program = new Scripted(true);
		assertEquals(Outcome.IDLE, rule.tick(new FakeWorld(), program, 0, 64, 0, new Random(1L)));
		assertEquals(Outcome.IDLE, rule.tick(new FakeWorld(), null, 0, 64, 0, new Random(1L)));
		assertEquals(3999, rule.energy());
		assertTrue(program.aims.isEmpty());
	}

	@Test
	void theActiveLookGoesOutOnTheThirtySecondIdleTick() {
		TerraformRule rule = new TerraformRule();
		rule.setEnergy(4000);
		rule.tick(new FakeWorld(), new Scripted(true), 0, 64, 0, new Random(1L));
		assertTrue(rule.active());
		for (int i = 1; i <= 31; i++) {
			rule.tick(new FakeWorld(), null, 0, 64, 0, new Random(1L));
			assertTrue(rule.active(), "idle tick " + i);
		}
		rule.tick(new FakeWorld(), null, 0, 64, 0, new Random(1L));
		assertFalse(rule.active());
	}

	@Test
	void energyFillsToTheCapacityAndTheRestComesBack() {
		TerraformRule rule = new TerraformRule();
		rule.setEnergy(TerraformRule.CAPACITY - 100);
		assertEquals(412, rule.inject(512));
		assertEquals(TerraformRule.CAPACITY, rule.energy());
		assertTrue(TerraformRule.overloads(513));
		assertFalse(TerraformRule.overloads(512));
		rule.setEnergy(TerraformRule.CAPACITY - TerraformRule.MAX_INPUT);
		assertTrue(rule.demandsEnergy());
		rule.setEnergy(TerraformRule.CAPACITY - TerraformRule.MAX_INPUT + 1);
		assertFalse(rule.demandsEnergy());
	}

	@Test
	void theColumnSearchesStopAtTheFirstBlockAndTheFirstSolidBlock() {
		FakeWorld world = new FakeWorld().put(0, 10, 0, Kind.STONE).put(0, 12, 0, Kind.WATER);
		assertEquals(12, world.firstBlockFrom(0, 0, 30));
		assertEquals(10, world.firstSolidBlockFrom(0, 0, 30));
		assertEquals(TerraformRule.NO_BLOCK, world.firstBlockFrom(5, 5, 30));
	}
}
