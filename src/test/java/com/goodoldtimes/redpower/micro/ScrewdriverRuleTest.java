package com.goodoldtimes.redpower.micro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

/** What the screwdriver turns. Spec: {@code docs/modpack/redpower-2-chave-de-fenda.md}. */
class ScrewdriverRuleTest {
	private static final int DOWN = 0;
	private static final int UP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;

	/** The directions {@code turn} goes through from {@code start}, until it is back there. */
	private static List<Integer> cycle(int start, IntUnaryOperator turn) {
		List<Integer> seen = new ArrayList<>(List.of(start));
		for (int next = turn.applyAsInt(start); next != start && seen.size() < 10; next = turn.applyAsInt(next)) {
			seen.add(next);
		}
		return seen;
	}

	@Test
	void repeaterTurnsClockwise() {
		assertEquals(List.of(NORTH, EAST, SOUTH, WEST), cycle(NORTH, ScrewdriverRule::repeater));
	}

	@Test
	void noRepeaterHasAVerticalInput() {
		assertThrows(IllegalArgumentException.class, () -> ScrewdriverRule.repeater(DOWN));
		assertThrows(IllegalArgumentException.class, () -> ScrewdriverRule.repeater(UP));
	}

	@Test
	void dispenserTurnsCounterclockwise() {
		assertEquals(List.of(NORTH, WEST, SOUTH, EAST), cycle(NORTH, ScrewdriverRule::dispenser));
	}

	@Test
	void verticalDispenserEntersTheCycle() {
		assertEquals(NORTH, ScrewdriverRule.dispenser(DOWN));
		assertEquals(SOUTH, ScrewdriverRule.dispenser(UP));
	}

	@Test
	void retractedPistonGoesThroughTheSixDirections() {
		assertEquals(List.of(DOWN, UP, NORTH, SOUTH, WEST, EAST), cycle(DOWN, facing -> ScrewdriverRule.piston(facing, false)));
	}

	@Test
	void extendedPistonIsRefused() {
		for (int facing = DOWN; facing <= EAST; facing++) {
			assertEquals(ScrewdriverRule.REFUSED, ScrewdriverRule.piston(facing, true));
		}
	}

	@Test
	void partGoesUpToItsMaximumAndBack() {
		assertEquals(List.of(0, 1, 2, 3), cycle(0, rotation -> ScrewdriverRule.next(rotation, 3)));
		assertEquals(0, ScrewdriverRule.next(7, 3));
	}

	@Test
	void partWithoutRotationsIsRefused() {
		assertEquals(ScrewdriverRule.REFUSED, ScrewdriverRule.next(0, 0));
	}

	@Test
	void costs() {
		assertEquals(201, ScrewdriverRule.USES);
		assertEquals(1, ScrewdriverRule.TURN_COST);
		assertEquals(8, ScrewdriverRule.HIT_COST);
		assertEquals(6, ScrewdriverRule.ATTACK_DAMAGE);
	}
}
