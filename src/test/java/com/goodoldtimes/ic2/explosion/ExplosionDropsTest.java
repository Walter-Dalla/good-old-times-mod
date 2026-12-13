package com.goodoldtimes.ic2.explosion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.goodoldtimes.ic2.explosion.ExplosionFakes.FakeWorld;
import com.goodoldtimes.ic2.explosion.ExplosionRule.Drop;
import com.goodoldtimes.ic2.explosion.ExplosionRule.Hit;
import com.goodoldtimes.ic2.explosion.ExplosionRule.Stack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** What an IC2 explosion drops and whom it hurts; expected numbers stepped in jshell. */
class ExplosionDropsTest {
	private static final double EPS = 1e-12;

	@ParameterizedTest
	@CsvSource({
		", 8.0, true", ", 8.01, false", ", 2.0, true",
		"true, 9.0, false", "true, 8.0, true", "false, 2.0, false", "false, 20.0, false"})
	void mayDropFlag(Boolean previous, double power, boolean expected) {
		assertEquals(expected, ExplosionRule.mayDrop(previous, power));
	}

	@Test
	void hundredThirtyEqualDropsInOneColumnPairMakeThreeStacks() {
		List<Drop<String>> drops = new ArrayList<>();
		for (int i = 0; i < 130; i++) {
			drops.add(new Drop<>(4 + i % 2, 10 + i % 3, 6 + i % 2, "cobblestone", 1));
		}
		List<Stack<String>> stacks = ExplosionRule.mergeDrops(drops, new Random(1));
		assertEquals(List.of(64, 64, 2), stacks.stream().map(Stack::count).toList());
		for (Stack<String> stack : stacks) {
			assertEquals("cobblestone", stack.item());
			assertEquals(12.5, stack.y());
			assertTrue(stack.x() >= 4.0 && stack.x() < 6.0, "x " + stack.x());
			assertTrue(stack.z() >= 6.0 && stack.z() < 8.0, "z " + stack.z());
		}
	}

	@Test
	void dropsMergePerItemAndColumnPairWithJavaDivision() {
		List<Drop<String>> drops = List.of(
				new Drop<>(-1, 5, 0, "dirt", 2),
				new Drop<>(1, 7, 1, "dirt", 3),
				new Drop<>(1, 3, 1, "sand", 1),
				new Drop<>(-2, 9, 0, "dirt", 4));
		List<Stack<String>> stacks = ExplosionRule.mergeDrops(drops, new Random(1));
		assertEquals(3, stacks.size());
		assertEquals("dirt", stacks.get(0).item());
		assertEquals(5, stacks.get(0).count());
		assertEquals(7.5, stacks.get(0).y());
		assertEquals("sand", stacks.get(1).item());
		assertEquals(1, stacks.get(1).count());
		assertEquals(3.5, stacks.get(1).y());
		assertEquals("dirt", stacks.get(2).item());
		assertEquals(4, stacks.get(2).count());
		assertEquals(9.5, stacks.get(2).y());
		assertTrue(stacks.get(2).x() >= -2.0 && stacks.get(2).x() < 0.0, "x " + stacks.get(2).x());
	}

	@Test
	void dropChanceUsesTheDropRate() {
		Random half = new Random() {
			@Override
			public float nextFloat() {
				return 0.5F;
			}
		};
		assertTrue(ExplosionRule.dropsItems(half, 0.5F));
		assertFalse(ExplosionRule.dropsItems(half, 0.49F));
	}

	@Test
	void damageAndKnockbackAtPower35AndDistance10() {
		assertEquals(2.394120550556175, ExplosionRule.knockback(35, 10), EPS);
		assertEquals(51, ExplosionRule.damage(35, 10));
	}

	@Test
	void hurtingRaysHitEachCandidateOnceInHitOrder() {
		List<double[]> living = List.of(
				new double[] {103.5, 64.5, 100.5},
				new double[] {107.5, 64.5, 100.5},
				new double[] {100.5, 64.5, 100.5},
				new double[] {140.5, 64.5, 100.5});
		List<Hit> hits = ExplosionRule.explode(new FakeWorld(), new Random(1), 100.5, 64.5, 100.5, 5.5F, living).hits();
		assertEquals(3, hits.size());
		assertHit(hits.get(0), 0, 5, 0.8068716865635627);
		assertHit(hits.get(1), 2, 68, 0.0);
		assertHit(hits.get(2), 1, 1, 0.34823328408116905);
	}

	@Test
	void sixArgumentExplosionHurtsNobody() {
		assertEquals(List.of(), ExplosionRule.explode(new FakeWorld(), new Random(1), 100.5, 64.5, 100.5, 5.5F).hits());
	}

	private static void assertHit(Hit hit, int index, int damage, double pushX) {
		assertEquals(index, hit.index());
		assertEquals(damage, hit.damage());
		assertEquals(pushX, hit.pushX(), EPS);
		assertEquals(0.0, hit.pushY(), EPS);
		assertEquals(0.0, hit.pushZ(), EPS);
	}
}
