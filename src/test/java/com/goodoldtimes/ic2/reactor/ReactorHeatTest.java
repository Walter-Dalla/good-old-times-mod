package com.goodoldtimes.ic2.reactor;

import static com.goodoldtimes.ic2.reactor.ReactorFakes.damage;
import static com.goodoldtimes.ic2.reactor.ReactorFakes.reactor;
import static com.goodoldtimes.ic2.reactor.ReactorHeat.Effect.BURN;
import static com.goodoldtimes.ic2.reactor.ReactorHeat.Effect.EVAPORATE;
import static com.goodoldtimes.ic2.reactor.ReactorHeat.Effect.EXPLODE;
import static com.goodoldtimes.ic2.reactor.ReactorHeat.Effect.FIRE;
import static com.goodoldtimes.ic2.reactor.ReactorHeat.Effect.RADIATION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.ic2.reactor.ReactorFakes.Rolls;
import com.goodoldtimes.ic2.reactor.ReactorHeat.Effect;

/** Hull heat: outside cooling, the limit, the effects and the order of a reactor tick. */
class ReactorHeatTest {
	@ParameterizedTest
	@CsvSource({
			"0, 0, 0, 0, 0, 1",
			"0, 0, 26, 0, 0, 7",
			"6, 0, 20, 0, 0, 18",
			"0, 8, 18, 0, 0, 13",
			"0, 0, 5, 3, 0, 1",
			"1, 0, 1, 4, 0, 2",
			"0, 0, 20, 0, 3, 0",
			"2, 3, 10, 1, 1, 7" })
	void outsideCooling(int chambers, int water, int air, int fire, int lava, int expected) {
		assertEquals(expected, ReactorHeat.outsideCooling(chambers, water, air, fire, lava));
	}

	@ParameterizedTest
	@CsvSource({ "3, 0, 10000", "4, 0, 11000", "9, 0, 16000", "9, 10, 17000", "5, 3, 12300" })
	void maxHeat(int size, int platings, int expected) {
		assertEquals(expected, ReactorHeat.maxHeat(size, platings));
	}

	@ParameterizedTest
	@CsvSource({ "0, 0, 10", "5, 2, 23", "20, 0, 45", "0, 20, -10" })
	void explosionPower(int cells, int platings, float expected) {
		assertEquals(expected, ReactorHeat.explosionPower(cells, platings, ReactorHeat.EXPLOSION_CAP));
	}

	private static Set<Effect> effects(int heat, int maxHeat, float... rolls) {
		Rolls random = new Rolls(rolls);
		Set<Effect> effects = ReactorHeat.effects(heat, maxHeat, random);
		assertEquals(rolls.length, random.used, "rolls drawn");
		return effects;
	}

	@Test
	void nothingBelowFourThousandEvenNearTheLimit() {
		assertEquals(Set.of(), effects(3999, 4000));
	}

	@Test
	void explodesAtTheLimit() {
		assertEquals(Set.of(EXPLODE), effects(10000, 10000));
		assertEquals(Set.of(EXPLODE), effects(4000, 4000));
	}

	@Test
	void belowFortyPercentNothing() {
		assertEquals(Set.of(), effects(4000, 10001));
	}

	@Test
	void burnFromFortyPercent() {
		assertEquals(Set.of(BURN), effects(4000, 10000, 0.0F));
		assertEquals(Set.of(), effects(4000, 10000, 0.01F));
		assertEquals(Set.of(BURN), effects(4500, 10000, 0.07F));
		assertEquals(Set.of(), effects(4500, 10000, 0.08F));
	}

	@Test
	void evaporateFromFiftyPercent() {
		assertEquals(Set.of(), effects(4999, 10000, 0.99F));
		assertEquals(Set.of(EVAPORATE, BURN), effects(5000, 10000, 0.14F));
		assertEquals(Set.of(EVAPORATE), effects(5000, 10000, 0.15F));
	}

	@Test
	void radiationFromSeventyPercent() {
		assertEquals(Set.of(EVAPORATE), effects(6999, 10000, 0.99F));
		assertEquals(Set.of(RADIATION, EVAPORATE), effects(7000, 10000, 0.99F));
	}

