package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.IntFunction;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.portalgun.rule.TurretCycle.Event;
import com.goodoldtimes.portalgun.rule.TurretCycle.Head;
import com.goodoldtimes.portalgun.rule.TurretCycle.Inputs;
import com.goodoldtimes.portalgun.rule.TurretCycle.Moment;
import com.goodoldtimes.portalgun.rule.TurretCycle.Rolls;
import com.goodoldtimes.portalgun.rule.TurretCycle.State;
import com.goodoldtimes.portalgun.rule.TurretCycle.Step;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;

/** A turret's tick. The ticks of each script were stepped in jshell from the original statements. */
class TurretCycleTest {
	private static final int AIR = 300;
	private static final Rolls NO_LUCK = new Rolls(1, 1, 1, 0);
	private static final Rolls LUCK = new Rolls(0, 0, 0, 7);

	/** A run of a script: the steps, and by tick what was heard or done, firing apart. */
	private static final class Run {
		private final List<Step> steps = new ArrayList<>();
		private final TreeMap<Integer, List<Object>> log = new TreeMap<>();
		private final List<Integer> fires = new ArrayList<>();
		private final List<Integer> shots = new ArrayList<>();

		Run(State start, int ticks, IntFunction<Inputs> script) {
			State state = start;
			for (int tick = 0; tick < ticks; tick++) {
				Step step = TurretCycle.step(state, script.apply(tick));
				steps.add(step);
				state = step.next();
				List<Object> done = new ArrayList<>(step.events());
				if (done.remove(Event.FIRE)) {
					fires.add(tick);
					shots.add(step.shot());
				}
				done.addAll(step.voices());
				if (!done.isEmpty()) {
					log.put(tick, done);
				}
			}
		}
	}

	@Test
	void guardOpensFiresSearchesAndCloses() {
		Run run = new Run(State.NEW, 173, tick -> target(Kind.GUARD, tick >= 3 && tick < 33));
		assertEquals(new TreeMap<>(Map.of(
				3, List.of(Event.OPEN_SOUND, Moment.DEPLOY),
				33, List.of(Moment.LOST),
				153, List.of(Event.CLOSE_SOUND, Moment.RETIRE))), run.log);
		assertEquals(List.of(13, 15, 17, 19, 21, 23, 25, 27, 29, 31), run.fires);
		assertEquals(List.of(0, 1, 0, 1, 0, 1, 0, 1, 0, 1), run.shots);
		assertEquals(0, run.steps.get(2).next().retraction());
		assertEquals(1, run.steps.get(3).next().retraction());
		assertEquals(10, run.steps.get(12).next().retraction());
		assertEquals(Head.TARGET, run.steps.get(13).head());
		assertEquals(10, run.steps.get(152).next().retraction());
		assertEquals(9, run.steps.get(153).next().retraction());
		assertFalse(run.steps.get(161).next().idle());
		assertEquals(0, run.steps.get(162).next().retraction());
		assertTrue(run.steps.get(162).next().idle());
	}

	@Test
	void theSearchLooksFiveTimes() {
		Run run = new Run(State.NEW, 160, tick -> target(Kind.GUARD, tick < 20));
		Head[] looks = {Head.STAY, new Head.FromBody(-15F, 10F), new Head.FromBody(20F, -15F), new Head.FromBody(15F, 10F),
				new Head.FromBody(-20F, -20F), new Head.FromBody(0F, 0F)};
		for (int searched = 1; searched < 120; searched++) {
			assertEquals(looks[searched / 20], run.steps.get(19 + searched).head(), "search tick " + searched);
		}
		assertEquals(Head.STAY, run.steps.get(139).head());
		assertEquals(Head.REST, run.steps.get(140).head());
	}

	@Test
	void aTargetBackDuringTheSearchIsGreeted() {
		Run run = new Run(State.NEW, 90, tick -> target(Kind.GUARD, tick < 20 || tick >= 60));
		assertEquals(new TreeMap<>(Map.of(
				0, List.of(Event.OPEN_SOUND, Moment.DEPLOY),
				20, List.of(Moment.LOST),
				60, List.of(Moment.FOUND))), run.log);
		assertEquals(List.of(10, 12, 14, 16, 18, 60, 62), run.fires.subList(0, 7));
	}

