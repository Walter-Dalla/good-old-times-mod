package com.goodoldtimes.ee2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

/** The numbers come from the original's own tick, run by the oracle case {@code ee2-condenser}. */
class CondenserRuleTest {
	private static final Map<String, Integer> VALUES = Map.of("cobblestone", 1, "iron_ingot", 256, "gold_ingot", 2048, "chest", 64,
			"red_matter", 466_944, "star", 24_576, "iron_pickaxe", 776, "bedrock", 0);

	private record Stack(String id, int count, boolean worn, String name) {
		Stack(String id, int count) {
			this(id, count, false, "");
		}
	}

	private static final class Bench implements CondenserRule.Condenser<Stack> {
		final Stack[] slots = new Stack[CondenserRule.SLOTS];
		final CondenserRule<Stack> rule = new CondenserRule<>(this);

		Bench(Stack target, Stack... content) {
			slots[0] = target;
			System.arraycopy(content, 0, slots, 1, content.length);
		}

		void ticks(int count) {
			for (int i = 0; i < count; i++) {
				rule.tick();
			}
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
			return stack.id().equals("iron_pickaxe") ? 1 : 64;
		}

		@Override
		public Stack withCount(Stack stack, int count) {
			return new Stack(stack.id(), count, stack.worn(), stack.name());
		}

		@Override
		public boolean same(Stack one, Stack other) {
			return withCount(one, 1).equals(withCount(other, 1));
		}

		@Override
		public int value(Stack stack) {
			return stack.worn() ? VALUES.get(stack.id()) / 2 : VALUES.get(stack.id());
		}

		@Override
		public boolean isWorn(Stack stack) {
			return stack.worn();
		}

		@Override
		public boolean isKleinStar(Stack stack) {
			return stack.id().equals("star");
		}

		@Override
		public Stack product(Stack target) {
			return new Stack(target.id(), 1);
		}

		@Override
		public boolean isTarget(Stack stack, Stack target) {
			return stack.id().equals(target.id()) && stack.worn() == target.worn();
		}
	}

	@Test
	void oneItemIsEatenPerTickAndTheTargetIsMadeInTheNext() {
		Bench bench = new Bench(new Stack("iron_ingot", 1), new Stack("gold_ingot", 1));
		bench.ticks(1);
		assertNull(bench.slots[1]);
		assertEquals(163_840, bench.rule.energy());
		assertEquals(2048, bench.rule.emc());
		bench.ticks(1);
		assertEquals(new Stack("iron_ingot", 8), bench.slots[1]);
		assertEquals(0, bench.rule.energy());
		Bench cobblestone = new Bench(new Stack("iron_ingot", 1), new Stack("cobblestone", 64));
		cobblestone.ticks(5);
		assertEquals(59, cobblestone.slots[1].count());
		assertEquals(400, cobblestone.rule.energy());
	}

	@Test
	void redMatterAndChestsAreEatenButNotKleinStarsNorWhatHasNoValue() {
		Bench bench = new Bench(new Stack("gold_ingot", 1), new Stack("star", 1), new Stack("bedrock", 1), new Stack("chest", 1));
		bench.ticks(5);
		assertEquals(5120, bench.rule.energy());
		assertEquals(new Stack("star", 1), bench.slots[1]);
		assertEquals(new Stack("bedrock", 1), bench.slots[2]);
		assertNull(bench.slots[3]);
		bench = new Bench(new Stack("gold_ingot", 1), new Stack("red_matter", 1));
		bench.ticks(1);
		assertEquals(37_355_520, bench.rule.energy());
	}

	@Test
	void theTargetIsNeverEatenWhateverItsName() {
		Bench bench = new Bench(new Stack("iron_ingot", 1, false, "Bob"), new Stack("iron_ingot", 5), new Stack("iron_ingot", 5, false, "Ann"));
		bench.ticks(10);
		assertEquals(0, bench.rule.energy());
		bench.rule.load(256 * 80);
		bench.ticks(1);
		assertEquals(new Stack("iron_ingot", 6), bench.slots[1]);
	}

	@Test
	void aWornTargetStopsIt() {
		Bench bench = new Bench(new Stack("iron_pickaxe", 1, true, ""), new Stack("cobblestone", 64));
		bench.rule.load(900_000);
		bench.ticks(50);
		assertEquals(900_000, bench.rule.energy());
		assertEquals(64, bench.slots[1].count());
		assertFalse(bench.rule.receive(1, false));
		assertEquals(0, bench.rule.progress(102));
	}

	@Test
	void energyIsTakenWholeUpToTheLimitAndOnlyWithATarget() {
		Bench bench = new Bench(null);
		assertFalse(bench.rule.receive(80, false));
		bench.slots[0] = new Stack("iron_ingot", 1);
		assertTrue(bench.rule.receive(80, true));
		assertEquals(0, bench.rule.energy());
		assertTrue(bench.rule.receive(80, false));
		assertEquals(80, bench.rule.energy());
		bench.rule.load(CondenserRule.CAPACITY - 10);
		assertFalse(bench.rule.receive(11, false));
		assertTrue(bench.rule.receive(10, false));
		assertEquals(800_000_000, bench.rule.energy());
	}

	@Test
	void aFullCondenserStops() {
		Bench bench = new Bench(new Stack("iron_ingot", 1));
		for (int slot = 1; slot < CondenserRule.SLOTS; slot++) {
			bench.slots[slot] = new Stack("cobblestone", 64);
		}
		bench.rule.load(1_000_000);
		assertFalse(bench.rule.canCondense());
		bench.ticks(5);
		assertEquals(1_000_000, bench.rule.energy());
		bench.slots[40] = new Stack("iron_ingot", 63);
		assertTrue(bench.rule.canCondense());
		bench.slots[0] = new Stack("iron_ingot", 2);
		assertFalse(bench.rule.canCondense(), "the whole stack of the target needs room");
	}

	@Test
	void aPipeTakesOnlyTheTargetOrAnythingWithoutOne() {
		Bench bench = new Bench(new Stack("iron_ingot", 1), new Stack("cobblestone", 1), new Stack("iron_ingot", 1));
		assertFalse(bench.rule.givesOut(0));
		assertFalse(bench.rule.givesOut(1));
		assertTrue(bench.rule.givesOut(2));
		assertFalse(bench.rule.givesOut(3));
		bench.slots[0] = null;
		assertTrue(bench.rule.givesOut(1));
	}

	@Test
	void theBarGrowsWithTheStore() {
		Bench bench = new Bench(new Stack("gold_ingot", 1));
		bench.rule.load(1024 * 80);
		assertEquals(51, bench.rule.progress(102));
		bench.rule.load(5000 * 80);
		assertEquals(102, bench.rule.progress(102));
	}
}
