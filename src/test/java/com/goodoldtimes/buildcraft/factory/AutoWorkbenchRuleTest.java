package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.AutoWorkbenchRule.Craft;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The automatic crafting table over fake recipes and fake neighbour inventories. */
class AutoWorkbenchRuleTest {
	/** Buckets stack to one and the milk bucket leaves a bucket; everything else stacks to 64. */
	private static final AutoWorkbenchRule.Items<String> ITEMS = new AutoWorkbenchRule.Items<>() {
		@Override
		public int maxStack(String item) {
			return item.endsWith("bucket") ? 1 : 64;
		}

		@Override
		public String remainder(String item) {
			return item.equals("milk_bucket") ? "bucket" : null;
		}
	};

	private static List<String> grid(String... firstSlots) {
		List<String> grid = new ArrayList<>(Collections.nCopies(AutoWorkbenchRule.SLOTS, null));
		for (int i = 0; i < firstSlots.length; i++) {
			grid.set(i, firstSlots[i]);
		}
		return grid;
	}

	/** Two planks (slots 0 and 1) make sticks; a milk bucket and sugar (slots 0 and 1) make a cake. */
	private static final Map<List<String>, String> RECIPES =
			Map.of(grid("plank", "plank"), "sticks", grid("milk_bucket", "sugar"), "cake");

	private static AutoWorkbenchRule<String, String> table() {
		return new AutoWorkbenchRule<>(ITEMS, RECIPES::get);
	}

	/** A chest of plain slots. */
	private static final class Chest implements AutoWorkbenchRule.Inventory<String> {
		final String[] items;
		final int[] counts;

		Chest(int size) {
			items = new String[size];
			counts = new int[size];
		}

		Chest with(int slot, String item, int count) {
			set(slot, item, count);
			return this;
		}

		@Override
		public int size() {
			return items.length;
		}

		@Override
		public String item(int slot) {
			return counts[slot] > 0 ? items[slot] : null;
		}

		@Override
		public int count(int slot) {
			return counts[slot];
		}

		@Override
		public void set(int slot, String item, int count) {
			boolean empty = item == null || count <= 0;
			items[slot] = empty ? null : item;
			counts[slot] = empty ? 0 : count;
		}
	}

	private static int[] counts(AutoWorkbenchRule<String, String> table) {
		int[] counts = new int[AutoWorkbenchRule.SLOTS];
		for (int i = 0; i < counts.length; i++) {
			counts[i] = table.count(i);
		}
		return counts;
	}