	@Test
	void fireFromEightyFivePercentRolledBeforeBurn() {
		assertEquals(Set.of(RADIATION, EVAPORATE), effects(8499, 10000, 0.99F));
		assertEquals(Set.of(FIRE, RADIATION, EVAPORATE), effects(8500, 10000, 0.6F, 0.99F));
		assertEquals(Set.of(RADIATION, EVAPORATE, BURN), effects(8500, 10000, 0.61F, 0.5F));
		assertEquals(EnumSet.allOf(Effect.class).size() - 1, effects(9000, 10000, 0.79F, 0.74F).size());
		assertEquals(Set.of(RADIATION, EVAPORATE), effects(9000, 10000, 0.8F, 0.75F));
	}

	@Test
	void tickOrderWithALoneCell() {
		ReactorRule rule = reactor(1, "U");
		int[] heats = { 10, 15, 20 };
		for (int heat : heats) {
			ReactorRule.Tick tick = rule.tick(5, true);
			assertEquals(heat, rule.heat());
			assertEquals(10, rule.output());
			assertEquals(Set.of(), tick.effects());
		}
		assertEquals(3, damage(rule, 0, 0));
	}

	@ParameterizedTest
	@CsvSource({ "100, 80", "10, 10" })
	void outsideCoolingNeverBelowZero(int heat, int expected) {
		ReactorRule rule = reactor(1, "U");
		rule.setHeat(heat);
		rule.tick(30, true);
		assertEquals(expected, rule.heat());
	}

	@Test
	void throwsOutWhatDoesNotFitAndEmptiesSpentStacks() {
		ReactorRule rule = reactor(1, "C....U", ".....P");
		rule.grid().get(0, 0).setCount(0);
		rule.setSize(4);
		ReactorRule.Tick tick = rule.tick(0, true);
		List<ReactorGrid.Cell> out = tick.thrownOut();
		assertEquals(2, out.size());
		assertTrue(out.get(0).is(ReactorPart.URANIUM_CELL));
		assertTrue(out.get(1).is(ReactorPart.REACTOR_PLATING));
		assertNull(rule.grid().get(0, 0));
		assertNull(rule.grid().get(5, 0));
		assertNull(rule.grid().get(5, 1));
		assertEquals(0, rule.output());
	}

	@Test
	void hotReactorOverFourTicks() {
		ReactorRule rule = reactor(3, "UUP", "CUC");
		rule.setHeat(9500);
		List<Set<Effect>> expected = List.of(Set.of(EVAPORATE), Set.of(EVAPORATE), Set.of(EVAPORATE, BURN),
				Set.of(EVAPORATE));
		for (Set<Effect> effects : expected) {
			assertEquals(effects, rule.tick(7, true).effects());
			assertEquals(70, rule.output());
		}
		assertEquals(9472, rule.heat());
		assertEquals(108, damage(rule, 0, 1));
		assertEquals(148, damage(rule, 2, 1));
		assertEquals(0, damage(rule, 2, 0));
		assertEquals(4, damage(rule, 1, 1));
	}

	@Test
	void smallHotReactorRollsEveryEffect() {
		ReactorRule rule = reactor(3, "UUP", "CUC");
		rule.setSize(3);
		rule.setHeat(9500);
		assertEquals(Set.of(FIRE, RADIATION, EVAPORATE, BURN), rule.tick(7, true).effects());
		assertEquals(9493, rule.heat());
	}

	@Test
	void explosionStopsTheTick() {
		ReactorRule rule = reactor(1, "U");
		rule.setSize(3);
		rule.setHeat(10007);
		ReactorRule.Tick tick = rule.tick(7, true);
		assertEquals(Set.of(EXPLODE), tick.effects());
		assertEquals(10000, rule.heat());
		assertEquals(0, damage(rule, 0, 0));
		assertEquals(0, rule.output());
	}

	@Test
	void limitAndPowerOfTheGrid() {
		ReactorRule rule = reactor(1, "UUPU", "PP.U");
		rule.setSize(3);
		assertEquals(10300, rule.maxHeat());
		assertEquals(13.0F, rule.explosionPower());
		rule.setSize(4);
		assertEquals(11300, rule.maxHeat());
		assertEquals(19.0F, rule.explosionPower());
	}

	@Test
	void activeFromAThousandHeatOrWithOutput() {
		ReactorRule rule = reactor(1);
		assertFalse(rule.active());
		rule.setHeat(1000);
		assertTrue(rule.active());
		rule.setHeat(999);
		rule.setOutput(10);
		assertTrue(rule.active());
		assertEquals(2400, ReactorRule.MAX_OUTPUT);
	}
}
