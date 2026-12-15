package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.SqueezerRule.Ingredient;
import com.goodoldtimes.forestry.factory.SqueezerRule.Liquid;
import com.goodoldtimes.forestry.factory.SqueezerRule.Recipe;
import com.goodoldtimes.forestry.factory.SqueezerRule.Remnant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The squeezer, stepped with no game; numbers stepped in jshell from MachineSqueezer.doWork. */
class SqueezerRuleTest {
	private static final String APPLE = "minecraft:apple";
	private static final String PEARL = "minecraft:ender_pearl";
	private static final String SAND = "minecraft:sand";
	private static final String JUICE = "good-old-times:apple_juice";
	private static final String LAVA = "minecraft:lava";
	private static final String MULCH = "good-old-times:mulch";
	private static final String CAN = "good-old-times:forestry_can";
	private static final String JUICE_CAN = "good-old-times:forestry_can_juice";

	/** Slots as plain arrays with stacks of 64, a list of recipes in id order and loaded dice. */
	static final class FakeHost implements SqueezerRule.Host {
		final String[] items = new String[SqueezerRule.SLOTS];
		final int[] counts = new int[SqueezerRule.SLOTS];
		int appleChance = 40;
		int dice;
		int rolls;

		void put(int slot, String item, int count) {
			items[slot] = item;
			counts[slot] = count;
		}

		/** Built anew for each lookup, as a game recipe converted on the spot. */
		private List<Recipe> recipes() {
			return List.of(
					new Recipe("a:apple", List.of(new Ingredient(APPLE::equals, 1)), 10,
							new Liquid(JUICE, 200), new Remnant(MULCH, 1), appleChance),
					new Recipe("b:lava",
							List.of(new Ingredient(PEARL::equals, 2), new Ingredient(SAND::equals, 1)),
							5, new Liquid(LAVA, 2000), null, 0));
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
		public void remove(int slot, int count) {
			counts[slot] -= count;
			if (counts[slot] <= 0) {
				put(slot, null, 0);
			}
		}

		@Override
		public boolean add(int slot, String item, int count) {
			if (items[slot] != null && !items[slot].equals(item) || counts[slot] + count > 64) {
				return false;
			}
			put(slot, item, counts[slot] + count);
			return true;
		}

		@Override
		public boolean isEmptyContainer(String item) {
			return item.equals(CAN);
		}

		@Override
		public void bottle(int from, int to, Tank tank) {
			if (CAN.equals(items[from]) && JUICE.equals(tank.fluid()) && tank.amount() >= 1000) {
				tank.setAmount(tank.amount() - 1000);
				remove(from, 1);
				put(to, JUICE_CAN, counts[to] + 1);
			}
		}

		@Override
		public Recipe findRecipe() {
			for (Recipe recipe : recipes()) {
				if (recipe.matches(SqueezerRule.INPUT_SLOTS, this::itemAt, this::countAt)) {
					return recipe;
				}
			}
			return null;
		}

		@Override
		public int random(int bound) {
			assertEquals(100, bound);
			rolls++;
			return dice;
		}
	}

	private final FakeHost host = new FakeHost();
	private final SqueezerRule rule = new SqueezerRule(host);

	private int runUntilIdle() {
		int steps = 0;
		rule.update();
		while (rule.work()) {
			steps++;
			rule.update();
		}
		return steps;
	}

	@Test
	void theNumbersOfTheMachine() {
		assertEquals(5, SqueezerRule.MIN_MJ);
		assertEquals(25, SqueezerRule.MAX_MJ);
		assertEquals(25, SqueezerRule.ACTIVATION_MJ);
		assertEquals(100, SqueezerRule.CAPACITY_MJ);
		assertEquals(10000, rule.productTank().capacity());
	}

	@Test
	void twoApplesGiveJuiceAndMulch() {
		host.put(4, APPLE, 2);
		assertEquals(20, runUntilIdle());
		assertEquals(400, rule.productTank().amount());
		assertEquals(JUICE, rule.productTank().fluid());
		assertEquals(MULCH, host.items[SqueezerRule.SLOT_REMNANT]);
		assertEquals(2, host.counts[SqueezerRule.SLOT_REMNANT]);
		assertNull(host.items[4]);
		assertNull(rule.pendingLiquid());
		assertNull(rule.pendingRemnant());
		assertEquals(0, rule.productionTime());
		assertEquals(0, rule.timePerItem());
	}

