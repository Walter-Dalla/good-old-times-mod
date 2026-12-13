package com.goodoldtimes.ic2.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.device.TerraformRule.Kind;
import com.goodoldtimes.ic2.device.TerraformRuleTest.FakeWorld;

/** Each branch of the six programs that changes a block, on the fake world; the terraformer stands at height 64. */
class TerraformProgramTest {
	private static final int HEIGHT = 64;

	/** A random source that answers the draws it is given, in order, and records each bound asked. */
	private static final class Dice extends Random {
		private final Deque<Integer> answers = new ArrayDeque<>();
		final List<Integer> bounds = new ArrayList<>();

		Dice(int... answers) {
			for (int answer : answers) {
				this.answers.add(answer);
			}
		}

		@Override
		public int nextInt(int bound) {
			bounds.add(bound);
			int answer = answers.isEmpty() ? bound - 1 : answers.poll();
			assertTrue(answer >= 0 && answer < bound, "answer " + answer + " for bound " + bound);
			return answer;
		}

		@Override
		public boolean nextBoolean() {
			bounds.add(2);
			return !answers.isEmpty() && answers.poll() != 0;
		}
	}

	/** A column of stone up to {@code top} − 1 under the given blocks, from {@code top} up. */
	private static FakeWorld column(FakeWorld world, int x, int z, int top, Kind... above) {
		for (int y = top - 3; y < top; y++) {
			world.put(x, y, z, Kind.STONE);
		}
		for (int i = 0; i < above.length; i++) {
			world.put(x, top + i, z, above[i]);
		}
		return world;
	}

	private static boolean run(TerraformProgram program, FakeWorld world, Random random) {
		return program.terraform(world, 0, 0, HEIGHT, random);
	}

	@Test
	void theProgramsHaveTheOriginalRangesAndPrices() {
		assertEquals(List.of(40, 60, 50, 40, 40, 25), List.of(TerraformProgram.values()).stream().map(TerraformProgram::range).toList());
		assertEquals(List.of(4000, 3000, 2000, 2500, 4000, 8000),
				List.of(TerraformProgram.values()).stream().map(TerraformProgram::cost).toList());
	}

	@Test
	void anEmptyColumnIsAMissForEveryProgram() {
		for (TerraformProgram program : TerraformProgram.values()) {
			assertFalse(run(program, new FakeWorld(), new Dice(1)), program.name());
		}
	}

	// Chilling

