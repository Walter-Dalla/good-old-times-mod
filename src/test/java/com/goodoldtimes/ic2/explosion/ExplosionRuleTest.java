package com.goodoldtimes.ic2.explosion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Random;

import com.goodoldtimes.ic2.explosion.ExplosionFakes.CountingRandom;
import com.goodoldtimes.ic2.explosion.ExplosionFakes.FakeWorld;
import com.goodoldtimes.ic2.explosion.ExplosionRule.Destroyed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The rays of the IC2 explosion in a fake world; expected numbers stepped in jshell. */
class ExplosionRuleTest {
	private static final double CX = 100.5;
	private static final double CY = 64.5;
	private static final double CZ = 100.5;

	private static List<Destroyed> boom(FakeWorld world, float power) {
		return ExplosionRule.explode(world, new Random(1), CX, CY, CZ, power).destroyed();
	}

	@ParameterizedTest
	@CsvSource({"3, 24", "5.5, 44", "15, 118", "35, 275", "45, 354"})
	void steps(float power, int steps) {
		assertEquals(steps, ExplosionRule.steps(power));
	}

	@ParameterizedTest
	@CsvSource({"0", "-1"})
	void noPowerDoesNothing(float power) {
		FakeWorld world = new FakeWorld().block(101, 64, 100, 0);
		assertEquals(List.of(), boom(world, power));
		assertEquals(0, world.reads);
	}

	@Test
	void everyRayWalksTheAirUntilItsPowerRunsOut() {
		FakeWorld world = new FakeWorld();
		assertEquals(List.of(), boom(world, 3.0F));
		assertEquals(8064, world.reads);
	}

	@Test
	void blockBesideTheCentreIsDestroyed() {
		FakeWorld world = new FakeWorld().block(101, 64, 100, 6);
		assertEquals(List.of(new Destroyed(101, 64, 100, true)), boom(world, 5.5F));
		assertEquals(45108, world.reads);
	}

	@Test
	void unbreakableBlockIsSkippedAndDoesNotStopTheRay() {
		FakeWorld world = new FakeWorld().block(101, 64, 100, 3_600_000).block(103, 64, 100, 6);
		assertEquals(List.of(new Destroyed(103, 64, 100, true)), boom(world, 5.5F));
		assertEquals(46284, world.reads);
	}

	@Test
	void whitelistedUnbreakableBlockStopsTheRay() {
		FakeWorld world = new FakeWorld().block(101, 64, 100, 3_600_000).block(103, 64, 100, 6)
				.whitelist(101, 64, 100);
		assertEquals(List.of(), boom(world, 5.5F));
		assertEquals(44204, world.reads);
	}

	@Test
	void strongBlockThrowsFiveSecondaryRaysPerHit() {
		FakeWorld world = new FakeWorld().block(101, 64, 100, 30);
		CountingRandom random = new CountingRandom(1);
		List<Destroyed> destroyed = ExplosionRule.explode(world, random, CX, CY, CZ, 15.0F).destroyed();
		assertEquals(List.of(new Destroyed(101, 64, 100, false)), destroyed);
		assertEquals(16100, random.doubles);
		assertEquals(837528, world.reads);
	}

	@Test
	void raysStopAtTheHighestLayer() {
		FakeWorld world = new FakeWorld().block(100, 319, 100, 0);
		List<Destroyed> destroyed = ExplosionRule.explode(world, new Random(1), 100.5, 317.5, 100.5, 5.0F).destroyed();
		assertEquals(List.of(new Destroyed(100, 319, 100, true)), destroyed);
		assertEquals(319, world.maxReadY);
	}

	@Test
	void raysStopAtTheLowestLayer() {
		FakeWorld world = new FakeWorld().block(100, -64, 100, 0);
		List<Destroyed> destroyed = ExplosionRule.explode(world, new Random(1), 100.5, -62.5, 100.5, 5.0F).destroyed();
		assertEquals(List.of(new Destroyed(100, -64, 100, true)), destroyed);
		assertEquals(-64, world.minReadY);
	}

	@Test
	void belowZeroTheRayReadsTheLayerItIsIn() {
		// centre at y -0.5 is in layer -1 (floor). Power 2 breaks a resistance-0 block (absorption 1.7)
		// only on the first step; the cast toward zero would read layer 0 first (air, 0.5) and stop short
		FakeWorld world = new FakeWorld().block(100, -1, 100, 0);
		List<Destroyed> destroyed = ExplosionRule.explode(world, new Random(1), 100.5, -0.5, 100.5, 2.0F).destroyed();
		assertEquals(List.of(new Destroyed(100, -1, 100, true)), destroyed);
	}

	@Test
	void unloadedPositionEndsTheRay() {
		FakeWorld world = new FakeWorld().block(101, 64, 100, 6).unload(101, 100);
		assertEquals(List.of(), boom(world, 5.5F));
	}
}
