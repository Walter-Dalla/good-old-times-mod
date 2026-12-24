package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.portalgun.rule.TurretRule.Angles;
import com.goodoldtimes.portalgun.rule.TurretRule.Beyond;
import com.goodoldtimes.portalgun.rule.TurretRule.Candidate;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;
import com.goodoldtimes.portalgun.rule.TurretRule.PortalChoice;
import com.goodoldtimes.portalgun.rule.TurretRule.Target;

/** A turret's targets, sight and turning. Angles were stepped in jshell from the original statements. */
class TurretRuleTest {
	private static final double NO_DIRECT = Double.POSITIVE_INFINITY;

	@Test
	void theConstants() {
		assertEquals(2, TurretRule.MODE);
		assertEquals(20.0, TurretRule.RANGE);
		assertEquals(5.0, TurretRule.NEAR);
		assertEquals(75.0, TurretRule.SERENADE_RANGE);
		assertEquals(10, TurretRule.SCAN_PERIOD);
		assertEquals(1, TurretRule.EXPLOSION_POWER);
		assertEquals(0, TurretRule.SEES_THROUGH_GLASS);
		assertTrue(TurretRule.SEES_THROUGH_PORTALS);
		assertTrue(TurretRule.DROPS);
		assertEquals(List.of("guard", "singing", "faulty"), List.of(Kind.values()).stream().map(Kind::serial).toList());
	}

	@Test
	void packModeNeverTargetsPlayersOrPets() {
		assertFalse(TurretRule.attacks(Target.PLAYER));
		assertFalse(TurretRule.attacks(Target.TAMED_PET));
		assertFalse(TurretRule.attacks(Target.NOT_LIVING));
		assertTrue(TurretRule.attacks(Target.OTHER_LIVING));
	}

	@Test
	void theConeEndsBetween53And55DegreesToTheSide() {
		for (int side : new int[] {1, -1}) {
			assertTrue(sees(0F, 0F, side * 53.0, 0.0));
			assertFalse(sees(0F, 0F, side * 55.0, 0.0));
			assertTrue(sees(90F, 0F, 90.0 + side * 53.0, 0.0));
			assertFalse(sees(90F, 0F, 90.0 + side * 55.0, 0.0));
		}
		assertFalse(sees(0F, 0F, 180.0, 0.0));
	}

	@Test
	void theConeIsAnAngleInSpace() {
		assertFalse(sees(0F, 0F, 0.0, 60.0), "straight ahead on the map, 60 degrees up");
		assertTrue(sees(0F, -20F, 0.0, 60.0), "the head already looks 20 degrees up");
		assertFalse(sees(0F, 0F, 45.0, 45.0), "45 degrees aside and 45 up is 60 degrees off");
	}

	@Test
	void aTargetStraightAheadIsSeen() {
		for (float yaw = 0F; yaw < 360F; yaw += 7F) {
			assertTrue(sees(yaw, 0F, yaw, 0.0), "yaw " + yaw);
		}
	}

	@Test
	void theNearestOfThreeInsideTheRange() {
		assertEquals(Optional.of(new Candidate(2, 4.0)),
				TurretRule.nearest(List.of(new Candidate(1, 9.0), new Candidate(2, 4.0), new Candidate(3, 12.0))));
		assertEquals(Optional.of(new Candidate(1, 4.0)), TurretRule.nearest(List.of(new Candidate(1, 4.0), new Candidate(2, 4.0))));
		assertEquals(Optional.of(new Candidate(1, 19.99)), TurretRule.nearest(List.of(new Candidate(1, 19.99), new Candidate(2, 20.0))));
		assertEquals(Optional.empty(), TurretRule.nearest(List.of(new Candidate(1, 20.0))));
	}

	@Test
	void aLaterPortalReplacesANearerChoice() {
		List<Beyond> near = List.of(seen(9.0), seen(5.0), seen(5.0), seen(7.0));
		assertEquals(Optional.of(new PortalChoice(0, 1)), TurretRule.throughPortals(List.of(near), NO_DIRECT), "the nearest, the first of two");
		assertEquals(Optional.of(new PortalChoice(1, 1)), TurretRule.throughPortals(List.of(near, List.of(seen(15.0), seen(12.0))), NO_DIRECT));
		// A later portal that shows nobody replaces nothing.
		assertEquals(Optional.of(new PortalChoice(0, 1)),
				TurretRule.throughPortals(List.of(near, List.of(), List.of(new Beyond(1.0, false))), NO_DIRECT));
		assertEquals(Optional.empty(), TurretRule.throughPortals(List.of(List.of(new Beyond(1.0, false))), NO_DIRECT));
		assertEquals(Optional.empty(), TurretRule.throughPortals(List.of(), NO_DIRECT));
	}