	@Test
	void aSearchCutShortByBouncingGoesOnAfterIt() {
		// Lost at 20, bouncing from 40 to 49; the target is back at once, or after one more tick of search.
		for (int back : new int[] {50, 51}) {
			Run run = new Run(State.NEW, 60, tick -> new Inputs(Kind.GUARD, tick < 20 || tick >= back, false, false, false,
					tick >= 40 && tick < 50, false, AIR, false, NO_LUCK));
			assertTrue(run.steps.get(49).next().searching());
			assertEquals(20, run.steps.get(49).next().searchTime());
			TreeMap<Integer, List<Object>> expected = new TreeMap<>(Map.of(
					0, List.of(Event.OPEN_SOUND, Moment.DEPLOY),
					20, List.of(Moment.LOST)));
			if (back == 51) {
				expected.put(51, List.of(Moment.FOUND));
			}
			assertEquals(expected, run.log, "target back at " + back);
		}
	}

	@Test
	void faultyTurretMovesTheSameAndNeverFires() {
		Run run = new Run(State.NEW, 173, tick -> new Inputs(Kind.FAULTY, tick >= 3 && tick < 33, false, false, false, false, false, AIR,
				false, tick == 20 ? LUCK : NO_LUCK));
		assertEquals(new TreeMap<>(Map.of(
				3, List.of(Event.OPEN_SOUND, Moment.DEPLOY),
				20, List.of(Moment.DRY_FIRE),
				33, List.of(Moment.LOST),
				153, List.of(Event.CLOSE_SOUND, Moment.RETIRE))), run.log);
		assertEquals(List.of(), run.fires);
		assertEquals(61, TurretCycle.DRY_FIRE_CHANCE);
		Run dying = new Run(State.NEW, 20, tick -> new Inputs(Kind.FAULTY, false, false, false, false, true, false, AIR, true, NO_LUCK));
		assertEquals(List.of(), dying.fires);
		assertEquals(0, dying.steps.get(19).next().retraction());
	}

	@Test
	void bouncyGuardOpensAndFiresWithNoTarget() {
		IntFunction<Inputs> bouncing = tick -> new Inputs(Kind.GUARD, false, false, false, false, true, false, AIR, false, NO_LUCK);
		Run run = new Run(State.NEW, 20, bouncing);
		assertEquals(new TreeMap<>(Map.of(0, List.of(Event.OPEN_SOUND))), run.log);
		assertEquals(List.of(4, 6, 8, 10, 12, 14, 16, 18), run.fires);
		assertEquals(10, run.steps.get(19).next().retraction());

		Run held = new Run(State.NEW, 20, tick -> new Inputs(Kind.GUARD, false, false, false, true, true, false, AIR, false, NO_LUCK));
		assertEquals(List.of(), held.fires);
		Run singing = new Run(State.NEW, 20, tick -> new Inputs(Kind.SINGING, false, false, false, false, true, false, AIR, false, NO_LUCK));
		assertEquals(List.of(), singing.fires);
	}

	@Test
	void aGuardWithoutHealthFiresEvenInSomeonesHold() {
		Run run = new Run(State.NEW, 10, tick -> new Inputs(Kind.GUARD, false, false, false, true, false, true, AIR, true, NO_LUCK));
		assertEquals(List.of(4, 6, 8), run.fires);
		Run drowned = new Run(State.NEW, 10, tick -> new Inputs(Kind.GUARD, false, false, false, false, false, false, 0, true, NO_LUCK));
		assertEquals(List.of(), drowned.fires);
	}

	@Test
	void theFuse() {
		Run guard = new Run(State.NEW, 31, tick -> burning(Kind.GUARD, true));
		assertEquals(new TreeMap<>(Map.of(5, List.of(Moment.ON_FIRE), 30, List.of(Event.EXPLODE))), guard.log);
		assertEquals(30, TurretCycle.BURN_FUSE);
		// A fire put out in time starts the fuse again.
		Run twice = new Run(State.NEW, 60, tick -> burning(Kind.GUARD, tick != 29));
		assertEquals(new TreeMap<>(Map.of(5, List.of(Moment.ON_FIRE), 35, List.of(Moment.ON_FIRE))), twice.log);
	}