	@Test
	void theRemnantFollowsTheChance() {
		host.put(0, APPLE, 4);
		host.dice = 39;
		rule.update();
		step(10);
		assertEquals(new Remnant(MULCH, 1), rule.pendingRemnant());
		host.dice = 40;
		step(10);
		assertNull(rule.pendingRemnant());
		assertEquals(1, host.counts[SqueezerRule.SLOT_REMNANT]);
		host.appleChance = 0;
		host.dice = 0;
		rule.update();
		step(10);
		assertNull(rule.pendingRemnant());
		host.appleChance = 100;
		host.dice = 99;
		// The recipe in hand still has the old chance until it is looked up again.
		rule.update();
		step(10);
		assertEquals(new Remnant(MULCH, 1), rule.pendingRemnant());
		assertEquals(4, host.rolls);
	}

	private void step(int steps) {
		for (int i = 0; i < steps; i++) {
			assertTrue(rule.work());
			rule.update();
		}
	}

	@Test
	void aFullTankStopsTheMachine() {
		host.put(0, APPLE, 2);
		rule.productTank().fill(JUICE, 9900, true);
		assertEquals(10, runUntilIdle());
		assertEquals(10000, rule.productTank().amount());
		assertEquals(new Liquid(JUICE, 100), rule.pendingLiquid());
		// The liquid did not finish, so the remnant went in at the same try.
		assertNull(rule.pendingRemnant());
		assertEquals(1, host.counts[SqueezerRule.SLOT_REMNANT]);
		assertEquals(1, host.counts[0]);
		assertEquals(10, rule.productionTime());
		rule.productTank().setAmount(9000);
		assertTrue(rule.work());
		assertEquals(9100, rule.productTank().amount());
		assertNull(rule.pendingLiquid());
		assertEquals(9, rule.productionTime());
	}

	@Test
	void anotherLiquidInTheTankStopsTheMachine() {
		host.put(0, APPLE, 1);
		rule.productTank().fill(LAVA, 1, true);
		assertEquals(10, runUntilIdle());
		assertEquals(new Liquid(JUICE, 200), rule.pendingLiquid());
		assertEquals(1, rule.productTank().amount());
	}

	@Test
	void aBlockedRemnantStopsTheMachine() {
		host.put(0, APPLE, 2);
		host.put(SqueezerRule.SLOT_REMNANT, MULCH, 64);
		assertEquals(10, runUntilIdle());
		assertEquals(new Remnant(MULCH, 1), rule.pendingRemnant());
		assertNull(rule.pendingLiquid());
		host.put(SqueezerRule.SLOT_REMNANT, null, 0);
		assertEquals(10, runUntilIdle());
		assertEquals(2, host.counts[SqueezerRule.SLOT_REMNANT]);
	}

	@Test
	void eachIngredientNeedsOneStack() {
		host.put(0, PEARL, 1);
		host.put(1, PEARL, 1);
		host.put(8, SAND, 1);
		assertEquals(0, runUntilIdle());
		host.put(1, PEARL, 2);
		host.put(8, null, 0);
		assertEquals(0, runUntilIdle());
		host.put(8, SAND, 3);
		assertEquals(5, runUntilIdle());
		assertEquals(2000, rule.productTank().amount());
		// MachineSqueezer.removeResources: the stack of one is used up as well.
		assertNull(host.items[0]);
		assertNull(host.items[1]);
		assertEquals(2, host.counts[8]);
		assertEquals(0, host.rolls);
	}

	@Test
	void theFirstRecipeWins() {
		host.put(0, PEARL, 2);
		host.put(1, SAND, 1);
		host.put(2, APPLE, 1);
		rule.update();
		assertEquals(10, rule.timePerItem());
	}

	@Test
	void anotherRecipeRestartsTheCountdown() {
		host.put(0, APPLE, 5);
		rule.update();
		step(4);
		assertEquals(6, rule.productionTime());
		// The same recipe in another slot goes on.
		host.put(0, null, 0);
		host.put(3, APPLE, 1);
		rule.update();
		assertEquals(6, rule.productionTime());
		host.put(3, null, 0);
		host.put(0, PEARL, 2);
		host.put(1, SAND, 1);
		rule.update();
		assertEquals(5, rule.productionTime());
		host.put(1, null, 0);
		rule.update();
		assertEquals(0, rule.productionTime());
		assertFalse(rule.work());
	}

