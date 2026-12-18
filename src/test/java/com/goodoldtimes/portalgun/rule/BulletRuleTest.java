package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.portalgun.rule.BulletRule.BlockHit;
import com.goodoldtimes.portalgun.rule.BulletRule.BlockKind;
import com.goodoldtimes.portalgun.rule.BulletRule.EntityHit;
import com.goodoldtimes.portalgun.rule.BulletRule.Kind;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

/** A turret's bullet. Places and speeds were stepped in jshell from the original statements. */
class BulletRuleTest {
	@Test
	void theConstants() {
		assertEquals(1.0F / 16.0F, BulletRule.WIDTH);
		assertEquals(1.0F / 32.0F, BulletRule.HEIGHT);
		assertEquals(2, BulletRule.DAMAGE);
		assertEquals(7, BulletRule.LIFE);
		assertEquals(60, BulletRule.FRIENDLY_FIRE_TICKS);
		assertEquals(5, BulletRule.HIT_CHANCE);
		assertEquals(4, BulletRule.PASS_CHANCE);
		assertEquals(1.3F, BulletRule.ENTITY_RICOCHET_PITCH);
	}

	@Test
	void fourBarrelsSitBesideTheBody() {
		double up = 1.0400000190734864;
		double down = 0.9200000190734863;
		assertPoint(new Point(0.23, up, 0), BulletRule.barrel(0F, 1));
		assertPoint(new Point(0.23, down, 0), BulletRule.barrel(0F, 2));
		assertPoint(new Point(-0.23, up, 0), BulletRule.barrel(0F, 3));
		assertPoint(new Point(-0.23, down, 0), BulletRule.barrel(0F, 4));
		assertPoint(new Point(0, up, 0.23), BulletRule.barrel(90F, 1));
		assertPoint(new Point(0, down, 0.23), BulletRule.barrel(90F, 2));
		assertPoint(new Point(0, up, -0.23), BulletRule.barrel(90F, 3));
		assertPoint(new Point(0, down, -0.23), BulletRule.barrel(90F, 4));
	}

	@Test
	void aBulletIsBornAheadOfItsBarrelWhereTheHeadLooks() {
		assertPoint(new Point(0.23, 1.0400000190734864, 0.75), BulletRule.start(0F, 0F, 0F, 1));
		assertPoint(new Point(-0.6103446632623672, 0.7835449627041817, 0.5824346873164177), BulletRule.start(90F, 60F, 20F, 1));
		assertPoint(new Point(-0.6103446632623672, 0.6635449627041816, 0.12243468731641768), BulletRule.start(90F, 60F, 20F, 4));
	}

	@Test
	void withNoSpreadItFliesWhereTheHeadLooks() {
		assertPoint(new Point(0, 0, 3.999000072479248), BulletRule.direction(0F, 0F, 0, 0, 0));
		assertPoint(new Point(-3.999000072479248, 0, 0), BulletRule.direction(90F, 0F, 0, 0, 0));
		assertPoint(new Point(-3.2543578034980385, -1.367418385344692, 1.879181786830074), BulletRule.direction(60F, 20F, 0, 0, 0));
	}

	@Test
	void theSpreadMovesEachAxis() {
		assertPoint(new Point(0.08397899821483341, -0.04198949910741671, 4.166958068908915), BulletRule.direction(0F, 0F, 1.0, -0.5, 2.0));
	}

	@Test
	void thePairsAlternate() {
		assertEquals(List.of(1, 3), BulletRule.pair(0));
		assertEquals(List.of(2, 4), BulletRule.pair(1));
		assertEquals(List.of(1, 3), BulletRule.pair(2));
	}

	@Test
	void goneAfterSevenTicks() {
		assertFalse(BulletRule.expired(0));
		assertFalse(BulletRule.expired(7));
		assertTrue(BulletRule.expired(8));
	}

	@Test
	void oneHitInFiveHurts() {
		for (int pass = 0; pass < BulletRule.PASS_CHANCE; pass++) {
			assertEquals(EntityHit.HURT, BulletRule.onEntity(Kind.LIVING, 0, pass));
			assertEquals(EntityHit.HURT, BulletRule.onEntity(Kind.PLAYER, 0, pass));
			for (int roll = 1; roll < BulletRule.HIT_CHANCE; roll++) {
				assertEquals(EntityHit.MISS, BulletRule.onEntity(Kind.LIVING, roll, pass));
				assertEquals(pass == 0 ? EntityHit.WHIZZ : EntityHit.MISS, BulletRule.onEntity(Kind.PLAYER, roll, pass));
			}
		}
		assertTrue(EntityHit.HURT.ends());
		assertTrue(EntityHit.MISS.ends());
		assertTrue(EntityHit.WHIZZ.ends());
	}

	@Test
	void turretIsNeverHurt() {
		assertAlways(EntityHit.FRIENDLY, Kind.TURRET);
		assertTrue(EntityHit.FRIENDLY.ends());
	}

	@Test
	void cubeAndRadioTurnTheBulletAway() {
		assertAlways(EntityHit.RICOCHET, Kind.HARD);
		assertTrue(EntityHit.RICOCHET.ends());
	}

	@Test
	void pedestalAndBoatDoNotStopIt() {
		assertAlways(EntityHit.PASS, Kind.OTHER);
		assertFalse(EntityHit.PASS.ends());
	}

	@Test
	void ironBarsLetTheBulletThrough() {
		assertEquals(BlockHit.PASS, BulletRule.onBlock(BlockKind.IRON_BARS));
		assertFalse(BlockHit.PASS.ends());
		assertPoint(new Point(5.4, 64.3, 2.1), BulletRule.pastBars(new Point(5.0, 64.5, 2.0), new Point(4.0, -2.0, 1.0)));
	}

	@Test
	void everyOtherBlockEndsIt() {
		assertEquals(BlockHit.GLASS, BulletRule.onBlock(BlockKind.GLASS));
		assertEquals(BlockHit.SILENT, BulletRule.onBlock(BlockKind.FIELD));
		assertEquals(BlockHit.RICOCHET, BulletRule.onBlock(BlockKind.OTHER));
		assertTrue(BlockHit.GLASS.ends());
		assertTrue(BlockHit.SILENT.ends());
		assertTrue(BlockHit.RICOCHET.ends());
	}

	@Test
	void waterAndLavaEndIt() {
		assertTrue(BulletRule.endsIn(true, false));
		assertTrue(BulletRule.endsIn(false, true));
		assertFalse(BulletRule.endsIn(false, false));
	}

	private static void assertAlways(EntityHit expected, Kind kind) {
		for (int hurt = 0; hurt < BulletRule.HIT_CHANCE; hurt++) {
			for (int pass = 0; pass < BulletRule.PASS_CHANCE; pass++) {
				assertEquals(expected, BulletRule.onEntity(kind, hurt, pass));
			}
		}
	}

	private static void assertPoint(Point expected, Point actual) {
		assertEquals(expected.x(), actual.x(), 1.0E-7, "x");
		assertEquals(expected.y(), actual.y(), 1.0E-7, "y");
		assertEquals(expected.z(), actual.z(), 1.0E-7, "z");
	}
}
