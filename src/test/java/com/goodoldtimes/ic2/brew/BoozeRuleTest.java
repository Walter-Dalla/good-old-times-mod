package com.goodoldtimes.ic2.brew;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.ic2.brew.BoozeRule.Drink;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** What the drinks do. */
class BoozeRuleTest {
	private static Effect e(String name, int duration, int amplifier) {
		return new Effect(name, duration, amplifier);
	}

	@Test
	void aFirstBeerFeedsAndTiresTheArms() {
		Drink drink = BoozeRule.drink(new Booze(1, 10, 4, 1, 0, 0), List.of(), new Random(0));
		assertEquals(5, drink.food());
		assertEquals(0.6f, drink.saturationModifier());
		assertEquals(List.of(e(Effect.MINING_FATIGUE, 1600, 0)), drink.effects());
	}

	@Test
	void aSecondBeerAddsStrength() {
		Drink drink = BoozeRule.drink(new Booze(1, 10, 3, 4, 3, 0), List.of(e(Effect.MINING_FATIGUE, 500, 0)),
				new Random(0));
		assertEquals(2, drink.food());
		assertEquals(0.45000002f, drink.saturationModifier());
		assertEquals(List.of(e(Effect.MINING_FATIGUE, 1700, 1), e(Effect.STRENGTH, 1200, 0)), drink.effects());
	}

	@Test
	void aDrunkPlayerGetsEverythingAndAHit() {
		List<Effect> current = List.of(e(Effect.MINING_FATIGUE, 100, 4), e(Effect.STRENGTH, 2000, 2),
				e(Effect.SLOWNESS, 50, 1), e(Effect.RESISTANCE, 10, 0), e(Effect.NAUSEA, 300, 0));
		Drink drink = BoozeRule.drink(new Booze(1, 10, 6, 6, 4, 0), current, new Random(3));
		assertEquals(0, drink.food());
		assertEquals(0.90000004f, drink.saturationModifier());
		assertEquals(List.of(e(Effect.MINING_FATIGUE, 2500, 5), e(Effect.STRENGTH, 4400, 3), e(Effect.SLOWNESS, 2450, 2),
				e(Effect.RESISTANCE, 2410, 1), e(Effect.NAUSEA, 2700, 0), e(Effect.INSTANT_DAMAGE, 1, 2)),
				drink.effects());
	}

	@Test
	void amplifyCapsTheExtraDuration() {
		assertEquals(e(Effect.NAUSEA, 20000, 0), BoozeRule.amplify(e(Effect.NAUSEA, 20000, 0), Effect.NAUSEA, 0, 0.4f, 300));
		assertEquals(e(Effect.NAUSEA, 401, 0), BoozeRule.amplify(e(Effect.NAUSEA, 101, 0), Effect.NAUSEA, 0, 0.75f, 300));
		assertEquals(e(Effect.RESISTANCE, 2950, 2),
				BoozeRule.amplify(e(Effect.RESISTANCE, 2900, 2), Effect.RESISTANCE, 2, 2.0f, 600));
		assertEquals(e(Effect.STRENGTH, 300, 0), BoozeRule.amplify(null, Effect.STRENGTH, 5, 2.0f, 300));
	}

	@Test
	void finishedRum() {
		Drink first = BoozeRule.drink(new Booze(2, 10, 0, 0, 0, 100), List.of(), new Random(0));
		assertEquals(0, first.food());
		assertEquals(List.of(e(Effect.FIRE_RESISTANCE, 600, 0), e(Effect.RESISTANCE, 600, 0)), first.effects());
		Drink third = BoozeRule.drink(new Booze(2, 10, 0, 0, 0, 100), List.of(e(Effect.RESISTANCE, 100, 1)),
				new Random(0));
		assertEquals(List.of(e(Effect.FIRE_RESISTANCE, 600, 0), e(Effect.RESISTANCE, 700, 2),
				e(Effect.BLINDNESS, 600, 0), e(Effect.NAUSEA, 600, 0)), third.effects());
	}

	@Test
	void unfinishedRumAndTooMuchBrewAreTheBlackStuff() {
		assertEquals(List.of(), BoozeRule.drink(new Booze(2, 10, 0, 0, 0, 99), List.of(), new Random(0)).effects());
		assertEquals(List.of(e(Effect.POISON, 2400, 0)),
				BoozeRule.drink(new Booze(1, 10, 4, 0, 5, 0), List.of(), new Random(1)).effects());
		Drink black = BoozeRule.drink(new Booze(1, 10, 4, 0, 5, 0), List.of(), new Random(1));
		assertEquals(0, black.food());
	}

	@Test
	void theSixOutcomesOfTheBlackStuff() {
		assertEquals(List.of(), BoozeRule.blackStuff(new Random(0)));
		assertEquals(List.of(e(Effect.NAUSEA, 1200, 0)), BoozeRule.blackStuff(new Random(6)));
		assertEquals(List.of(e(Effect.BLINDNESS, 2400, 0)), BoozeRule.blackStuff(new Random(3)));
		assertEquals(List.of(e(Effect.POISON, 2400, 0)), BoozeRule.blackStuff(new Random(1)));
		assertEquals(List.of(e(Effect.POISON, 200, 2)), BoozeRule.blackStuff(new Random(2)));
		assertEquals(List.of(e(Effect.INSTANT_DAMAGE, 1, 2)), BoozeRule.blackStuff(new Random(14)));
	}

	@Test
	void anEmptyMugDoesNothing() {
		Drink drink = BoozeRule.drink(Booze.EMPTY, List.of(), new Random(0));
		assertEquals(new Drink(0, 0.0f, List.of()), drink);
	}
}
