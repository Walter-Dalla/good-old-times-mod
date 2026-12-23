package com.goodoldtimes.forestry.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.forestry.storage.BackpackRule.Pack;
import com.goodoldtimes.forestry.storage.BackpackRule.Slots;
import com.goodoldtimes.forestry.storage.BackpackRule.Stack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The backpacks, with no game: the modes and the pickup. Every case counts the items before and after. */
class BackpackRuleTest {
	private static final Predicate<String> ORES = item -> item.equals("coal") || item.equals("iron");

	/** An inventory in memory. */
	record Bag(Stack[] stacks) implements Slots {
		static Bag of(int size, Stack... first) {
			return new Bag(Arrays.copyOf(first, size));
		}

		@Override
		public int size() {
			return stacks.length;
		}

		@Override
		public Stack get(int slot) {
			return stacks[slot];
		}

		@Override
		public void set(int slot, Stack stackOrNull) {
			stacks[slot] = stackOrNull;
		}

		void holds(Stack... first) {
			assertEquals(Arrays.asList(Arrays.copyOf(first, stacks.length)), Arrays.asList(stacks));
		}
	}

	static Stack coal(int count) {
		return new Stack("coal", count, 64);
	}

	static Stack iron(int count) {
		return new Stack("iron", count, 64);
	}

	static Stack dirt(int count) {
		return new Stack("dirt", count, 64);
	}

	static Pack ores(Mode mode, Slots contents) {
		return new Pack(mode, ORES, contents);
	}

	/** The count of each item over all these inventories. */
	static Map<String, Integer> sums(List<? extends Slots> inventories) {
		Map<String, Integer> sums = new TreeMap<>();
		for (Slots slots : inventories) {
			for (int slot = 0; slot < slots.size(); slot++) {
				Stack stack = slots.get(slot);
				if (stack != null) {
					assertTrue(stack.count() > 0 && stack.count() <= stack.max(), () -> "a wrong stack: " + stack);
					sums.merge(stack.item(), stack.count(), Integer::sum);
				}
			}
		}
		return sums;
	}

	/** Picks up and checks that stored + left = picked, item by item. */
	private static int pickUp(Stack picked, Slots player, List<Pack> packs, boolean screenOpen) {
		List<Slots> all = new ArrayList<>(packs.stream().map(Pack::contents).toList());
		all.add(player);
		Map<String, Integer> expected = sums(all);
		expected.merge(picked.item(), picked.count(), Integer::sum);
		int left = BackpackRule.pickUp(picked, player, packs, screenOpen);
		Map<String, Integer> after = sums(all);
		if (left > 0) {
			after.merge(picked.item(), left, Integer::sum);
		}
		assertEquals(expected, after, "stored + left = picked");
		return left;
	}

	@Test
	void theModesCycle() {
		assertEquals(Mode.LOCKED, Mode.NORMAL.next());
		assertEquals(Mode.RECEIVE, Mode.LOCKED.next());
		assertEquals(Mode.RESUPPLY, Mode.RECEIVE.next());
		assertEquals(Mode.NORMAL, Mode.RESUPPLY.next());
	}

	@Test
	void pickupFillsTheStacksOfThePlayerFirst() {
		Bag player = Bag.of(40, dirt(5), coal(60), null, coal(63));
		Bag pack = Bag.of(15);
		assertEquals(0, pickUp(coal(10), player, List.of(ores(Mode.NORMAL, pack)), false));
		player.holds(dirt(5), coal(64), null, coal(64));
		pack.holds(coal(5));
	}

	@Test
	void pickupThatFitsInThePlayerLeavesTheBackpackAlone() {
		Bag player = Bag.of(40, coal(54));
		Bag pack = Bag.of(15);
		assertEquals(0, pickUp(coal(10), player, List.of(ores(Mode.NORMAL, pack)), false));
		player.holds(coal(64));
		pack.holds();
	}

	@Test
	void aLockedBackpackTakesNothing() {
		Bag player = Bag.of(40, coal(60));
		Bag pack = Bag.of(15);
		assertEquals(6, pickUp(coal(10), player, List.of(ores(Mode.LOCKED, pack)), false));
		player.holds(coal(64));
		pack.holds();
	}

	@ParameterizedTest
	@EnumSource(value = Mode.class, names = {"NORMAL", "RECEIVE", "RESUPPLY"})
	void everyOtherModeCollects(Mode mode) {
		Bag pack = Bag.of(15);
		assertEquals(0, pickUp(coal(10), Bag.of(40), List.of(ores(mode, pack)), false));
		pack.holds(coal(10));
	}