	@Test
	void aBouncyTurretDoesNotBurn() {
		Run run = new Run(State.NEW, 60, tick -> new Inputs(Kind.FAULTY, false, false, false, false, true, true, AIR, false, NO_LUCK));
		assertEquals(new TreeMap<>(), run.log);
	}

	@Test
	void aTurretThatStartsToDrownDoesNotRecover() {
		Run run = new Run(State.NEW, 41, tick -> new Inputs(Kind.GUARD, true, false, false, false, false, true, tick == 0 ? 39 : AIR, false, NO_LUCK));
		assertEquals(new TreeMap<>(Map.of(0, List.of(Moment.DROWNING), 40, List.of(Event.DROWNED))), run.log);
		assertEquals(List.of(), run.fires);
		Run enough = new Run(State.NEW, 5, tick -> new Inputs(Kind.GUARD, false, false, false, false, false, false, 40, false, NO_LUCK));
		assertEquals(new TreeMap<>(), enough.log);
	}

	@Test
	void heldTurretOpensSpeaksAndSearchesWithoutEnd() {
		Run run = new Run(State.NEW, 400, tick -> new Inputs(Kind.GUARD, false, false, false, tick < 350, false, false, AIR, false, NO_LUCK));
		assertEquals(new TreeMap<>(Map.of(
				0, List.of(Event.OPEN_SOUND, Moment.PICKUP),
				350, List.of(Event.CLOSE_SOUND, Moment.RETIRE))), run.log);
		assertEquals(Head.STAY, run.steps.get(28).head());
		for (int tick = 29; tick < 350; tick++) {
			assertFalse(run.steps.get(tick).head() instanceof Head.Stay, "tick " + tick);
			assertFalse(run.steps.get(tick).head().equals(Head.REST), "tick " + tick);
		}
	}

	@Test
	void idleTurretWithCompanySpeaks() {
		IntFunction<Inputs> company = tick -> new Inputs(Kind.GUARD, false, true, false, false, false, false, AIR, false, LUCK);
		Run run = new Run(State.NEW, 2, company);
		assertEquals(new TreeMap<>(Map.of(1, List.of(Moment.AROUND))), run.log);
		assertEquals(600, TurretCycle.COMPANY_CHANCE);
		Run unlucky = new Run(State.NEW, 5, tick -> new Inputs(Kind.GUARD, false, true, false, false, false, false, AIR, false, NO_LUCK));
		assertEquals(new TreeMap<>(), unlucky.log);
	}

	@Test
	void aGuardShotByATurretSpeaksOncePerTimer() {
		Run run = new Run(State.NEW.shotAt().launched(), 3, tick -> target(Kind.GUARD, false));
		assertEquals(new TreeMap<>(Map.of(0, List.of(Moment.SHOT_AT, Moment.LAUNCHED))), run.log);
		State hit = run.steps.get(2).next();
		assertEquals(57, hit.friendly());
		assertEquals(hit, hit.shotAt());
		Run later = new Run(hit, 57, tick -> target(Kind.GUARD, false));
		assertEquals(60, later.steps.get(56).next().shotAt().friendly());
	}

	@Test
	void theSongStartsAfterFortyReadyTicksAndAgain() {
		Run run = new Run(State.NEW, 5000, tick -> choir(tick < 4900, NO_LUCK));
		assertEquals(new TreeMap<>(Map.of(
				40, List.of(Event.START_SONG),
				2441, List.of(Event.START_SONG),
				4842, List.of(Event.START_SONG),
				4900, List.of(Event.STOP_SONG))), run.log);
		Run shorter = new Run(State.NEW, 100, tick -> choir(tick % 41 != 40, NO_LUCK));
		assertFalse(shorter.log.values().stream().anyMatch(done -> done.contains(Event.START_SONG)));
	}

	@Test
	void theArmsOfASingingTurretMoveInSilenceAndCloseInTheEnd() {
		Run run = new Run(State.NEW, 2100, tick -> choir(true, LUCK));
		assertEquals(0, run.steps.get(39).next().retraction());
		assertEquals(1, run.steps.get(40).next().retraction());
		assertEquals(7, run.steps.get(46).next().retraction());
		assertEquals(7, run.steps.get(1989).next().retraction());
		assertEquals(6, run.steps.get(1990).next().retraction());
		assertEquals(0, run.steps.get(1996).next().retraction());
		assertEquals(new TreeMap<>(Map.of(40, List.of(Event.START_SONG))), run.log);
	}

