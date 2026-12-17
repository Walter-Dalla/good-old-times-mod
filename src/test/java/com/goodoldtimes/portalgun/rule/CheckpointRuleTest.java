package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.CheckpointRule.Kind;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Option;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Options;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Part;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Restore;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Trigger;
import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The checkpoint: trigger, options, the row that counts as one checkpoint and the return. */
class CheckpointRuleTest {
	private static final Pos CURRENT = new Pos(0, 64, 0);

	private static Set<Kind> kindsThatPower(Trigger trigger) {
		Set<Kind> kinds = EnumSet.noneOf(Kind.class);
		for (Kind kind : Kind.values()) {
			if (CheckpointRule.powers(trigger, List.of(kind))) {
				kinds.add(kind);
			}
		}
		return kinds;
	}

	@Test
	void lastEntityOfTheColumnDecides() {
		assertTrue(CheckpointRule.powers(Trigger.PLAYERS, List.of(Kind.OTHER, Kind.PLAYER)));
		assertFalse(CheckpointRule.powers(Trigger.PLAYERS, List.of(Kind.PLAYER, Kind.OTHER)));
		assertFalse(CheckpointRule.powers(Trigger.ANY, List.of(Kind.PLAYER, Kind.SHOT)));
	}

	@Test
	void eachTriggerHasItsKinds() {
		assertEquals(Set.of(), kindsThatPower(Trigger.OFF));
		assertEquals(Set.of(Kind.PLAYER), kindsThatPower(Trigger.PLAYERS));
		assertEquals(Set.of(Kind.PLAYER, Kind.LIVING), kindsThatPower(Trigger.LIVING));
		assertEquals(Set.of(Kind.PLAYER, Kind.LIVING, Kind.RADIO, Kind.OTHER), kindsThatPower(Trigger.ANY));
	}

	@Test
	void anEmptyColumnNeverPowers() {
		for (Trigger trigger : Trigger.values()) {
			assertFalse(CheckpointRule.powers(trigger, List.of()));
		}
	}

	@Test
	void theSameBlockIsTheSame() {
		assertTrue(CheckpointRule.sameCheckpoint(CURRENT, CURRENT, pos -> true));
	}

	@Test
	void aConnectedRowIsTheSame() {
		Set<Pos> row = Set.of(CURRENT, new Pos(1, 64, 0), new Pos(2, 64, 0), new Pos(3, 64, 0));
		assertTrue(CheckpointRule.sameCheckpoint(CURRENT, new Pos(3, 64, 0), row::contains));
		assertTrue(CheckpointRule.sameCheckpoint(new Pos(3, 64, 0), CURRENT, row::contains));
		Set<Pos> column = Set.of(CURRENT, new Pos(0, 64, -1), new Pos(0, 64, -2));
		assertTrue(CheckpointRule.sameCheckpoint(CURRENT, new Pos(0, 64, -2), column::contains));
		assertTrue(CheckpointRule.sameCheckpoint(new Pos(0, 64, -2), CURRENT, column::contains));
	}

	@Test
	void aGapInTheRowMakesItNew() {
		Set<Pos> row = Set.of(CURRENT, new Pos(1, 64, 0), new Pos(3, 64, 0));
		assertFalse(CheckpointRule.sameCheckpoint(CURRENT, new Pos(3, 64, 0), row::contains));
		assertFalse(CheckpointRule.sameCheckpoint(CURRENT, new Pos(0, 64, 2), row::contains));
	}

	@Test
	void aRowWithoutTheCurrentBlockIsNew() {
		Set<Pos> row = Set.of(new Pos(1, 64, 0));
		assertFalse(CheckpointRule.sameCheckpoint(CURRENT, new Pos(1, 64, 0), row::contains));
	}

	@Test
	void anotherHeightIsAlwaysNew() {
		assertFalse(CheckpointRule.sameCheckpoint(CURRENT, new Pos(0, 65, 0), pos -> true));
		assertFalse(CheckpointRule.sameCheckpoint(CURRENT, new Pos(3, 65, 2), pos -> true));
	}

	@Test
	void checkpointOffBothAxesAtTheSameHeightIsTheSame() {
		assertTrue(CheckpointRule.sameCheckpoint(CURRENT, new Pos(3, 64, 2), pos -> false));
		assertTrue(CheckpointRule.sameCheckpoint(CURRENT, new Pos(-1, 64, 1), pos -> false));
	}

	@Test
	void theRuleHoldsBelowHeightZero() {
		Pos low = new Pos(0, -10, 0);
		assertTrue(CheckpointRule.sameCheckpoint(low, low, pos -> true));
		assertTrue(CheckpointRule.sameCheckpoint(low, new Pos(1, -10, 0), pos -> true));
	}

	@Test
	void theDefaults() {
		assertEquals(new Options(true, Restore.NONE, false, false, true, Trigger.OFF), Options.DEFAULT);
	}

	@Test
	void eachButtonStepsItsOwnOption() {
		Options options = Options.DEFAULT;
		assertEquals(new Options(false, Restore.NONE, false, false, true, Trigger.OFF),
				CheckpointRule.next(options, Option.ENABLED));
		assertEquals(new Options(true, Restore.INVENTORY, false, false, true, Trigger.OFF),
				CheckpointRule.next(options, Option.RESTORE));
		assertEquals(new Options(true, Restore.NONE, true, false, true, Trigger.OFF),
				CheckpointRule.next(options, Option.PORTALS));
		assertEquals(new Options(true, Restore.NONE, false, true, true, Trigger.OFF),
				CheckpointRule.next(options, Option.DEVICES));
		assertEquals(new Options(true, Restore.NONE, false, false, false, Trigger.OFF),
				CheckpointRule.next(options, Option.MESSAGE));
		assertEquals(new Options(true, Restore.NONE, false, false, true, Trigger.PLAYERS),
				CheckpointRule.next(options, Option.TRIGGER));
	}

	@Test
	void everyButtonComesBackToTheStart() {
		for (Option option : Option.values()) {
			int values = switch (option) {
				case RESTORE -> 3;
				case TRIGGER -> 4;
				default -> 2;
			};
			Options options = Options.DEFAULT;
			for (int click = 1; click <= values; click++) {
				options = CheckpointRule.next(options, option);
				assertEquals(click == values, options.equals(Options.DEFAULT));
			}
		}
	}

	@Test
	void theThreeRestoreModes() {
		assertEquals(Set.of(Part.PLACE), CheckpointRule.restores(Restore.NONE));
		assertEquals(Set.of(Part.PLACE, Part.INVENTORY), CheckpointRule.restores(Restore.INVENTORY));
		assertEquals(Set.of(Part.PLACE, Part.INVENTORY, Part.CONDITION), CheckpointRule.restores(Restore.ALL));
	}
}