	@Test
	void chillingFreezesTheWaterOnTop() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.WATER);
		assertTrue(run(TerraformProgram.CHILLING, world, new Dice()));
		assertEquals(Kind.ICE, world.kind(0, 60, 0));
	}

	@Test
	void chillingFreezesTheWaterUnderIce() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.WATER, Kind.ICE);
		assertTrue(run(TerraformProgram.CHILLING, world, new Dice()));
		assertEquals(Kind.ICE, world.kind(0, 60, 0));
		assertEquals(Kind.AIR, world.kind(0, 62, 0));
	}

	@Test
	void chillingTurnsASnowLayerSurroundedBySnowIntoASnowBlock() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.SNOW_LAYER);
		column(world, 1, 0, 60, Kind.SNOW_LAYER);
		column(world, -1, 0, 60, Kind.SNOW_BLOCK);
		column(world, 0, 1, 61, Kind.SNOW_LAYER);
		column(world, 0, -1, 60, Kind.SNOW_LAYER);
		assertTrue(run(TerraformProgram.CHILLING, world, new Dice()));
		assertEquals(Kind.SNOW_BLOCK, world.kind(0, 60, 0));
	}

	@Test
	void chillingPutsASnowLayerOnTheFirstNeighbourWithoutSnowAndMisses() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.SNOW_LAYER);
		column(world, 1, 0, 60, Kind.SNOW_LAYER);
		column(world, -1, 0, 60, Kind.GRASS_BLOCK);
		column(world, 0, 1, 60, Kind.GRASS_BLOCK);
		assertFalse(run(TerraformProgram.CHILLING, world, new Dice()));
		assertEquals(Kind.SNOW_LAYER, world.kind(0, 60, 0));
		assertEquals(Kind.SNOW_LAYER, world.kind(-1, 61, 0));
		assertEquals(Kind.AIR, world.kind(0, 61, 1), "the search stops at the first neighbour without snow");
	}

	@Test
	void chillingPutsASnowLayerOnTopOfGroundAndMisses() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.GRASS_BLOCK);
		assertFalse(run(TerraformProgram.CHILLING, world, new Dice()));
		assertEquals(Kind.SNOW_LAYER, world.kind(0, 61, 0));
	}

	@Test
	void chillingPutsASnowLayerOnIceAndMisses() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.ICE);
		assertFalse(run(TerraformProgram.CHILLING, world, new Dice()));
		assertEquals(Kind.SNOW_LAYER, world.kind(0, 61, 0));
	}

	// Desertification

	@Test
	void desertificationTurnsDirtIntoSand() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.DIRT);
		assertTrue(run(TerraformProgram.DESERTIFICATION, world, new Dice()));
		assertEquals(Kind.SAND, world.kind(0, 60, 0));
	}

	@Test
	void desertificationTurnsGrassAndTheDirtUnderItIntoSand() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.DIRT, Kind.DIRT, Kind.GRASS_BLOCK);
		assertTrue(run(TerraformProgram.DESERTIFICATION, world, new Dice()));
		assertEquals(Kind.SAND, world.kind(0, 62, 0));
		assertEquals(Kind.SAND, world.kind(0, 61, 0));
		assertEquals(Kind.DIRT, world.kind(0, 60, 0));
	}

	@Test
	void desertificationTurnsFarmlandIntoSand() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.STONE, Kind.FARMLAND);
		assertTrue(run(TerraformProgram.DESERTIFICATION, world, new Dice()));
		assertEquals(Kind.SAND, world.kind(0, 61, 0));
	}

	@Test
	void desertificationDigsThroughSandToTheDirtBelow() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.DIRT, Kind.SAND, Kind.SAND);
		assertTrue(run(TerraformProgram.DESERTIFICATION, world, new Dice()));
		assertEquals(Kind.SAND, world.kind(0, 60, 0));
	}

	@Test
	void desertificationRemovesWaterSnowLayersLeavesAndPlants() {
		for (Kind kind : List.of(Kind.WATER, Kind.SNOW_LAYER, Kind.LEAVES, Kind.RUBBER_LEAVES, Kind.TALL_GRASS, Kind.POPPY, Kind.DANDELION,
				Kind.SAPLING, Kind.WHEAT, Kind.RED_MUSHROOM, Kind.BROWN_MUSHROOM, Kind.PUMPKIN, Kind.RUBBER_SAPLING)) {
			FakeWorld world = column(new FakeWorld(), 0, 0, 60, kind);
			assertTrue(run(TerraformProgram.DESERTIFICATION, world, new Dice()), kind.name());
			assertEquals(Kind.AIR, world.kind(0, 60, 0), kind.name());
		}
	}

	@Test
	void desertificationMeltsIceAndSnowBlocksIntoWater() {
		for (Kind kind : List.of(Kind.ICE, Kind.SNOW_BLOCK)) {
			FakeWorld world = column(new FakeWorld(), 0, 0, 60, kind);
			assertTrue(run(TerraformProgram.DESERTIFICATION, world, new Dice()), kind.name());
			assertEquals(Kind.WATER, world.kind(0, 60, 0), kind.name());
		}
	}

	@Test
	void desertificationSetsWoodOnFireOnceInFifteen() {
		for (Kind kind : List.of(Kind.PLANKS, Kind.LOG, Kind.RUBBER_WOOD)) {
			FakeWorld world = column(new FakeWorld(), 0, 0, 60, kind);
			Dice dice = new Dice(0);
			assertTrue(run(TerraformProgram.DESERTIFICATION, world, dice), kind.name());
			assertEquals(Kind.FIRE, world.kind(0, 60, 0), kind.name());
			assertEquals(List.of(15), dice.bounds);
		}
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.LOG);
		assertFalse(run(TerraformProgram.DESERTIFICATION, world, new Dice(1)));
		assertEquals(Kind.LOG, world.kind(0, 60, 0));
	}

	@Test
	void desertificationLeavesNewerBlocksAlone() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.OTHER);
		assertFalse(run(TerraformProgram.DESERTIFICATION, world, new Dice()));
		assertEquals(Kind.OTHER, world.kind(0, 60, 0));
	}

	// Irrigation

	@Test
	void irrigationStartsTheRainOnceInFortyEightThousand() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.SAND);
		Dice dice = new Dice(0);
		assertTrue(run(TerraformProgram.IRRIGATION, world, dice));
		assertTrue(world.raining);
		assertEquals(Kind.SAND, world.kind(0, 60, 0));
		assertEquals(List.of(48_000), dice.bounds);
	}

	@Test
	void irrigationTurnsTheTwoLowestSandsOfTheTopIntoDirt() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.SAND, Kind.SAND, Kind.SAND);
		assertTrue(run(TerraformProgram.IRRIGATION, world, new Dice(1)));
		assertEquals(Kind.DIRT, world.kind(0, 60, 0));
		assertEquals(Kind.DIRT, world.kind(0, 61, 0));
		assertEquals(Kind.SAND, world.kind(0, 62, 0));
	}

	@Test
	void irrigationSpreadsGrassFromTallGrassOntoNeighbouringDirt() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.GRASS_BLOCK, Kind.TALL_GRASS);
		column(world, 1, 0, 60, Kind.DIRT);
		column(world, -1, 0, 60, Kind.DIRT);
		assertTrue(run(TerraformProgram.IRRIGATION, world, new Dice(1, 1, 0)));
		assertEquals(Kind.DIRT, world.kind(1, 60, 0), "the first neighbour is skipped half the time");
		assertEquals(Kind.GRASS_BLOCK, world.kind(-1, 60, 0));
	}

	@Test
	void irrigationGrowsTallGrassOnNeighbouringGrass() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.GRASS_BLOCK, Kind.TALL_GRASS);
		column(world, 1, 0, 60, Kind.GRASS_BLOCK);
		assertTrue(run(TerraformProgram.IRRIGATION, world, new Dice(1, 0)));
		assertEquals(Kind.TALL_GRASS, world.kind(1, 61, 0));
	}

	@Test
	void irrigationGrowsSaplingsAndRubberSaplings() {
		for (Kind kind : List.of(Kind.SAPLING, Kind.RUBBER_SAPLING)) {
			FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.GRASS_BLOCK, kind);
			assertTrue(run(TerraformProgram.IRRIGATION, world, new Dice(1)), kind.name());
			assertEquals(List.of(List.of(0, 61, 0)), world.saplingsGrown, kind.name());
		}
	}

	@Test
	void irrigationGrowsALogUpWithLeavesOfItsWoodInTheEmptySpots() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.LOG);
		world.put(1, 61, 0, Kind.STONE);
		assertTrue(run(TerraformProgram.IRRIGATION, world, new Dice(1)));
		assertEquals(Kind.LOG, world.kind(0, 61, 0));
		assertEquals(Kind.LEAVES, world.kind(0, 62, 0));
		assertEquals(Kind.STONE, world.kind(1, 61, 0));
		assertEquals(Kind.LEAVES, world.kind(-1, 61, 0));
		assertEquals(Kind.LEAVES, world.kind(0, 61, 1));
		assertEquals(Kind.LEAVES, world.kind(0, 61, -1));
		assertEquals(List.of(List.of(0, 61, 0, 0, 60, 0), List.of(0, 62, 0, 0, 60, 0), List.of(-1, 61, 0, 0, 60, 0),
				List.of(0, 61, 1, 0, 60, 0), List.of(0, 61, -1, 0, 60, 0)), world.likes);
	}

	@Test
	void irrigationRipensWheat() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.FARMLAND, Kind.WHEAT);
		assertTrue(run(TerraformProgram.IRRIGATION, world, new Dice(1)));
		assertEquals(List.of(List.of(0, 61, 0)), world.ripened);
	}

	@Test
	void irrigationPutsOutFire() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.GRASS_BLOCK, Kind.FIRE);
		assertTrue(run(TerraformProgram.IRRIGATION, world, new Dice(1)));
		assertEquals(Kind.AIR, world.kind(0, 61, 0));
	}

	@Test
	void irrigationMissesOnOtherGround() {
		FakeWorld world = column(new FakeWorld(), 0, 0, 60, Kind.GRASS_BLOCK);
		assertFalse(run(TerraformProgram.IRRIGATION, world, new Dice(1)));
		assertEquals(Kind.GRASS_BLOCK, world.kind(0, 60, 0));
	}
}
