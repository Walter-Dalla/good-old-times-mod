package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.factory.CentrifugeRule.Chance;
import com.goodoldtimes.forestry.factory.CentrifugeRule.Product;
import com.goodoldtimes.forestry.factory.CentrifugeRule.Recipe;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The centrifuge, stepped with no game; numbers stepped in jshell from MachineCentrifuge.doWork. */
class CentrifugeRuleTest {
	private static final String COMB = "test:comb";
	private static final String WAX = "test:wax";
	private static final String DROP = "test:drop";
	private static final String DUST = "test:dust";
	private static final String STONE = "minecraft:stone";
	private static final Recipe RECIPE = new Recipe(COMB, 20, List.of(new Chance(new Product(WAX, 1), 100),
			new Chance(new Product(DROP, 1), 90), new Chance(new Product(DUST, 2), 20)));

	/** Ten slots of 64; the random numbers are the ones queued. */
	private static final class FakeHost implements CentrifugeRule.Host {
		final String[] items = new String[CentrifugeRule.SLOTS];
		final int[] counts = new int[CentrifugeRule.SLOTS];
		final Deque<Integer> rolls = new ArrayDeque<>();
		Recipe recipe = RECIPE;

		void put(int slot, String item, int count) {
			items[slot] = count == 0 ? null : item;
			counts[slot] = count;
		}

		String show(int slot) {
			return items[slot] == null ? "-" : items[slot] + " x" + counts[slot];
		}

		@Override
		public String itemAt(int slot) {
			return items[slot];
		}

		@Override
		public int countAt(int slot) {
			return counts[slot];
		}

		@Override
		public int maxAt(int slot) {
			return 64;
		}

		@Override
		public void add(int slot, String item, int count) {
			assertTrue(items[slot] == null || items[slot].equals(item) && counts[slot] + count <= 64);
			put(slot, item, counts[slot] + count);
		}

		@Override
		public void remove(int slot, int count) {
			assertTrue(counts[slot] >= count);
			put(slot, items[slot], counts[slot] - count);
		}

		@Override
		public Recipe recipe() {
			return recipe.input().equals(items[CentrifugeRule.INPUT_SLOT]) ? recipe : null;
		}

		@Override
		public int random(int bound) {
			assertEquals(100, bound);
			return rolls.remove();
		}
	}

	private final FakeHost host = new FakeHost();
	private final CentrifugeRule rule = new CentrifugeRule(host);

	/** Runs whole ticks with energy and counts the steps that used it. */
	private int run(int ticks) {
		int paid = 0;
		for (int i = 0; i < ticks; i++) {
			rule.update();
			if (rule.work()) {
				paid++;
			}
		}
		return paid;
	}

	@Test
	void splitsByChance() {
		host.put(0, COMB, 2);
		host.rolls.addAll(List.of(89, 20, 90, 19));
		assertEquals(19, run(19));
		assertEquals(COMB + " x2", host.show(0));
		assertEquals(1, rule.productionTime());
		assertEquals(1, run(1));
		assertEquals(COMB + " x1", host.show(0));
		assertEquals(DROP + " x1", host.show(1));
		assertEquals(WAX + " x1", host.show(2));
		assertEquals("-", host.show(3));
		assertEquals(20, rule.productionTime());
		assertEquals(20, run(20));
		assertEquals("-", host.show(0));
		assertEquals(DROP + " x1", host.show(1));
		assertEquals(WAX + " x2", host.show(2));
		assertEquals(DUST + " x2", host.show(3));
		assertEquals(0, rule.productionTime());
		assertEquals(0, rule.timePerItem());
		assertEquals(0, run(20));
	}

	@Test
	void waitsWhileProductsDoNotFit() {
		host.put(0, COMB, 2);
		for (int slot = 1; slot < 9; slot++) {
			host.put(slot, STONE, 64);
		}
		host.put(9, DUST, 60);
		host.rolls.addAll(List.of(0, 0));
		assertEquals(20, run(30));
		assertEquals(DUST + " x62", host.show(9));
		assertEquals(List.of(new Product(WAX, 1), new Product(DROP, 1)), rule.pendingProducts());
		host.put(1, null, 0);
		assertEquals(0, run(1));
		assertEquals(DROP + " x1", host.show(1));
		assertEquals(List.of(new Product(WAX, 1)), rule.pendingProducts());
		host.put(2, null, 0);
		assertEquals(0, run(1));
		assertEquals(WAX + " x1", host.show(2));
		assertEquals(20, rule.productionTime());
		assertEquals(1, run(1));
		assertEquals(19, rule.productionTime());
	}

	// MachineCentrifuge.addProduct: an empty slot before an equal stack is taken first.
	@Test
	void firstSlotThatServesTakesTheProduct() {
		host.put(2, WAX, 5);
		rule.restore(0, 0, List.of(new Product(WAX, 1)));
		run(1);
		assertEquals(WAX + " x1", host.show(1));
		assertEquals(WAX + " x5", host.show(2));
		host.put(1, STONE, 1);
		host.put(2, WAX, 63);
		rule.restore(0, 0, List.of(new Product(WAX, 2)));
		run(1);
		assertEquals(WAX + " x63", host.show(2));
		assertEquals(WAX + " x2", host.show(3));
	}

	@Test
	void changedInputStartsOver() {
		host.put(0, COMB, 1);
		run(5);
		assertEquals(15, rule.productionTime());
		host.recipe = new Recipe(COMB, 80, RECIPE.products());
		rule.update();
		assertEquals(80, rule.productionTime());
		assertEquals(80, rule.timePerItem());
		host.put(0, STONE, 1);
		assertEquals(0, run(5));
		assertEquals(0, rule.timePerItem());
		assertEquals(STONE + " x1", host.show(0));
	}

	@Test
	void loadingKeepsTheProgressOfTheSameRecipe() {
		host.put(0, COMB, 1);
		rule.restore(7, 20, List.of());
		assertEquals(7, rule.productionTime());
		assertEquals(20, rule.timePerItem());
		run(1);
		assertEquals(6, rule.productionTime());
		rule.restore(7, 5000, List.of());
		run(1);
		assertEquals(19, rule.productionTime());
		host.put(0, COMB, 0);
		rule.restore(7, 20, List.of());
		run(1);
		assertEquals(0, rule.productionTime());
	}

	@Test
	void progressOfTheScreen() {
		assertEquals(16, CentrifugeRule.progress(20, 20));
		assertEquals(10, CentrifugeRule.progress(13, 20));
		assertEquals(0, CentrifugeRule.progress(1, 20));
		assertEquals(16, CentrifugeRule.progress(0, 0));
	}

	@Test
	void pipesPutAnythingInTheInputAndTakeFromTheOutputs() {
		for (int slot = 0; slot < CentrifugeRule.SLOTS; slot++) {
			assertEquals(slot == 0, rule.canInsert(slot, STONE));
			assertEquals(slot != 0, rule.canExtract(slot));
		}
		host.put(0, COMB, 63);
		assertTrue(rule.canInsert(0, COMB));
		assertFalse(rule.canInsert(0, STONE));
		host.put(0, COMB, 64);
		assertFalse(rule.canInsert(0, COMB));
	}
}
