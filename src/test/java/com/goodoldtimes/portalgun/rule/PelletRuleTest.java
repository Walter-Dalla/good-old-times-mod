package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.portalgun.rule.PelletRule.Catch;
import com.goodoldtimes.portalgun.rule.PelletRule.Fade;
import com.goodoldtimes.portalgun.rule.PelletRule.Launcher;
import com.goodoldtimes.portalgun.rule.PelletRule.LauncherStep;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

/**
 * The energy pellet. The launcher's timelines and the speeds after a cube were stepped in jshell from
 * the original statements.
 */
class PelletRuleTest {
	private static final double S = 0.2751;

	@Test
	void theConstants() {
		assertEquals(0.2751, PelletRule.SPEED);
		assertEquals(0.4, PelletRule.SIZE);
		assertEquals(0.001, PelletRule.START_GAP);
		assertEquals(2, PelletRule.HUM_PERIOD);
		assertEquals(1, PelletRule.KILL_MODE);
		assertEquals(20, PelletRule.KILL_DAMAGE);
		assertTrue(PelletRule.CAN_BE_RELEASED);
	}

	@Test
	void pelletDiesAfterTenBouncesOrThreeHundredBlocks() {
		assertFalse(PelletRule.fades(9, 299.99, 1199));
		assertTrue(PelletRule.fades(10, 0.0, 0));
		assertTrue(PelletRule.fades(0, 300.0, 0));
		assertTrue(PelletRule.fades(0, 0.0, 1200));
		Fade fade = Fade.NONE;
		for (int tick = 1; tick <= 15; tick++) {
			assertFalse(fade.ended(), "before tick " + tick);
			fade = fade.step(true);
		}
		assertTrue(fade.ended());
	}

	@Test
	void aPelletThatDoesNotFadeKeepsItsCounter() {
		assertEquals(Fade.NONE, Fade.NONE.step(false));
		assertEquals(new Fade(false, 3), new Fade(false, 3).step(false));
	}

	@Test
	void pelletInABeamEndsFiveTicksAfterLeavingIt() {
		Fade fade = Fade.NONE;
		for (int tick = 0; tick < 100; tick++) {
			fade = fade.step(false);
			assertFalse(fade.ended(), "in the beam, tick " + tick);
			fade = fade.crossedByBeam();
		}
		int ticks = 0;
		while (!fade.ended()) {
			fade = fade.step(false);
			ticks++;
		}
		assertEquals(5, ticks);
	}

	@Test
	void pelletInWaterEndsAtOnce() {
		assertTrue(PelletRule.endsAtOnce(true, false));
		assertTrue(PelletRule.endsAtOnce(false, true));
		assertFalse(PelletRule.endsAtOnce(false, false));
	}

	@Test
	void theAxisOfTheFaceHitFlips() {
		for (int face = 0; face < 2; face++) {
			assertPoint(new Point(0.1, -0.2, 0.3), PelletRule.bounce(0.1, 0.2, 0.3, face));
		}
		for (int face = 2; face < 4; face++) {
			assertPoint(new Point(0.1, 0.2, -0.3), PelletRule.bounce(0.1, 0.2, 0.3, face));
		}
		for (int face = 4; face < 6; face++) {
			assertPoint(new Point(-0.1, 0.2, 0.3), PelletRule.bounce(0.1, 0.2, 0.3, face));
		}
	}

