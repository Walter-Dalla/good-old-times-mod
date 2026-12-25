package com.goodoldtimes.ee2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** The numbers come from the original's own tick, run by the oracle case {@code ee2-furnace}. */
class FurnaceRuleTest {
	private static final Map<String, String> PRODUCTS = Map.of("cobblestone", "stone", "iron_ore", "iron_ingot", "gold_ore", "gold_ingot");

	private record Stack(String id, int count) {
	}

	private static final class Bench implements FurnaceRule.Furnace<Stack> {
		final FurnaceLevel level;
		final Stack[] slots;
		final FurnaceRule<Stack> rule;
		final List<Stack> pushed = new ArrayList<>();
		boolean chest;
		boolean coin;
		int kleinEmc;

		Bench(FurnaceLevel level) {
			this.level = level;
			slots = new Stack[level.slots()];
			rule = new FurnaceRule<>(level, this);
		}

		void ticks(int count) {
			for (int i = 0; i < count; i++) {
				rule.tick(1);
			}
		}

		int made(String id) {
			int made = 0;
			for (int slot = level.firstOutput(); slot <= level.lastOutput(); slot++) {
				made += slots[slot] != null && slots[slot].id().equals(id) ? slots[slot].count() : 0;
			}
			return made;
		}

		@Override
		public Stack get(int slot) {
			return slots[slot];
		}

		@Override
		public void set(int slot, Stack stack) {
			slots[slot] = stack;
		}

		@Override
		public int count(Stack stack) {
			return stack.count();
		}

		@Override
		public int maxCount(Stack stack) {
			return 64;
		}

		@Override
		public Stack withCount(Stack stack, int count) {
			return new Stack(stack.id(), count);
		}

		@Override
		public boolean same(Stack one, Stack other) {
			return one.id().equals(other.id());
		}

		@Override
		public Stack result(Stack input) {
			String product = PRODUCTS.get(input.id());
			return product == null ? null : new Stack(product, 1);
		}

		@Override
		public boolean isOre(Stack input) {
			return input.id().endsWith("_ore");
		}

		@Override
		public Stack remainder(Stack stack) {
			return stack.id().equals("minecraft:lava_bucket") ? new Stack("minecraft:bucket", 1) : null;
		}

		@Override
		public boolean isKleinStar(Stack stack) {
			return stack.id().equals("star");
		}

		@Override
		public boolean payKlein(int emc) {
			if (kleinEmc < emc) {
				return false;
			}
			kleinEmc -= emc;
			return true;
		}

		@Override
		public int fuelTime(Stack stack) {
			return FurnaceRule.fuelTime(stack.id(), false, false);
		}

		@Override
		public boolean push(Stack stack) {
			if (chest) {
				pushed.add(stack);
			}
			return chest;
		}

		@Override
		public boolean coin() {
			return coin;
		}
	}

	private static Bench smelting(FurnaceLevel level, String input, int count) {
		Bench bench = new Bench(level);
		bench.slots[0] = new Stack("minecraft:coal", 1);
		bench.slots[1] = new Stack(input, count);
		return bench;
	}

	@Test
	void theFurnacesHaveNineteenAndTwentySevenSlots() {
		assertEquals(19, FurnaceLevel.DARK_MATTER.slots());
		assertEquals(27, FurnaceLevel.RED_MATTER.slots());
		assertEquals(10, FurnaceLevel.DARK_MATTER.firstOutput());
		assertEquals(18, FurnaceLevel.DARK_MATTER.lastOutput());
		assertEquals(14, FurnaceLevel.RED_MATTER.firstOutput());
		assertEquals(26, FurnaceLevel.RED_MATTER.lastOutput());
	}

	@Test
	void anItemTakesNineTicksOrThree() {
		for (FurnaceLevel level : FurnaceLevel.values()) {
			Bench bench = smelting(level, "cobblestone", 10);
			bench.ticks(level.ticks() - 1);
			assertEquals(0, bench.made("stone"));
			bench.ticks(1);
			assertEquals(1, bench.made("stone"));
			bench.ticks(level.ticks() * 2);
			assertEquals(3, bench.made("stone"));
		}
		assertEquals(9, FurnaceLevel.DARK_MATTER.ticks());
		assertEquals(3, FurnaceLevel.RED_MATTER.ticks());
	}

	@Test
	void oneCoalSmeltsFortyFourItemsInBoth() {
		for (FurnaceLevel level : FurnaceLevel.values()) {
			Bench bench = smelting(level, "cobblestone", 64);
			bench.ticks(1000);
			assertEquals(44, bench.made("stone"));
			assertEquals(20, bench.slots[1].count());
		}
	}

	@Test
	void theFuelTable() {
		assertEquals(300, FurnaceRule.fuelTime("minecraft:oak_planks", true, false));
		assertEquals(100, FurnaceRule.fuelTime("minecraft:oak_sapling", false, true));
		assertEquals(100, FurnaceRule.fuelTime("minecraft:stick", false, false));
		assertEquals(6400, FurnaceRule.fuelTime("minecraft:coal", false, false));
		assertEquals(6400, FurnaceRule.fuelTime("minecraft:charcoal", false, false));
		assertEquals(3200, FurnaceRule.fuelTime("minecraft:lava_bucket", false, false));
		assertEquals(25_600, FurnaceRule.fuelTime("good-old-times:alchemical_coal", false, false));
		assertEquals(102_400, FurnaceRule.fuelTime("good-old-times:mobius_fuel", false, false));
		assertEquals(409_600, FurnaceRule.fuelTime("good-old-times:aeternalis_fuel", false, false));
		assertEquals(0, FurnaceRule.fuelTime("minecraft:blaze_rod", false, false));
	}