	@Test
	void aSingingTurretNeverOpensForATargetAndChatsWithCompany() {
		Run run = new Run(State.NEW, 50, tick -> new Inputs(Kind.SINGING, true, true, false, false, false, false, AIR, false, tick == 9 ? LUCK : NO_LUCK));
		assertEquals(new TreeMap<>(Map.of(9, List.of(Moment.CHATTER))), run.log);
		assertEquals(0, run.steps.get(49).next().retraction());
	}

	@Test
	void theSongNeedsExactlyThreeReadyAndAPlayerNear() {
		assertFalse(TurretCycle.ready(2));
		assertTrue(TurretCycle.ready(3));
		assertFalse(TurretCycle.ready(4));
		assertFalse(TurretCycle.sings(2, 74.0));
		assertTrue(TurretCycle.sings(3, 74.0));
		assertFalse(TurretCycle.sings(4, 74.0));
		assertFalse(TurretCycle.sings(3, 76.0));
		assertFalse(TurretCycle.sings(3, Double.POSITIVE_INFINITY));
	}

	@Test
	void aTurretPushedOnTheGroundFallsOver() {
		assertTrue(TurretCycle.fallsOver(0.1, -0.06, true, false, false));
		assertFalse(TurretCycle.fallsOver(0.1, -0.04, true, false, false));
		assertFalse(TurretCycle.fallsOver(1.0, 0.0, false, false, false));
		assertFalse(TurretCycle.fallsOver(1.0, 0.0, true, true, false));
		assertFalse(TurretCycle.fallsOver(1.0, 0.0, true, false, true));
	}

	@Test
	void bouncesFourToNineTimes() {
		assertEquals(4, TurretCycle.bounces(0));
		assertEquals(9, TurretCycle.bounces(TurretCycle.BOUNCE_ROLLS - 1));
	}

	@Test
	void theVoiceTable() {
		String[][] rows = {
				// moment, guard, singing, faulty
				{"FOUND", "turret_voice_active", null, "faulty_voice_found"},
				{"LOST", "turret_voice_search", null, "faulty_voice_lost"},
				{"RETIRE", "turret_voice_retire", null, "faulty_voice_retire"},
				{"DEPLOY", "turret_voice_deploy", null, "faulty_voice_deploy"},
				{"PICKUP", "turret_voice_pickup", null, "faulty_voice_pickup"},
				{"AROUND", "turret_voice_autosearch", null, "faulty_voice_around"},
				{"SHOT_AT", "turret_voice_shotat", null, null},
				{"LAUNCHED", "turret_voice_launched", null, null},
				{"BOUNCE", "turret_voice_launched", "turret_voice_launched", "turret_voice_launched"},
				{"ON_FIRE", "turret_voice_onfire", "turret_voice_onfire", null},
				{"DROWNING", "turret_voice_drowning", "turret_voice_drowning", null},
				{"DISABLED", "turret_voice_disabled", "singing_voice_death", null},
				{"INTRO", null, "singing_voice_intro", "faulty_voice_intro"},
				{"CHATTER", null, "singing_voice_chatter", null},
				{"DRY_FIRE", null, null, "faulty_voice_dryfire"}};
		assertEquals(Moment.values().length, rows.length);
		for (String[] row : rows) {
			Moment moment = Moment.valueOf(row[0]);
			assertEquals(Optional.ofNullable(row[1]), TurretCycle.voice(Kind.GUARD, moment), "guard " + moment);
			assertEquals(Optional.ofNullable(row[2]), TurretCycle.voice(Kind.SINGING, moment), "singing " + moment);
			assertEquals(Optional.ofNullable(row[3]), TurretCycle.voice(Kind.FAULTY, moment), "faulty " + moment);
		}
	}

	private static Inputs target(Kind kind, boolean target) {
		return new Inputs(kind, target, false, false, false, false, false, AIR, false, NO_LUCK);
	}

	private static Inputs burning(Kind kind, boolean burning) {
		return new Inputs(kind, false, false, false, false, false, burning, AIR, false, NO_LUCK);
	}

	private static Inputs choir(boolean choir, Rolls rolls) {
		return new Inputs(Kind.SINGING, false, false, choir, false, false, false, AIR, false, rolls);
	}
}