	@Test
	void bornJustOutsideTheFaceAndFlyingAwayFromIt() {
		assertPoint(new Point(10.5, 63.999, 20.5), PelletRule.start(0, 10, 64, 20));
		assertPoint(new Point(10.5, 65.001, 20.5), PelletRule.start(1, 10, 64, 20));
		assertPoint(new Point(10.5, 64.5, 19.999), PelletRule.start(2, 10, 64, 20));
		assertPoint(new Point(10.5, 64.5, 21.001), PelletRule.start(3, 10, 64, 20));
		assertPoint(new Point(9.999, 64.5, 20.5), PelletRule.start(4, 10, 64, 20));
		assertPoint(new Point(11.001, 64.5, 20.5), PelletRule.start(5, 10, 64, 20));
		assertPoint(new Point(0, -S, 0), PelletRule.velocity(0));
		assertPoint(new Point(0, S, 0), PelletRule.velocity(1));
		assertPoint(new Point(0, 0, -S), PelletRule.velocity(2));
		assertPoint(new Point(0, 0, S), PelletRule.velocity(3));
		assertPoint(new Point(-S, 0, 0), PelletRule.velocity(4));
		assertPoint(new Point(S, 0, 0), PelletRule.velocity(5));
	}

	@Test
	void catcherTakesAPelletThatMovesIntoItsFace() {
		for (int facing = 0; facing < 6; facing++) {
			Point away = PelletRule.velocity(facing);
			assertEquals(S, PelletRule.speedIntoFace(facing, -away.x(), -away.y(), -away.z()), "facing " + facing);
			assertEquals(-S, PelletRule.speedIntoFace(facing, away.x(), away.y(), away.z()), "facing " + facing);
		}
		assertEquals(Catch.CATCH, PelletRule.catcher(S, false, false));
		assertEquals(Catch.CATCH, PelletRule.catcher(S, false, true));
	}

	@Test
	void fullCatcherTurnsOnlyAPelletInsideItsCell() {
		assertEquals(Catch.BOUNCE, PelletRule.catcher(S, true, true));
		assertEquals(Catch.PASS, PelletRule.catcher(S, true, false));
	}

	@Test
	void catcherMetFromAnotherSideLetsThePelletThrough() {
		for (boolean inside : new boolean[] {false, true}) {
			for (boolean active : new boolean[] {false, true}) {
				assertEquals(Catch.PASS, PelletRule.catcher(0.1, active, inside));
				assertEquals(Catch.PASS, PelletRule.catcher(0.0, active, inside));
				assertEquals(Catch.PASS, PelletRule.catcher(-S, active, inside));
			}
		}
	}

	@Test
	void launcherFiresAgainTwentyTicksAfterItsPelletEnds() {
		assertEquals(List.of("charge 3", "pellet 13", "end 23", "charge 119", "pellet 129", "end 139"),
				launches(160, t -> t >= 3, Set.of(100)));
		assertEquals(List.of("charge 3", "pellet 13", "end 23", "charge 33", "pellet 43", "end 53"),
				launches(80, t -> t >= 3, Set.of(14)));
	}

	@Test
	void launcherGoesOnWhenTheSignalDropsAndThenStaysQuiet() {
		assertEquals(List.of("charge 3", "pellet 13", "end 23"), launches(60, t -> t == 3, Set.of(30)));
	}

	@Test
	void aRisingSignalDuringALaunchIsLostAndALaterOneDoesNotWaitForThePellet() {
		assertEquals(List.of("charge 3", "pellet 13", "end 23", "charge 40", "pellet 50", "end 60"),
				launches(80, t -> t == 3 || t == 8 || t == 40, Set.of()));
	}

	@Test
	void theHumWrapsAfterItsLastPiece() {
		assertEquals(2, PelletRule.nextHum(1));
		assertEquals(17, PelletRule.nextHum(16));
		assertEquals(1, PelletRule.nextHum(17));
	}

