package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Start;
import org.junit.jupiter.api.Test;

/**
 * The projectile's numbers. Every expected value was stepped in jshell from the original statements,
 * with the 1.2.5 sine table and its float arithmetic; the eyes are at (10.5, 65.62, 20.5).
 */
class ProjectileRuleTest {
	private static final double EYE_X = 10.5;
	private static final double EYE_Y = 65.62;
	private static final double EYE_Z = 20.5;

	@Test
	void theConstants() {
		assertEquals(0.5, ProjectileRule.SIZE);
		assertEquals(5.0F, ProjectileRule.SPEED);
		assertEquals(5, ProjectileRule.STEPS);
		assertFalse(GunRule.SHOOT_THROUGH_GLASS);
	}

	@Test
	void lookingSouthLevel() {
		Start start = ProjectileRule.start(EYE_X, EYE_Y, EYE_Z, 0F, 0F);
		assertPoint(new Point(10.340000003576279, 65.50999999850988, 20.5), start.position());
		assertPoint(new Point(-0.0, -0.0, 1.0), start.direction());
		assertPoint(new Point(-0.0, -0.0, 5.0), start.velocity());
		assertPoint(new Point(-0.0, -0.0, 1.0), start.step());
	}

	@Test
	void lookingWestLevel() {
		Start start = ProjectileRule.start(EYE_X, EYE_Y, EYE_Z, 90F, 0F);
		assertPoint(new Point(10.5, 65.50999999850988, 20.34000000357628), start.position());
		assertPoint(new Point(-1.0, -0.0, 1.2246468525851679E-16), start.direction());
	}

	@Test
	void lookingSouthUp45() {
		Start start = ProjectileRule.start(EYE_X, EYE_Y, EYE_Z, 0F, -45F);
		assertPoint(new Point(10.340000003576279, 65.50999999850988, 20.5), start.position());
		assertPoint(new Point(-0.0, 0.7071406567745236, 0.7070728830455523), start.direction());
		assertPoint(new Point(-0.0, 3.535703283872618, 3.5353644152277615), start.velocity());
	}

	@Test
	void lookingWestUp45() {
		Start start = ProjectileRule.start(EYE_X, EYE_Y, EYE_Z, 90F, -45F);
		assertPoint(new Point(10.5, 65.50999999850988, 20.34000000357628), start.position());
		assertPoint(new Point(-0.7070728830455523, 0.7071406567745236, 8.659145740582006E-17), start.direction());
	}

	@Test
	void theRotationFollowsTheVelocity() {
		assertEquals(-0.0F, ProjectileRule.yaw(-0.0, 5.0));
		assertEquals(-90.0F, ProjectileRule.yaw(-5.0, 6.123234262925839E-16));
		assertEquals(-0.0F, ProjectileRule.pitch(-0.0, -0.0, 5.0));
		assertEquals(45.002747F, ProjectileRule.pitch(-0.0, 3.535703283872618, 3.5353644152277615));
	}

	@Test
	void ironBarsLeaveItAQuarterStepPastTheHit() {
		assertPoint(new Point(2.075, 64.4, 3.2), ProjectileRule.afterPassThrough(new Point(2.0, 64.5, 3.0), new Point(0.3, -0.4, 0.8)));
	}

	private static void assertPoint(Point expected, Point actual) {
		assertEquals(expected.x(), actual.x(), "x");
		assertEquals(expected.y(), actual.y(), "y");
		assertEquals(expected.z(), actual.z(), "z");
	}
}
