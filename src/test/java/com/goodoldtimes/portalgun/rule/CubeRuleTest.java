package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.CubeRule.Kind;
import com.goodoldtimes.portalgun.rule.CubeRule.Motion;
import com.goodoldtimes.portalgun.rule.CubeRule.Vent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import org.junit.jupiter.api.Test;

/** The cubes and their vent; the numbers were stepped in jshell from the original statements. */
class CubeRuleTest {
	private static final double EPSILON = 1.0E-12;

	private static DoubleSupplier sequence(double... values) {
		int[] next = {0};
		return () -> values[next[0]++];
	}

	private static void assertMotion(double vx, double vy, double vz, Motion motion) {
		assertEquals(vx, motion.vx(), EPSILON);
		assertEquals(vy, motion.vy(), EPSILON);
		assertEquals(vz, motion.vz(), EPSILON);
	}

	/** A vent and the cube it released, stepped tick by tick from 1. */
	private static final class VentRun {
		private final List<String> log = new ArrayList<>();
		private final List<Integer> openTicks = new ArrayList<>();
		private int tick;
		private int timer = Vent.IDLE;
		private boolean powered;
		private boolean releasedAlive;

		private void run(int untilTick, boolean signal) {
			while (tick < untilTick) {
				tick++;
				Vent.Step step = Vent.step(timer, signal, powered, releasedAlive);
				timer = step.timer();
				powered = step.powered();
				if (step.destroyReleased()) {
					releasedAlive = false;
					log.add(tick + " DESTROY");
				}
				if (step.event() == Vent.Event.RELEASE) {
					releasedAlive = true;
				}
				if (step.event() != Vent.Event.NONE) {
					log.add(tick + " " + step.event());
				}
				if (step.open()) {
					openTicks.add(tick);
				}
			}
		}
	}

	@Test
	void ventCycleOpensReleasesClosesRefills() {
		VentRun vent = new VentRun();
		vent.run(59, true);
		assertEquals(List.of("1 OPEN", "11 RELEASE", "26 CLOSE", "51 REFILL"), vent.log);
		assertEquals(Vent.IDLE, vent.timer);
		assertEquals(40, vent.openTicks.size());
		assertEquals(1, vent.openTicks.getFirst());
		assertEquals(40, vent.openTicks.getLast());
	}

	@Test
	void aPoweredVentReplacesALostCubeAndANewSignalDestroysTheOldOne() {
		VentRun vent = new VentRun();
		vent.run(59, true);
		vent.log.clear();
		vent.releasedAlive = false;
		vent.run(129, true);
		assertEquals(List.of("60 OPEN", "70 RELEASE", "85 CLOSE", "110 REFILL"), vent.log);
		vent.log.clear();
		vent.run(134, false);
		assertEquals(List.of(), vent.log);
		assertTrue(vent.releasedAlive);
		vent.run(190, true);
		assertEquals(List.of("135 DESTROY", "135 OPEN", "145 RELEASE", "160 CLOSE", "185 REFILL"), vent.log);
	}

	@Test
	void aRunningCycleIgnoresTheSignal() {
		VentRun vent = new VentRun();
		vent.run(5, true);
		vent.run(30, false);
		vent.run(80, true);
		assertEquals(List.of("1 OPEN", "11 RELEASE", "26 CLOSE", "51 REFILL"), vent.log);
	}

	@Test
	void anUnpoweredVentStaysIdle() {
		VentRun vent = new VentRun();
		vent.run(100, false);
		assertEquals(List.of(), vent.log);
		assertFalse(vent.powered);
	}

	@Test
	void twentyTicksOfFreeFall() {
		double y = 0.0;
		double vy = 0.0;
		for (int tick = 1; tick <= 20; tick++) {
			y += vy;
			vy = CubeRule.fall(vy);
			if (tick == 2) {
				assertEquals(-0.03919999988675116, y, EPSILON);
				assertEquals(-0.07761600052344796, vy, EPSILON);
			}
		}
		assertEquals(-6.625581933341149, y, EPSILON);
		assertEquals(-0.6514884854411467, vy, EPSILON);
	}