	@Test
	void aTurnedCubeMirrorsThePellet() {
		assertPoint(new Point(-0.13754999999999984, 0, -0.2382435885810995), PelletRule.bounceOffCube(-1.5, 0, S, 0, 0, 30F));
		assertPoint(new Point(0.2382435885810981, 0, -0.13755000000000084), PelletRule.bounceOffCube(0, -1.5, 0, 0, S, 30F));
		assertPoint(new Point(0, 0, S), PelletRule.bounceOffCube(-1.5, 0.1, S, 0, 0, 45F));
		assertPoint(new Point(0, 0, -S), PelletRule.bounceOffCube(-1.5, -0.1, S, 0, 0, 45F));
		assertPoint(new Point(-0.2749324165129532, 0, -0.009600851542858361), PelletRule.bounceOffCube(-1.5, 0, S, 0, 0, 1F));
		assertPoint(new Point(-0.24950214995580206, 0.01, 0.10074064307633013),
				PelletRule.bounceOffCube(-1, -1, 0.2, 0.01, 0.18, 10F));
		assertPoint(new Point(0.21073882630203122, 0, 0.1768308714247663), PelletRule.bounceOffCube(1.5, 0.05, -S, 0, 0, 200F));
	}

	@Test
	void aCubeSquaredToTheAxesTurnsOnlyOneOfThem() {
		for (float yaw : new float[] {0F, 180F}) {
			assertPoint(new Point(S, 0, 0), PelletRule.bounceOffCube(-1.5, 0, S, 0, 0, yaw));
			assertPoint(new Point(0, 0, -S), PelletRule.bounceOffCube(0, -1.5, 0, 0, S, yaw));
		}
		assertPoint(new Point(-S, 0, 0), PelletRule.bounceOffCube(1.5, 0, -S, 0, 0, 0F));
		assertPoint(new Point(0, 0, S), PelletRule.bounceOffCube(0, 1.5, 0, 0, -S, 0F));
		for (float yaw : new float[] {90F, 270F}) {
			assertPoint(new Point(-S, 0, 0), PelletRule.bounceOffCube(-1.5, 0, S, 0, 0, yaw));
			assertPoint(new Point(0, 0, S), PelletRule.bounceOffCube(0, -1.5, 0, 0, S, yaw));
		}
	}

	@Test
	void onACornerTheFirstSideTurnsThePellet() {
		assertPoint(new Point(0, 0, S), PelletRule.bounceOffCube(-1.5, 0, S, 0, 0, 45F));
		assertPoint(new Point(S, 0, 0), PelletRule.bounceOffCube(0, -1.5, 0, 0, S, 45F));
		assertPoint(new Point(0, 0, -S), PelletRule.bounceOffCube(1.5, 0, -S, 0, 0, 45F));
		assertPoint(new Point(-S, 0, 0), PelletRule.bounceOffCube(0, 1.5, 0, 0, -S, 45F));
		assertPoint(new Point(0, 0, -S), PelletRule.bounceOffCube(-1.5, 0, S, 0, 0, 135F));
	}

	@Test
	void aSteepPelletTurnsBackUpFromACube() {
		assertPoint(new Point(0.05, S, 0.04), PelletRule.bounceOffCube(0, 0, 0.05, -S, 0.04, 30F));
	}

	/** Runs a launcher and lists what it does with the tick; {@code pelletEnds}: ticks before which a pellet ended. */
	private static List<String> launches(int ticks, IntPredicate signal, Set<Integer> pelletEnds) {
		List<String> events = new ArrayList<>();
		Launcher launcher = Launcher.IDLE;
		for (int tick = 0; tick < ticks; tick++) {
			if (pelletEnds.contains(tick)) {
				launcher = launcher.pelletEnded();
			}
			LauncherStep step = PelletRule.launcher(launcher, signal.test(tick));
			launcher = step.next();
			if (step.charges()) {
				events.add("charge " + tick);
			}
			if (step.releases()) {
				events.add("pellet " + tick);
			}
			if (step.ends()) {
				events.add("end " + tick);
			}
		}
		return events;
	}

	private static void assertPoint(Point expected, Point actual) {
		assertEquals(expected.x(), actual.x(), 1.0E-9, "x");
		assertEquals(expected.y(), actual.y(), 1.0E-9, "y");
		assertEquals(expected.z(), actual.z(), 1.0E-9, "z");
	}
}
