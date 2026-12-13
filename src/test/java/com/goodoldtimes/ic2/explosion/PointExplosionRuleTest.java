package com.goodoldtimes.ic2.explosion;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.goodoldtimes.ic2.explosion.ExplosionFakes.FakeWorld;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The dynamite box explosion; expected numbers stepped in jshell. */
class PointExplosionRuleTest {
	private static final float SIZE = 1.0F;
	private static final float FACTOR = 0.8F;

	@Test
	void destroysTheWeakBlocksOfTheBox() {
		FakeWorld world = new FakeWorld()
				.block(9, 63, 9, 10)
				.block(10, 64, 11, 10.5)
				.block(11, 65, 11, 0)
				.block(9, 64, 10, 6000)
				.block(12, 64, 10, 0);
		List<int[]> destroyed = PointExplosionRule.destroyed(world, 10, 64, 10, SIZE, 1);
		assertEquals(2, destroyed.size());
		assertArrayEquals(new int[] {9, 63, 9}, destroyed.get(0));
		assertArrayEquals(new int[] {11, 65, 11}, destroyed.get(1));
	}

	@Test
	void negativeCentreIsLoweredByOne() {
		FakeWorld world = new FakeWorld().block(-5, 64, -7, 0).block(-2, 64, -4, 0);
		List<int[]> destroyed = PointExplosionRule.destroyed(world, -3, 64, -5, SIZE, 1);
		assertEquals(1, destroyed.size());
		assertArrayEquals(new int[] {-5, 64, -7}, destroyed.get(0));
	}

	@Test
	void unloadedPositionsAreLeftAlone() {
		FakeWorld world = new FakeWorld().block(9, 64, 9, 0).block(10, 64, 10, 0).unload(9, 9);
		List<int[]> destroyed = PointExplosionRule.destroyed(world, 10, 64, 10, SIZE, 1);
		assertEquals(1, destroyed.size());
		assertArrayEquals(new int[] {10, 64, 10}, destroyed.get(0));
	}

	@ParameterizedTest
	@CsvSource({"3, 3", "0, 0", "-1, -2", "-10, -11"})
	void centre(int raw, int expected) {
		assertEquals(expected, PointExplosionRule.centre(raw));
	}

	@ParameterizedTest
	@CsvSource({"0.25, 1.0, 9, 0.75", "0.5, 0.5, 2, 0.25", "0.0, 1.0, 13, 1.0", "1.0, 1.0, 0, 0.0", "1.5, 1.0, 0, 0.0"})
	void damageAndPush(double distanceOverSize, double exposure, int damage, double push) {
		assertEquals(damage, PointExplosionRule.damage(distanceOverSize, exposure, SIZE, FACTOR));
		assertEquals(push, PointExplosionRule.push(distanceOverSize, exposure), 1e-12);
	}

	@Test
	void entityRadiusIsTwiceTheSize() {
		assertEquals(2.0F, PointExplosionRule.entityRadius(SIZE));
	}
}