	@Test
	void theGroundDampsEachSpeedByItsOwnRandom() {
		assertMotion(0.10000000149011612, -0.12000000178813934, -0.15000000596046448,
				CubeRule.landed(0.5, -0.3, -0.25, sequence(0.25, 0.5, 0.75)));
	}

	@Test
	void aBouncyCubeTakesARandomSpeed() {
		assertMotion(-0.004425654645201938, 0.25, -0.7499706197959779,
				CubeRule.bounce(22.0F, sequence(0.25, 0.25, 0.5, 0.75)));
		assertMotion(-0.004425654645201938, -0.25, -0.7499706197959779,
				CubeRule.bounce(22.0F, sequence(0.25, 0.75, 0.5, 0.75)));
	}

	@Test
	void theSpinGoesUpToTwentyTwoEitherWay() {
		assertEquals(22.0F, CubeRule.spin(sequence(0.999, 0.0)));
		assertEquals(-22.0F, CubeRule.spin(sequence(0.999, 0.5)));
		assertEquals(0.0F, CubeRule.spin(sequence(0.0, 0.0)));
	}

	@Test
	void thePlacementYawSnapsToTheNearestQuarter() {
		assertEquals(0.1F, CubeRule.placementYaw(0.0F));
		assertEquals(0.1F, CubeRule.placementYaw(45.0F));
		assertEquals(90.1F, CubeRule.placementYaw(45.1F));
		assertEquals(90.1F, CubeRule.placementYaw(100.0F));
		assertEquals(360.1F, CubeRule.placementYaw(350.0F));
		assertEquals(0.1F, CubeRule.placementYaw(370.0F));
		assertEquals(0.1F, CubeRule.placementYaw(-45.0F));
		assertEquals(-89.9F, CubeRule.placementYaw(-45.1F));
		assertEquals(-89.9F, CubeRule.placementYaw(-100.0F));
	}

	@Test
	void aPoppyMakesOnlyAWeightCubeFriendly() {
		assertTrue(CubeRule.becomesFriendly(Kind.WEIGHT, true, false));
		assertFalse(CubeRule.becomesFriendly(Kind.WEIGHT, false, false));
		assertFalse(CubeRule.becomesFriendly(Kind.PRISM, true, false));
		assertFalse(CubeRule.becomesFriendly(Kind.FRIENDLY, true, false));
	}

	@Test
	void onlyAFriendlyCubeShowsHearts() {
		assertTrue(CubeRule.showsHearts(Kind.FRIENDLY, false));
		assertFalse(CubeRule.showsHearts(Kind.WEIGHT, false));
		assertFalse(CubeRule.showsHearts(Kind.PRISM, false));
	}

	@Test
	void ventMarkBlocksHitsPoppyAndHearts() {
		assertTrue(CubeRule.takesHits(false));
		assertFalse(CubeRule.takesHits(true));
		assertFalse(CubeRule.becomesFriendly(Kind.WEIGHT, true, true));
		assertFalse(CubeRule.showsHearts(Kind.FRIENDLY, true));
	}

	@Test
	void friendlyCubeRefusesDyeUnlessItCameFromAVent() {
		assertFalse(CubeRule.takesDye(Kind.FRIENDLY, false));
		assertTrue(CubeRule.takesDye(Kind.FRIENDLY, true));
		for (Kind kind : new Kind[] {Kind.WEIGHT, Kind.PRISM}) {
			assertTrue(CubeRule.takesDye(kind, false));
			assertTrue(CubeRule.takesDye(kind, true));
		}
	}

	@Test
	void theKindsAreSavedByName() {
		assertEquals("weight", Kind.WEIGHT.serialName());
		assertEquals("friendly", Kind.FRIENDLY.serialName());
		assertEquals("prism", Kind.PRISM.serialName());
	}
}