	@Test
	void aKleinStarPaysThirtyTwoEmcAndStays() {
		Bench bench = smelting(FurnaceLevel.DARK_MATTER, "cobblestone", 64);
		bench.slots[0] = new Stack("star", 1);
		bench.kleinEmc = 64;
		bench.ticks(1);
		assertEquals(32, bench.kleinEmc);
		assertEquals(100, bench.rule.burnTime());
		bench.ticks(1000);
		assertEquals(0, bench.kleinEmc);
		assertEquals(22, bench.made("stone"));
		assertEquals(new Stack("star", 1), bench.slots[0]);
	}

	@Test
	void theFireEndsWithTheInput() {
		Bench bench = smelting(FurnaceLevel.DARK_MATTER, "cobblestone", 1);
		bench.ticks(9);
		assertEquals(392, bench.rule.burnTime());
		bench.ticks(1);
		assertEquals(0, bench.rule.burnTime());
		assertEquals(0, bench.rule.cookTime());
		assertNull(bench.slots[0]);
	}

	@Test
	void anOreGivesOneMoreAlwaysInTheRedMatterFurnaceAndByADrawInTheOther() {
		Bench red = smelting(FurnaceLevel.RED_MATTER, "iron_ore", 1);
		red.ticks(3);
		assertEquals(2, red.made("iron_ingot"));
		Bench dark = smelting(FurnaceLevel.DARK_MATTER, "iron_ore", 2);
		dark.ticks(9);
		assertEquals(1, dark.made("iron_ingot"));
		dark.coin = true;
		dark.ticks(9);
		assertEquals(3, dark.made("iron_ingot"));
	}

	@Test
	void energyAloneNeedsMoreThanOneUnitPerTick() {
		int[][] expected = {{0, 100, 100}, {0, 300, 300}};
		for (FurnaceLevel level : FurnaceLevel.values()) {
			for (int fed = 1; fed <= 3; fed++) {
				Bench bench = new Bench(level);
				int made = 0;
				for (int tick = 0; tick < 900; tick++) {
					bench.slots[1] = new Stack("cobblestone", 1);
					assertTrue(bench.rule.receive(fed, false));
					bench.ticks(1);
					made += bench.slots[1] == null ? 1 : 0;
				}
				assertEquals(expected[level.ordinal()][fed - 1], made, level + " fed " + fed);
			}
		}
	}

	@Test
	void energyIsRefusedWithNothingToSmelt() {
		Bench bench = new Bench(FurnaceLevel.DARK_MATTER);
		assertFalse(bench.rule.receive(5, false));
		assertEquals(0, bench.rule.burnTime());
		bench.slots[3] = new Stack("cobblestone", 1);
		assertTrue(bench.rule.receive(5, true));
		assertEquals(0, bench.rule.burnTime());
		assertTrue(bench.rule.receive(5, false));
		assertEquals(5, bench.rule.burnTime());
	}

	@Test
	void aFullOutputGoesToTheChestOrToTheNextSlot() {
		for (boolean chest : new boolean[] {true, false}) {
			Bench bench = smelting(FurnaceLevel.DARK_MATTER, "cobblestone", 1);
			bench.slots[10] = new Stack("stone", 63);
			bench.chest = chest;
			bench.ticks(9);
			assertNull(bench.slots[10]);
			assertEquals(chest ? List.of(new Stack("stone", 64)) : List.of(), bench.pushed);
			assertEquals(chest ? null : new Stack("stone", 64), bench.slots[11]);
		}
	}

	@Test
	void anInputIsNotSpentWithNoRoomForItsProduct() {
		Bench bench = smelting(FurnaceLevel.DARK_MATTER, "cobblestone", 1);
		bench.slots[10] = new Stack("iron_ingot", 5);
		for (int slot = 11; slot <= 18; slot++) {
			bench.slots[slot] = new Stack("gold_ingot", 64);
		}
		bench.ticks(50);
		assertEquals(new Stack("cobblestone", 1), bench.slots[1]);
		assertEquals(new Stack("minecraft:coal", 1), bench.slots[0]);
	}

	@Test
	void aBucketStaysOfTheLavaBucketAndAStackIsNotCut() {
		Bench bench = smelting(FurnaceLevel.DARK_MATTER, "cobblestone", 5);
		bench.slots[0] = new Stack("minecraft:lava_bucket", 1);
		bench.ticks(1);
		assertEquals(new Stack("minecraft:bucket", 1), bench.slots[0]);
		assertEquals(200, bench.rule.burnTime());
		bench = smelting(FurnaceLevel.DARK_MATTER, "cobblestone", 5);
		bench.slots[0] = new Stack("minecraft:lava_bucket", 3);
		bench.ticks(1);
		assertEquals(new Stack("minecraft:lava_bucket", 2), bench.slots[0]);
	}
}