	@Test
	void progressIsWhatIsLeft() {
		assertEquals(18, rule.progress(18));
		host.put(0, APPLE, 1);
		rule.update();
		assertEquals(18, rule.progress(18));
		step(5);
		assertEquals(9, rule.progress(18));
	}

	@Test
	void cansTakeTheProduct() {
		host.put(SqueezerRule.SLOT_CAN_INPUT, CAN, 2);
		rule.productTank().fill(JUICE, 1500, true);
		rule.update();
		assertEquals(500, rule.productTank().amount());
		assertEquals(1, host.counts[SqueezerRule.SLOT_CAN_INPUT]);
		assertEquals(JUICE_CAN, host.items[SqueezerRule.SLOT_CAN_OUTPUT]);
		rule.update();
		assertEquals(1, host.counts[SqueezerRule.SLOT_CAN_OUTPUT]);
	}

	@Test
	void automationSortsItemsAndEmptiesTheCanFirst() {
		for (int slot = 0; slot < SqueezerRule.SLOTS; slot++) {
			assertEquals(slot == 10, rule.canInsert(slot, CAN));
			assertEquals(slot < 9, rule.canInsert(slot, "minecraft:stone"));
			assertEquals(slot == 9 || slot == 11, rule.canExtract(slot));
		}
		host.put(SqueezerRule.SLOT_CAN_OUTPUT, JUICE_CAN, 1);
		assertFalse(rule.canExtract(SqueezerRule.SLOT_REMNANT));
		assertTrue(rule.canExtract(SqueezerRule.SLOT_CAN_OUTPUT));
	}

	/** A new machine with the same slots, loaded with everything {@code saved} would save. */
	private SqueezerRule reload(SqueezerRule saved) {
		SqueezerRule loaded = new SqueezerRule(host);
		loaded.restore(saved.recipeId(), saved.productionTime(), saved.timePerItem(),
				saved.pendingLiquid(), saved.pendingRemnant());
		loaded.productTank().setFluid(saved.productTank().fluid());
		loaded.productTank().setAmount(saved.productTank().amount());
		return loaded;
	}

	@Test
	void aLoadGoesOnWithTheCountdown() {
		host.put(0, APPLE, 1);
		rule.update();
		step(7);
		SqueezerRule loaded = reload(rule);
		loaded.update();
		assertEquals(3, loaded.productionTime());
		assertEquals(10, loaded.timePerItem());
		// 10 steps in all, 7 before the load: the apple is pressed in the other 3.
		assertTrue(loaded.work());
		assertTrue(loaded.work());
		assertEquals(0, loaded.productTank().amount());
		assertTrue(loaded.work());
		assertEquals(200, loaded.productTank().amount());
		assertNull(host.items[0]);
	}

	@Test
	void aLoadWithAnotherRecipeRestartsTheCountdown() {
		host.put(0, APPLE, 1);
		rule.update();
		step(7);
		host.put(0, PEARL, 2);
		host.put(1, SAND, 1);
		SqueezerRule loaded = reload(rule);
		loaded.update();
		assertEquals("b:lava", loaded.recipeId());
		assertEquals(5, loaded.productionTime());
		assertEquals(5, loaded.timePerItem());
	}

	@Test
	void aLoadWithoutItsIngredientsStops() {
		host.put(0, APPLE, 1);
		rule.update();
		step(7);
		host.put(0, null, 0);
		SqueezerRule loaded = reload(rule);
		loaded.update();
		assertNull(loaded.recipeId());
		assertEquals(0, loaded.productionTime());
		assertFalse(loaded.work());
	}

	@Test
	void aLoadKeepsThePending() {
		host.put(0, APPLE, 1);
		rule.restore("a:apple", 3, 10, new Liquid(JUICE, 100), new Remnant(MULCH, 1));
		assertEquals(new Liquid(JUICE, 100), rule.pendingLiquid());
		assertEquals(new Remnant(MULCH, 1), rule.pendingRemnant());
		rule.update();
		// One try for the liquid, one for the remnant; the second already works.
		assertFalse(rule.work());
		assertEquals(100, rule.productTank().amount());
		assertTrue(rule.work());
		assertEquals(1, host.counts[SqueezerRule.SLOT_REMNANT]);
		assertEquals(2, rule.productionTime());
	}
}
