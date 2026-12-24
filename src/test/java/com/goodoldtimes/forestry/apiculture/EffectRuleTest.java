package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.apiculture.BreedingRuleTest.ScriptedRolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.EffectRule.Effect;
import com.goodoldtimes.forestry.apiculture.EffectRule.Kind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EffectRuleTest {
	/** Writes down what fires and when; a fuse is lit with {@code force}. */
	private static final class Log implements EffectRule.Fire {
		private final List<String> lines = new ArrayList<>();
		private int force;
		private int tick;

		@Override
		public int fire(Effect effect) {
			lines.add(tick + " " + effect.id());
			return force;
		}

		@Override
		public void explode(int force) {
			lines.add(tick + " explodes " + force);
		}
	}

	private static int[] run(Log log, int[] state, int ticks, String active, String inactive) {
		for (int i = 0; i < ticks; i++) {
			log.tick++;
			state = EffectRule.tick(active, inactive, state, log);
		}
		return state;
	}

	private static List<String> fired(int ticks, String active, String inactive) {
		Log log = new Log();
		run(log, new int[EffectRule.STATE], ticks, active, inactive);
		return log.lines;
	}

	private static Effect effect(String id) {
		return EffectRule.EFFECTS.get(id);
	}

	private static List<Integer> byPieces(IntUnaryOperator value) {
		return IntStream.rangeClosed(0, 4).map(value).boxed().toList();
	}

	@ParameterizedTest
	@CsvSource({
		"effect_none, 0, false, NOTHING",
		"effect_festive_easter, 0, false, NOTHING",
		"effect_aggressive, 40, false, HURT_LIVING",
		"effect_heroic, 40, false, HURT_MONSTERS",
		"effect_misanthrope, 20, false, HURT_PLAYERS",
		"effect_beatific, 200, false, REGENERATE",
		"effect_miasmic, 50, false, POISON",
		"effect_exploration, 40, false, GIVE_EXPERIENCE",
		"effect_glacial, 200, false, FREEZE_WATER",
		"effect_radioactive, 40, true, RADIATE",
		"effect_creeper, 20, true, LIGHT_FUSE",
		"effect_ignition, 20, true, IGNITE"})
	void eachEffect(String id, int interval, boolean combinable, Kind kind) {
		assertEquals(new Effect(id, interval, combinable, kind), effect(id));
		assertEquals(12, EffectRule.EFFECTS.size());
	}

	@ParameterizedTest
	@CsvSource({
		"effect_aggressive, 40", "effect_heroic, 40", "effect_misanthrope, 20", "effect_beatific, 200", "effect_miasmic, 50",
		"effect_exploration, 40", "effect_glacial, 200", "effect_radioactive, 40", "effect_creeper, 20", "effect_ignition, 20"})
	void firesAtTheEndOfEachInterval(String id, int interval) {
		assertEquals(List.of(interval + " " + id, 2 * interval + " " + id), fired(3 * interval - 1, id, "effect_none"));
	}

	@Test
	void theTwoThatDoNothingNeverFire() {
		assertEquals(List.of(), fired(1000, "effect_none", "effect_none"));
		assertEquals(List.of(), fired(1000, "effect_festive_easter", "effect_none"));
	}

	@Test
	void theInactiveOneRunsOnlyWhenBothAreCombinable() {
		assertEquals(List.of("20 effect_creeper", "20 effect_creeper"), fired(20, "effect_creeper", "effect_creeper"));
		assertEquals(List.of("20 effect_ignition", "20 effect_ignition"), fired(20, "effect_ignition", "effect_ignition"));
		assertEquals(List.of("20 effect_ignition", "40 effect_radioactive", "40 effect_ignition"),
				fired(40, "effect_radioactive", "effect_ignition"));
		assertEquals(List.of("40 effect_aggressive"), fired(40, "effect_aggressive", "effect_aggressive"));
		assertEquals(List.of("40 effect_radioactive"), fired(40, "effect_radioactive", "effect_aggressive"));
		assertEquals(List.of("40 effect_aggressive"), fired(40, "effect_aggressive", "effect_radioactive"));
	}

	@Test
	void eachOfTheTwoKeepsItsOwnCount() {
		Log log = new Log();
		int[] before = {39, 0, 0, 0, 5, 0, 0, 0};
		int[] after = run(log, before, 1, "effect_radioactive", "effect_ignition");
		assertEquals(List.of("1 effect_radioactive"), log.lines);
		assertArrayEquals(new int[] {0, 0, 0, 0, 6, 0, 0, 0}, after);
		assertArrayEquals(new int[] {39, 0, 0, 0, 5, 0, 0, 0}, before, "the state given is left as it is");
	}

	/** Two creepers that light both fuses: every number of the state is read and written. */
	@ParameterizedTest
	@ValueSource(ints = {0, 2, 8})
	void aStateOfAnyLengthIsTaken(int length) {
		Log log = new Log();
		log.force = 8;
		assertArrayEquals(new int[] {0, 2, 8, 0, 0, 2, 8, 0}, run(log, new int[length], 20, "effect_creeper", "effect_creeper"));
		assertEquals(EffectRule.STATE, run(log, new int[length], 1, "effect_none", "effect_none").length);
	}

	/** What a short state does say still counts. */
	@Test
	void aShortStateKeepsItsNumbers() {
		assertArrayEquals(new int[] {6, 1, 0, 0, 1, 0, 0, 0}, run(new Log(), new int[] {5, 1}, 1, "effect_creeper", "effect_creeper"));
	}

	@Test
	void theFuseBurnsForTwoIntervals() {
		Log log = new Log();
		log.force = 8;
		int[] state = run(log, new int[EffectRule.STATE], 20, "effect_creeper", "effect_none");
		assertArrayEquals(new int[] {0, 2, 8, 0, 0, 0, 0, 0}, state);
		log.force = 0;
		state = run(log, state, 60, "effect_creeper", "effect_none");
		// no player is looked at while it burns
		assertEquals(List.of("20 effect_creeper", "60 explodes 8", "80 effect_creeper"), log.lines);
		assertArrayEquals(new int[] {0, 0, 8, 0, 0, 0, 0, 0}, state);
	}

	@ParameterizedTest
	@ValueSource(strings = {"effect_none", "effect_festive_easter"})
	void aBeeWithNoEffectPutsOutTheFuse(String none) {
		Log log = new Log();
		int[] state = run(log, new int[] {7, 2, 8, 0, 3, 1, 6, 0}, 1, none, "effect_creeper");
		assertArrayEquals(new int[] {0, 0, 0, 0, 3, 1, 6, 0}, state);
		run(log, state, 60, "effect_creeper", none);
		assertEquals(List.of("21 effect_creeper", "41 effect_creeper", "61 effect_creeper"), log.lines, "no explosion");
	}

	@Test
	void theArmourHoldsBackTheDamage() {
		for (String id : List.of("effect_aggressive", "effect_misanthrope", "effect_radioactive")) {
			assertEquals(List.of(4, 3, 2, 1, 0), byPieces(pieces -> EffectRule.damage(effect(id), pieces)), id);
		}
		assertEquals(List.of(2, 2, 2, 2, 2), byPieces(pieces -> EffectRule.damage(effect("effect_heroic"), pieces)));
		assertEquals(List.of(0, 0, 0, 0, 0), byPieces(pieces -> EffectRule.damage(effect("effect_beatific"), pieces)));
	}

	@Test
	void theArmourHoldsBackTheChanceAndWhatFollows() {
		assertEquals(List.of(50, 35, 20, 5, 0), byPieces(pieces -> EffectRule.chance(effect("effect_creeper"), pieces)));
		assertEquals(List.of(50, 35, 20, 5, 0), byPieces(pieces -> EffectRule.chance(effect("effect_ignition"), pieces)));
		assertEquals(List.of(50, 50, 50, 50, 0), byPieces(pieces -> EffectRule.chance(effect("effect_miasmic"), pieces)));
		assertEquals(List.of(2000, 1400, 800, 400, 0), byPieces(EffectRule::poisonTicks));
		assertEquals(List.of(500, 350, 200, 50, 0), byPieces(EffectRule::fireSeconds));
		assertEquals(1000, EffectRule.CHANCE_BOUND);
	}

	@Test
	void theRollMustBeBelowTheChance() {
		ScriptedRolls rolls = new ScriptedRolls().numbers(49, 50, 0);
		assertTrue(EffectRule.takesHold(effect("effect_ignition"), 0, rolls));
		assertFalse(EffectRule.takesHold(effect("effect_ignition"), 0, rolls));
		assertFalse(EffectRule.takesHold(effect("effect_ignition"), 4, rolls), "a whole suit, at the lowest roll");
		assertEquals(List.of(1000, 1000, 1000), rolls.bounds());
	}

	@Test
	void theForceOfTheExplosionByPieces() {
		for (int pieces = 0; pieces < 4; pieces++) {
			assertEquals(List.of(12, 10, 8, 6).get(pieces), lightFuse(List.of(pieces), 0));
		}
		assertEquals(0, lightFuse(List.of(4), 0), "a whole suit lights nothing");
		assertEquals(0, lightFuse(List.of(0), 50), "a roll that misses");
		assertEquals(0, lightFuse(List.of()));
	}

	@Test
	void theLastPlayerGivesTheForce() {
		assertEquals(6, lightFuse(List.of(0, 3), 0, 999));
		assertEquals(12, lightFuse(List.of(3, 4), 0, 0));
	}

	@Test
	void eachPlayerWhoLightsItHisses() {
		int[] hisses = {0};
		EffectRule.lightFuse(effect("effect_creeper"), List.of(0, 0, 0), new ScriptedRolls().numbers(0, 999, 0), () -> hisses[0]++);
		assertEquals(2, hisses[0]);
	}

	private static int lightFuse(List<Integer> pieces, int... rolls) {
		return EffectRule.lightFuse(effect("effect_creeper"), pieces, new ScriptedRolls().numbers(rolls), () -> { });
	}

	@Test
	void onlyTheRadioactiveOneReachesTwiceAsFar() {
		int[] territory = {9, 3, 11};
		for (Effect effect : EffectRule.EFFECTS.values()) {
			int[] area = effect.id().equals("effect_radioactive") ? new int[] {18, 6, 22} : territory;
			assertArrayEquals(area, EffectRule.area(effect, territory), effect.id());
		}
	}

	@Test
	void theOtherNumbers() {
		assertEquals(100, EffectRule.REGENERATION_TICKS);
		assertEquals(1, EffectRule.REGENERATION_AMPLIFIER);
		assertEquals(2, EffectRule.EXPERIENCE);
		assertEquals(10, EffectRule.FREEZE_TRIES);
		assertEquals(20, EffectRule.DESTROY_TRIES);
	}

	@Test
	void waterFreezesInTheColdAndTheNormal() {
		for (Temperature temperature : List.of(Temperature.ICY, Temperature.COLD, Temperature.NORMAL)) {
			assertTrue(EffectRule.freezesAt(temperature), temperature.name());
		}
		for (Temperature temperature : List.of(Temperature.WARM, Temperature.HOT, Temperature.HELLISH)) {
			assertFalse(EffectRule.freezesAt(temperature), temperature.name());
		}
		assertTrue(EffectRule.freezesAt(null));
	}

	@Test
	void radiationSparesTheColumnOfTheApiaryFromHerDown() {
		assertTrue(EffectRule.spares(0, 0, 0));
		assertTrue(EffectRule.spares(0, -1, 0));
		assertFalse(EffectRule.spares(0, 1, 0));
		assertFalse(EffectRule.spares(1, 0, 0));
		assertFalse(EffectRule.spares(0, -1, 1));
	}

	@ParameterizedTest
	@ValueSource(strings = {"aggressive", "speed_fast", ""})
	void anythingElseIsRefused(String id) {
		assertThrows(IllegalArgumentException.class, () -> EffectRule.tick(id, "effect_none", new int[8], new Log()));
	}
}
