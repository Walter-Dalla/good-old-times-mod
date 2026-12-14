package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.SparkRule.Contact;
import com.goodoldtimes.portalgun.rule.SparkRule.Spark;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import org.junit.jupiter.api.Test;

/** The sparks; every expected number was stepped in jshell from the original statements. */
class SparkRuleTest {
	private static final DoubleSupplier NEVER = () -> {
		throw new AssertionError("no random expected");
	};

	private static DoubleSupplier sequence(double... values) {
		int[] next = {0};
		return () -> values[next[0]++];
	}

	private static Spark sample() {
		return SparkRule.spawn(sequence(0.9, 0.1, 0.3, 0.2, 0.5, 0.75, 0.6, 0.4));
	}

	private static Spark withLifetime(double random) {
		return SparkRule.spawn(sequence(0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.0, random));
	}

	@Test
	void theConstants() {
		assertEquals(35, SparkRule.COUNT);
		assertEquals(4, SparkRule.SPRITES);
		assertEquals(1.2F, SparkRule.SIZE_FACTOR);
	}

	@Test
	void theSpawn() {
		Spark spark = sample();
		assertEquals(0.08000000000000002, spark.vx());
		assertEquals(0.175, spark.vy());
		assertEquals(-0.025, spark.vz());
		assertEquals(2, spark.sprite());
		assertEquals(23, spark.lifetime());
		assertTrue(spark.alive());
	}

	@Test
	void theLifetimeGoesFrom12To60() {
		assertEquals(60, withLifetime(0.0).lifetime());
		assertEquals(12, withLifetime(0.9999999).lifetime());
	}

	@Test
	void threeTicksOfFreeFlight() {
		Spark spark = sample();
		List<double[]> moves = new ArrayList<>();
		SparkRule.Motion record = s -> {
			moves.add(new double[] {s.vx(), s.vy(), s.vz()});
			return Contact.FREE;
		};
		SparkRule.tick(spark, record, NEVER);
		assertEquals(0.08000000000000002, moves.get(0)[0]);
		assertEquals(0.1150000013411045, moves.get(0)[1]);
		assertEquals(-0.025, moves.get(0)[2]);
		assertEquals(0.07840000152587892, spark.vx());
		assertEquals(0.11270000350773336, spark.vy());
		assertEquals(-0.02450000047683716, spark.vz());
		SparkRule.tick(spark, record, NEVER);
		assertEquals(0.05270000484883787, moves.get(1)[1]);
		assertEquals(0.0768320029907227, spark.vx());
		assertEquals(0.05164600575703394, spark.vy());
		assertEquals(-0.02401000093460084, spark.vz());
		SparkRule.tick(spark, record, NEVER);
		assertEquals(-0.008353992901861555, moves.get(2)[1]);
		assertEquals(0.0752953643963624, spark.vx());
		assertEquals(-0.008186913203164094, spark.vy());
		assertEquals(-0.02352980137386325, spark.vz());
		assertEquals(20, spark.lifetime());
		assertTrue(spark.alive());
	}

	@Test
	void itDiesOnTheTickAfterItsLifetimeReachesZero() {
		Spark spark = withLifetime(0.4);
		assertEquals(23, spark.lifetime());
		int ticks = 0;
		while (spark.alive()) {
			SparkRule.tick(spark, s -> Contact.FREE, NEVER);
			ticks++;
		}
		assertEquals(24, ticks);
	}

	@Test
	void onTheGroundItSlowsAndMayDie() {
		Spark survivor = sample();
		survivor.setVelocity(0.08, 0.0, -0.01);
		SparkRule.tick(survivor, s -> new Contact(true, false), sequence(0.7));
		assertTrue(survivor.alive());
		assertEquals(0.054880000133514385, survivor.vx());
		assertEquals(-0.006860000016689298, survivor.vz());

		Spark unlucky = sample();
		SparkRule.tick(unlucky, s -> new Contact(true, false), sequence(0.3));
		assertFalse(unlucky.alive());
	}

	@Test
	void insideABlockItDies() {
		Spark spark = sample();
		SparkRule.tick(spark, s -> new Contact(false, true), NEVER);
		assertFalse(spark.alive());
	}

	@Test
	void aDeadSparkStaysStill() {
		Spark spark = sample();
		SparkRule.tick(spark, s -> new Contact(false, true), NEVER);
		double vy = spark.vy();
		SparkRule.tick(spark, s -> {
			throw new AssertionError("a dead spark does not move");
		}, NEVER);
		assertEquals(vy, spark.vy());
	}

	@Test
	void theBrightness() {
		assertEquals(0.25F, SparkRule.brightness(0.25F, 0, 20));
		assertEquals(0.296875F, SparkRule.brightness(0.25F, 10, 20));
		assertEquals(1.0F, SparkRule.brightness(0.25F, 20, 20));
		assertEquals(0.6582031F, SparkRule.brightness(0.5F, 15, 20));
	}
}