	@Test
	void theLastSeenLengthDecidesAgainstTheDirectTarget() {
		// The creature at 5 is chosen, and the one at 9, seen last, is compared.
		List<List<Beyond>> portals = List.of(List.of(seen(5.0), seen(9.0), new Beyond(1.0, false)));
		assertEquals(Optional.empty(), TurretRule.throughPortals(portals, 7.0));
		assertEquals(Optional.empty(), TurretRule.throughPortals(portals, 9.0));
		assertEquals(Optional.of(new PortalChoice(0, 0)), TurretRule.throughPortals(portals, 9.5));
		// Chosen in the last portal at 12, compared by its last at 14.
		portals = List.of(List.of(seen(5.0)), List.of(seen(12.0), seen(14.0)));
		assertEquals(Optional.empty(), TurretRule.throughPortals(portals, 13.0));
		assertEquals(Optional.of(new PortalChoice(1, 0)), TurretRule.throughPortals(portals, 14.5));
	}

	@Test
	void theHeadTurnsTenDegreesATick() {
		Angles target = TurretRule.towards(-5.0, -0.5, 5.0);
		float[] yaws = {10F, 20F, 30F, 40F, 44.9F, 44.9F};
		Angles head = new Angles(0F, 0F);
		for (float yaw : yaws) {
			head = TurretRule.aim(head.yaw(), head.pitch(), target.yaw(), target.pitch(), 0F);
			assertEquals(yaw, head.yaw(), 1.0E-4F);
			assertEquals(3.044691F, head.pitch(), 1.0E-4F);
		}
	}

	@Test
	void theHeadIsHeldFortyDegreesFromTheBody() {
		assertEquals(40F, TurretRule.aim(80F, 0F, 40F, 0F, 0F).yaw());
		assertEquals(-40F, TurretRule.aim(-80F, 0F, -40F, 0F, 0F).yaw());
		// A target at 90 degrees: back to the limit, then ten more, every tick.
		float yaw = 40F;
		for (int tick = 0; tick < 5; tick++) {
			yaw = TurretRule.aim(yaw, 0F, 90F, 0F, 0F).yaw();
			assertEquals(50F, yaw);
		}
	}

	@Test
	void theHeadTurnsTheShortWayAcrossTheSeam() {
		Angles target = TurretRule.towards(-1.0, 0.0, 5.0);
		float yaw = 350F;
		for (float expected : new float[] {360F, 370F, 371.20993F}) {
			Angles head = TurretRule.aim(yaw, 0F, target.yaw(), target.pitch(), 350F);
			yaw = head.yaw();
			assertEquals(expected, yaw, 1.0E-4F);
			assertEquals(-1F, head.pitch(), 1.0E-4F);
		}
	}

	@Test
	void theGuardItemPlacesASingingTurretOneTimeInEleven() {
		int rolls = TurretRule.DIFFERENT_CHANCE + 1;
		assertEquals(11, rolls);
		assertEquals(1, IntStream.range(0, rolls).filter(roll -> TurretRule.placesSinging(Kind.GUARD, roll)).count());
		assertEquals(11, IntStream.range(0, rolls).filter(roll -> TurretRule.placesSinging(Kind.SINGING, roll)).count());
		assertEquals(0, IntStream.range(0, rolls).filter(roll -> TurretRule.placesSinging(Kind.FAULTY, roll)).count());
	}

	@Test
	void aTurretIsPlacedInStepsOf45AndASingingOneTurnedAround() {
		float[][] yaws = {
				{0F, 0F, 180F}, {22.5F, 0F, 180F}, {22.6F, 45F, 225F}, {-22.5F, 0F, 180F}, {-22.6F, 315F, 135F}, {100F, 90F, 270F},
				{359F, 0F, 180F}, {-359F, 0F, 180F}, {-350F, 0F, 180F}, {725F, 0F, 180F}, {-1000F, 90F, 270F}, {170F, 180F, 0F}};
		for (float[] row : yaws) {
			assertEquals(row[1], TurretRule.placementYaw(row[0], Kind.GUARD), "guard, player at " + row[0]);
			assertEquals(row[1], TurretRule.placementYaw(row[0], Kind.FAULTY), "faulty, player at " + row[0]);
			assertEquals(row[2], TurretRule.placementYaw(row[0], Kind.SINGING), "singing, player at " + row[0]);
		}
	}

	private static Beyond seen(double length) {
		return new Beyond(length, true);
	}

	/** Whether a turret sees a point ten blocks away at {@code yaw} and {@code up} degrees above its eye. */
	private static boolean sees(float bodyYaw, float pitch, double yaw, double up) {
		double flat = 10.0 * Math.cos(Math.toRadians(up));
		return TurretRule.inCone(bodyYaw, pitch, -flat * Math.sin(Math.toRadians(yaw)), 10.0 * Math.sin(Math.toRadians(up)),
				flat * Math.cos(Math.toRadians(yaw)));
	}
}
