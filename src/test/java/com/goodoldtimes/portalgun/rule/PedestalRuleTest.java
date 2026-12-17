package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.PedestalRule.Event;
import com.goodoldtimes.portalgun.rule.PedestalRule.State;
import com.goodoldtimes.portalgun.rule.PedestalRule.Step;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** The gun pedestal; every expected number was stepped in jshell from the original statements. */
class PedestalRuleTest {
	private static HitCounter counter() {
		return new HitCounter(PedestalRule.HITS, PedestalRule.HIT_WINDOW);
	}

	@Test
	void firingCycleFiresAtTwentyAndTurnsAtEighty() {
		Map<Integer, String> events = new TreeMap<>();
		State state = new State(0.0F, true, true, false, 0);
		for (int tick = 1; tick <= 200; tick++) {
			Step step = PedestalRule.step(state);
			state = step.state();
			if (step.event() != Event.NONE) {
				events.put(tick, step.event() + " " + state.yaw());
			}
		}
		assertEquals(Map.of(
				2, "FIRING_SOUND 1.5",
				22, "SHOT 1.5",
				82, "TURN_SOUND 3.0",
				142, "FIRING_SOUND 91.5",
				162, "SHOT 91.5"), events);
		assertEquals(new State(91.5F, true, true, true, 59), state);
	}

	@Test
	void unpoweredItRestsAtAQuarterTurn() {
		assertTicksToRest(new State(-88.5F, true, false, false, 0));
	}

	@Test
	void poweredWithoutAGunItOnlyAligns() {
		assertTicksToRest(new State(-88.5F, false, true, false, 0));
	}

	private static void assertTicksToRest(State state) {
		for (int tick = 1; tick <= 58; tick++) {
			state = PedestalRule.step(state).state();
		}
		assertEquals(-1.5F, state.yaw());
		for (int tick = 59; tick <= 80; tick++) {
			Step step = PedestalRule.step(state);
			state = step.state();
			assertEquals(0.0F, state.yaw());
			assertEquals(Event.NONE, step.event());
			assertFalse(state.firing());
		}
	}

	@Test
	void aStartedCycleEndsWithoutPower() {
		Step shot = PedestalRule.step(new State(1.5F, true, false, true, PedestalRule.FIRE_AT));
		assertEquals(new Step(new State(1.5F, true, false, true, 21), Event.SHOT), shot);
		Step turn = PedestalRule.step(new State(1.5F, true, false, true, PedestalRule.CYCLE));
		assertEquals(new Step(new State(3.0F, true, false, false, 81), Event.TURN_SOUND), turn);
	}

	@Test
	void theYawAtPlacementIsAQuarterTurnBeforeThePlayers() {
		assertEquals(-90.0F, PedestalRule.yawAtPlacement(0.0F));
		assertEquals(0.0F, PedestalRule.yawAtPlacement(90.0F));
		assertEquals(90.0F, PedestalRule.yawAtPlacement(180.0F));
		assertEquals(180.0F, PedestalRule.yawAtPlacement(270.0F));
		assertEquals(180.0F, PedestalRule.yawAtPlacement(-90.0F));
	}

	@Test
	void theYawAtPlacementSplitsOnTheDiagonals() {
		assertEquals(-90.0F, PedestalRule.yawAtPlacement(44.9F));
		assertEquals(0.0F, PedestalRule.yawAtPlacement(45.0F));
		assertEquals(-90.0F, PedestalRule.yawAtPlacement(-45.0F));
		assertEquals(180.0F, PedestalRule.yawAtPlacement(-45.1F));
	}

	@Test
	void itStandsOnlyOnAClearSolidTop() {
		assertTrue(PedestalRule.canPlace(true, true, false, false, false));
		assertFalse(PedestalRule.canPlace(false, true, false, false, false));
		assertFalse(PedestalRule.canPlace(true, false, false, false, false));
		assertFalse(PedestalRule.canPlace(true, true, true, false, false));
		assertFalse(PedestalRule.canPlace(true, true, false, true, false));
		assertFalse(PedestalRule.canPlace(true, true, false, false, true));
	}

	@Test
	void itGivesTheGunToAPlayerCloserThanTheDistance() {
		assertTrue(PedestalRule.gives(true, 1.74F));
		assertFalse(PedestalRule.gives(true, PedestalRule.GIVE_DISTANCE));
		assertFalse(PedestalRule.gives(false, 0.5F));
	}

	@Test
	void fiveHitsInsideTheWindowDrop() {
		HitCounter counter = counter();
		for (int hit = 1; hit <= 4; hit++) {
			assertFalse(counter.hit());
			for (int tick = 0; tick < PedestalRule.HIT_WINDOW - 1; tick++) {
				counter.tick();
			}
		}
		assertTrue(counter.hit());
	}

	@Test
	void aPauseAsLongAsTheWindowForgetsTheHits() {
		HitCounter counter = counter();
		for (int hit = 1; hit <= 4; hit++) {
			assertFalse(counter.hit());
		}
		for (int tick = 0; tick < PedestalRule.HIT_WINDOW; tick++) {
			counter.tick();
		}
		assertFalse(counter.hit());
	}
}
