package com.goodoldtimes.ee2.stone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.goodoldtimes.ee2.stone.MobTransmuteRule.Outcome;

/** What the stone's projectile makes of each mob, against the tables of the original. */
class MobTransmuteRuleTest {
	/** Mob, nether, first and last roll, what it becomes at both; an empty result is no change. */
	@ParameterizedTest
	@CsvSource({
			// Peaceful; an ocelot meets its own row only at the end.
			"ocelot, false, 0, 9, wolf",
			"ocelot, false, 10, 29, chicken",
			"ocelot, false, 30, 49, cow",
			"ocelot, false, 50, 69, pig",
			"ocelot, false, 70, 89, sheep",
			"ocelot, false, 90, 93, villager",
			"ocelot, false, 94, 96, mooshroom",
			"ocelot, false, 97, 99,",
			"pig, false, 97, 99, ocelot",
			"pig, true, 0, 9, wolf",
			// Hostile in the overworld and in the End.
			"silverfish, false, 0, 14, creeper",
			"silverfish, false, 15, 29, skeleton",
			"silverfish, false, 30, 44, spider",
			"silverfish, false, 45, 59, zombie",
			"silverfish, false, 60, 74, slime",
			"silverfish, false, 75, 89, enderman",
			"silverfish, false, 90, 99, cave_spider",
			// Hostile in the Nether.
			"silverfish, true, 0, 49, zombified_piglin",
			"silverfish, true, 50, 79, ghast",
			"silverfish, true, 80, 94, magma_cube",
			"silverfish, true, 95, 99, blaze",
			// Its own kind: the next row, and nothing at the last one.
			"wolf, false, 0, 29, chicken",
			"chicken, false, 10, 49, cow",
			"cow, false, 30, 69, pig",
			"pig, false, 50, 89, sheep",
			"sheep, false, 70, 93, villager",
			"villager, false, 90, 96, mooshroom",
			"mooshroom, false, 94, 99, ocelot",
			"creeper, false, 0, 29, skeleton",
			"skeleton, false, 15, 44, spider",
			"spider, false, 30, 59, zombie",
			"spider, false, 90, 99, cave_spider",
			"zombie, false, 45, 74, slime",
			"slime, false, 60, 89, enderman",
			"enderman, false, 75, 99, cave_spider",
			"cave_spider, false, 90, 99,",
			"zombified_piglin, true, 0, 79, ghast",
			"ghast, true, 50, 94, magma_cube",
			"magma_cube, true, 80, 99, blaze",
			"blaze, true, 95, 99,",
			// The kin of 1.2.5: a mooshroom is a cow, but a cow is no mooshroom.
			"mooshroom, false, 30, 69, pig",
			"cow, false, 94, 96, mooshroom",
			"cave_spider, false, 30, 59, zombie",
			"magma_cube, false, 60, 89, enderman",
			"slime, true, 80, 94, magma_cube",
			"zombified_piglin, false, 45, 74, slime",
			"zombie, true, 0, 49, zombified_piglin",
			"cat, false, 97, 99,",
			"cat, false, 0, 9, wolf"})
	void eachRollGivesTheMobOfItsRow(String mob, boolean nether, int first, int last, String becomes) {
		for (int roll : new int[] {first, last}) {
			Outcome outcome = MobTransmuteRule.pick("minecraft:" + mob, nether, roll, 0);
			assertEquals(becomes == null ? null : "minecraft:" + becomes, outcome == null ? null : outcome.mob(), mob + " at " + roll);
			assertEquals(outcome == null ? 0 : 1, outcome == null ? 0 : outcome.price(), "price");
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"iron_golem", "squid", "ender_dragon", "horse", "husk", "drowned", "zombie_villager", "bogged", "wither_skeleton", "player"})
	void anyOtherMobStays(String mob) {
		for (int roll = 0; roll < MobTransmuteRule.ROLLS; roll++) {
			assertNull(MobTransmuteRule.pick("minecraft:" + mob, false, roll, 0));
			assertNull(MobTransmuteRule.pick("minecraft:" + mob, true, roll, 0));
		}
	}

	@Test
	void aSnowGolemBecomesAnIronGolemForTwentyFourUnits() {
		for (int roll = 0; roll < MobTransmuteRule.ROLLS; roll++) {
			assertEquals(new Outcome("minecraft:iron_golem", 0, 24), MobTransmuteRule.pick("minecraft:snow_golem", roll % 2 == 0, roll, 0));
		}
	}

	@Test
	void coloursAndSizesComeOutEquallyOften() {
		assertEquals(Map.of(1, 16, 2, 16, 4, 16), details("minecraft:zombie", false, 60));
		assertEquals(Map.of(1, 16, 2, 16, 4, 16), details("minecraft:zombie", true, 80));
		Map<Integer, Integer> colours = details("minecraft:cow", false, 70);
		assertEquals(16, colours.size());
		colours.forEach((colour, times) -> assertEquals(3, times, "colour " + colour));
		assertEquals(Map.of(0, 48), details("minecraft:cow", false, 0));
	}

	private static Map<Integer, Integer> details(String mob, boolean nether, int roll) {
		Map<Integer, Integer> times = new TreeMap<>();
		for (int extra = 0; extra < MobTransmuteRule.EXTRA_ROLLS; extra++) {
			Outcome outcome = MobTransmuteRule.pick(mob, nether, roll, extra);
			assertNotNull(outcome);
			times.merge(outcome.detail(), 1, Integer::sum);
		}
		return times;
	}
}