	@Test
	void aPipeTopsUpTheSmallestStackAndBalances() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "plank", 5);
		table.set(1, "plank", 2);
		table.set(2, "stone", 1);
		assertEquals(3, table.insert("plank", 3, false));
		assertEquals(2, table.count(1));
		assertEquals(3, table.insert("plank", 3, true));
		assertEquals(5, table.count(0));
		assertEquals(5, table.count(1));
		assertEquals(4, table.insert("plank", 4, true));
		assertEquals(7, table.count(0));
		assertEquals(7, table.count(1));
		assertEquals(1, table.count(2));
	}

	@Test
	void topUpStopsWhenNoSlotHasRoom() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "plank", 63);
		table.set(1, "plank", 64);
		assertEquals(1, table.insert("plank", 10, true));
		assertEquals(64, table.count(0));
		table.set(3, "milk_bucket", 1);
		assertEquals(0, table.insert("milk_bucket", 1, true));
	}

	@Test
	void anItemNotInThePatternIsRefused() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "plank", 1);
		assertEquals(0, table.insert("stone", 5, true));
		assertNull(table.item(1));
	}

	@Test
	void aPipeCraftKeepsOnePerSlotAndPullsFromANeighbour() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "plank", 3);
		table.set(1, "plank", 1);
		Chest east = new Chest(2).with(1, "plank", 4);
		Chest north = new Chest(1).with(0, "plank", 9);
		Map<MjSide, Chest> around = new EnumMap<>(Map.of(MjSide.EAST, east, MjSide.NORTH, north));
		assertEquals("sticks", table.preview());
		Craft<String, String> craft = table.craftForPipe(around::get, true);
		assertEquals(new Craft<String, String>("sticks", List.of()), craft);
		assertEquals(2, table.count(0));
		assertEquals(1, table.count(1));
		assertEquals(3, east.count(1));
		assertEquals(9, north.count(0));
	}

	@Test
	void theWestNeighbourIsAskedFirst() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "plank", 1);
		table.set(1, "plank", 1);
		Chest west = new Chest(1).with(0, "plank", 1);
		Chest down = new Chest(1).with(0, "plank", 5);
		Map<MjSide, Chest> around = new EnumMap<>(Map.of(MjSide.WEST, west, MjSide.DOWN, down));
		table.craftForPipe(around::get, true);
		assertEquals(0, west.count(0));
		assertEquals(4, down.count(0));
	}

	@Test
	void aFailedPullPutsEveryCountBack() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "plank", 3);
		table.set(1, "plank", 1);
		table.set(2, "stone", 1);
		Chest east = new Chest(1).with(0, "plank", 4);
		assertNull(table.craftForPipe(side -> side == MjSide.EAST ? east : null, true));
		assertEquals("[3, 1, 1, 0, 0, 0, 0, 0, 0]", Arrays.toString(counts(table)));
		assertEquals(4, east.count(0));
	}

	@Test
	void noRecipePutsEverythingBack() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "stone", 2);
		table.set(1, "plank", 1);
		Chest east = new Chest(1).with(0, "plank", 4);
		assertNull(table.craftForPipe(side -> side == MjSide.EAST ? east : null, true));
		assertEquals(2, table.count(0));
		assertEquals(4, east.count(0));
	}

	@Test
	void anAskingPipeCraftChangesNothing() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "plank", 2);
		table.set(1, "plank", 2);
		assertEquals("sticks", table.craftForPipe(side -> null, false).result());
		assertEquals(2, table.count(0));
		assertEquals(2, table.count(1));
	}

	@Test
	void aHandCraftEmptiesASlotHoldingOne() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "plank", 1);
		table.set(1, "plank", 3);
		assertEquals("sticks", table.craftByHand().result());
		assertNull(table.item(0));
		assertEquals(2, table.count(1));
		assertNull(table.preview());
	}

	@Test
	void aBucketIngredientLeavesABucket() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "milk_bucket", 1);
		table.set(1, "sugar", 5);
		assertEquals("cake", table.craftByHand().result());
		assertEquals("bucket", table.item(0));
		assertEquals(1, table.count(0));
		assertEquals(4, table.count(1));
	}

	@Test
	void aPulledBucketLeavesTheBucketInTheNeighbour() {
		AutoWorkbenchRule<String, String> table = table();
		table.set(0, "milk_bucket", 1);
		table.set(1, "sugar", 5);
		Chest up = new Chest(2).with(1, "milk_bucket", 1);
		Craft<String, String> craft = table.craftForPipe(side -> side == MjSide.UP ? up : null, true);
		assertEquals("cake", craft.result());
		assertEquals("milk_bucket", table.item(0));
		assertEquals("bucket", up.item(1));
		assertEquals(1, up.count(1));
	}

	@Test
	void aRemainderWithNoEmptySlotIsHandedBack() {
		AutoWorkbenchRule<String, String> table = new AutoWorkbenchRule<>(new AutoWorkbenchRule.Items<>() {
			@Override
			public int maxStack(String item) {
				return 64;
			}

			@Override
			public String remainder(String item) {
				return item.equals("milk_bucket") ? "bucket" : null;
			}
		}, RECIPES::get);
		table.set(0, "milk_bucket", 3);
		table.set(1, "sugar", 2);
		assertEquals(new Craft<>("cake", List.of("bucket")), table.craftForPipe(side -> null, true));
		assertEquals(2, table.count(0));
		assertEquals("milk_bucket", table.item(0));
	}
}