	@Test
	void anOpenBackpackScreenStoresNothing() {
		Bag player = Bag.of(40, coal(60));
		Bag pack = Bag.of(15);
		assertEquals(10, pickUp(coal(10), player, List.of(ores(Mode.NORMAL, pack)), true));
		player.holds(coal(60));
		pack.holds();
	}

	@Test
	void whatNoBackpackAcceptsIsLeftToTheGame() {
		Bag player = Bag.of(40, dirt(5));
		Bag pack = Bag.of(15);
		assertEquals(10, pickUp(dirt(10), player, List.of(ores(Mode.NORMAL, pack)), false));
		player.holds(dirt(5));
		pack.holds();
	}

	@Test
	void insideABackpackEveryEqualStackIsFilledBeforeAnEmptySlot() {
		Bag pack = Bag.of(15, null, coal(60), iron(1), coal(62));
		assertEquals(0, pickUp(coal(10), Bag.of(40), List.of(ores(Mode.NORMAL, pack)), false));
		pack.holds(coal(4), coal(64), iron(1), coal(64));
	}

	@Test
	void twoBackpacksOfOneKindFillInOrder() {
		Bag first = Bag.of(2, iron(64), coal(60));
		Bag second = Bag.of(2);
		List<Pack> packs = List.of(ores(Mode.NORMAL, first), ores(Mode.NORMAL, second));
		assertEquals(0, pickUp(coal(10), Bag.of(40), packs, false));
		first.holds(iron(64), coal(64));
		second.holds(coal(6));
	}

	@Test
	void theFirstBackpackTakesAllThatFitsEvenWhenTheSecondHoldsTheItem() {
		Bag first = Bag.of(2);
		Bag second = Bag.of(2, coal(1));
		List<Pack> packs = List.of(ores(Mode.NORMAL, first), ores(Mode.NORMAL, second));
		assertEquals(0, pickUp(coal(10), Bag.of(40), packs, false));
		first.holds(coal(10));
		second.holds(coal(1));
	}

	@Test
	void lockedAndForeignBackpacksAreSkipped() {
		Bag locked = Bag.of(2);
		Bag foreign = Bag.of(2);
		Bag open = Bag.of(2);
		List<Pack> packs = List.of(ores(Mode.LOCKED, locked), new Pack(Mode.NORMAL, "dirt"::equals, foreign),
				ores(Mode.NORMAL, open));
		assertEquals(0, pickUp(coal(10), Bag.of(40), packs, false));
		locked.holds();
		foreign.holds();
		open.holds(coal(10));
	}

	@Test
	void aFullBackpackLeavesTheRest() {
		Bag pack = Bag.of(2, iron(3), coal(60));
		assertEquals(6, pickUp(coal(10), Bag.of(40), List.of(ores(Mode.NORMAL, pack)), false));
		pack.holds(iron(3), coal(64));
	}

	@Test
	void storeReturnsWhatDidNotFit() {
		assertEquals(0, BackpackRule.store(coal(10), Bag.of(1)));
		assertEquals(9, BackpackRule.store(coal(10), Bag.of(1, coal(63))));
		assertEquals(10, BackpackRule.store(coal(10), Bag.of(1, iron(1))));
		assertEquals(1, BackpackRule.store(new Stack("bee", 1, 1), Bag.of(1, new Stack("bee", 1, 1))));
	}

	/** A random inventory of coal, iron, dirt and an item that does not stack. */
	static Bag random(Random random, int size) {
		Bag bag = Bag.of(size);
		for (int slot = 0; slot < size; slot++) {
			bag.set(slot, switch (random.nextInt(6)) {
				case 0, 1 -> coal(1 + random.nextInt(64));
				case 2 -> iron(1 + random.nextInt(64));
				case 3 -> dirt(1 + random.nextInt(64));
				case 4 -> new Stack("sword", 1, 1);
				default -> null;
			});
		}
		return bag;
	}

	@Test
	void pickupNeverCreatesNorLosesAnItem() {
		Random random = new Random(27);
		for (int round = 0; round < 500; round++) {
			List<Pack> packs = List.of(ores(Mode.values()[random.nextInt(4)], random(random, 15)),
					ores(Mode.values()[random.nextInt(4)], random(random, 45)));
			pickUp(coal(1 + random.nextInt(64)), random(random, 40), packs, false);
		}
	}
}
