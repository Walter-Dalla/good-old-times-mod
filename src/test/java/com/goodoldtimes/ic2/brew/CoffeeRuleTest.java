package com.goodoldtimes.ic2.brew;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** What the coffees do. */
class CoffeeRuleTest {
	private static Effect speed(int duration, int amplifier) {
		return new Effect(Effect.SPEED, duration, amplifier);
	}

	private static Effect haste(int duration, int amplifier) {
		return new Effect(Effect.HASTE, duration, amplifier);
	}

	@Test
	void aFirstCoffeeGivesShortSpeedAndHaste() {
		assertEquals(List.of(speed(300, 0), haste(300, 0)), CoffeeRule.drink(CoffeeRule.COLD, null, null));
	}

	@Test
	void coldCoffeeStopsAtLevelTwo() {
		assertEquals(List.of(speed(700, 1), haste(700, 1)),
				CoffeeRule.drink(CoffeeRule.COLD, speed(100, 1), haste(100, 1)));
	}

	@Test
	void darkCoffeeOverdoses() {
		assertEquals(List.of(speed(1210, 3), haste(300, 0), new Effect(Effect.NAUSEA, 200, 0)),
				CoffeeRule.drink(CoffeeRule.DARK, speed(10, 2), null));
		assertEquals(List.of(speed(2200, 3), haste(1700, 4), new Effect(Effect.NAUSEA, 400, 0),
				new Effect(Effect.INSTANT_DAMAGE, 1, 1)), CoffeeRule.drink(CoffeeRule.DARK, speed(1000, 2), haste(500, 3)));
		assertEquals(List.of(speed(1210, 5), haste(1210, 5), new Effect(Effect.NAUSEA, 600, 0),
				new Effect(Effect.INSTANT_DAMAGE, 1, 2)), CoffeeRule.drink(CoffeeRule.DARK, speed(10, 5), haste(10, 5)));
	}

	@Test
	void coffeeWithMilkAndSugarIsTwoLevelsGentler() {
		assertEquals(List.of(speed(1300, 4), haste(300, 0)), CoffeeRule.drink(CoffeeRule.COFFEE, speed(100, 3), null));
		assertEquals(List.of(speed(1300, 6), haste(1300, 6), new Effect(Effect.NAUSEA, 400, 0),
				new Effect(Effect.INSTANT_DAMAGE, 1, 1)), CoffeeRule.drink(CoffeeRule.COFFEE, speed(100, 6), haste(100, 5)));
	}
}
