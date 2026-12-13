package com.goodoldtimes.ic2.explosion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Worst case of the big explosions: a world of air only, where every ray runs until its power is
 * spent. Counts the primary rays and the block reads, and prints the wall time of the pure rule.
 */
class ExplosionCostTest {
	private static final int CX = 100;
	private static final int CY = 64;
	private static final int CZ = 100;

	/** Air everywhere; counts every read and the reads of the centre block (one per primary ray). */
	private static final class AirWorld implements ExplosionWorld {
		long reads;
		long centreReads;

		@Override
		public double resistance(int x, int y, int z) {
			reads++;
			if (x == CX && y == CY && z == CZ) {
				centreReads++;
			}
			return -1.0;
		}

		@Override
		public boolean whitelisted(int x, int y, int z) {
			return false;
		}

		@Override
		public boolean loaded(int x, int y, int z) {
			return true;
		}

		@Override
		public int minY() {
			return -64;
		}

		@Override
		public int maxY() {
			return 319;
		}
	}

	@ParameterizedTest
	@CsvSource({"35, 275, 151250, 70", "45, 354, 250632, 90"})
	void airOnlyWorstCase(float power, int steps, long rays, long stepsPerRay) {
		AirWorld world = new AirWorld();
		long start = System.nanoTime();
		ExplosionRule.Result result = ExplosionRule.explode(world, new Random(1), CX + 0.5, CY + 0.5, CZ + 0.5, power);
		long firstMillis = (System.nanoTime() - start) / 1_000_000;

		assertEquals(steps, ExplosionRule.steps(power));
		assertEquals(rays, world.centreReads);
		// Each ray passes stepsPerRay air blocks, then reads one more whose 0.5 it can no longer pay.
		assertEquals(rays * (stepsPerRay + 1), world.reads);
		assertEquals(List.of(), result.destroyed());

		AirWorld again = new AirWorld();
		start = System.nanoTime();
		ExplosionRule.explode(again, new Random(1), CX + 0.5, CY + 0.5, CZ + 0.5, power);
		long secondMillis = (System.nanoTime() - start) / 1_000_000;
		System.out.printf("explosion cost: power %s, steps %d, rays %d, reads %d (passed %d), %d ms cold, %d ms warm%n",
				power, steps, world.centreReads, world.reads, world.reads - rays, firstMillis, secondMillis);
	}
}
