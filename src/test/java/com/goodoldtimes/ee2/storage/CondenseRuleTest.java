package com.goodoldtimes.ee2.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.goodoldtimes.ee2.storage.CondenseRule.Eaten;
import com.goodoldtimes.ee2.storage.CondenseRule.Product;
import com.goodoldtimes.ee2.storage.CondenseRule.Step;
import com.goodoldtimes.ee2.storage.StorageEffects.Slot;

import org.junit.jupiter.api.Test;

class CondenseRuleTest {
	private static final int VISIBLE = 104;
	private static final Product RED_MATTER = new Product("good-old-times:red_matter", 466944, 64);
	private static final Product DARK_MATTER = new Product("good-old-times:dark_matter", 139264, 64);
	private static final Product DIAMOND = new Product("minecraft:diamond", 8192, 64);
	private static final Product GOLD = new Product("minecraft:gold_ingot", 2048, 64);
	private static final Product IRON = new Product("minecraft:iron_ingot", 256, 64);
	private static final List<Product> CHAIN = List.of(RED_MATTER, DARK_MATTER, DIAMOND, GOLD, IRON);
	private static final Slot GEM = new Slot("good-old-times:gem_of_eternal_density", "good-old-times:gem_of_eternal_density", 1, 0, 0, 0, false);

	private static Slot cobblestone(int count) {
		return new Slot("minecraft:cobblestone", "minecraft:cobblestone", count, 1, 0, 0, false);
	}

	private static Slot of(Product product, int count) {
		return new Slot(product.id(), product.id(), count, product.value(), 0, 0, false);
	}

	/** An item without value, which only takes room. */
	private static Slot junk() {
		return new Slot("minecraft:bedrock", "minecraft:bedrock", 64, 0, 0, 0, false);
	}

	/** A storage whose first slot is the working one and whose content the steps change, as the adapter of the chest does with real stacks. */
	private static final class Storage {
		private final List<Slot> slots;
		private final int visible;
		private long stored;

		Storage(int visible, long stored, Slot... content) {
			this.visible = visible;
			this.stored = stored;
			slots = new ArrayList<>(Collections.nCopies(Math.max(visible, content.length), Slot.EMPTY));
			for (int i = 0; i < content.length; i++) {
				slots.set(i, content[i]);
			}
		}

		Step step() {
			Step step = CondenseRule.step(slots, 0, 0, stored, visible, CHAIN);
			stored = step.stored();
			for (Eaten eaten : step.eaten()) {
				Slot slot = slots.get(eaten.slot());
				put(eaten.slot(), slot, slot.count() - eaten.count());
			}
			if (step.product() != null) {
				Slot slot = slots.get(step.productSlot());
				put(step.productSlot(), of(step.product(), 1), slot.count() + 1);
			}
			return step;
		}

		private void put(int index, Slot slot, int count) {
			slots.set(index, count == 0 ? Slot.EMPTY
					: new Slot(slot.id(), slot.mergeKey(), count, slot.value(), slot.damage(), slot.maxDamage(), slot.excluded()));
		}

		int count(String id) {
			return slots.stream().filter(slot -> slot.id().equals(id)).mapToInt(Slot::count).sum();
		}
	}

	private static int eaten(Step step) {
		return step.eaten().stream().mapToInt(Eaten::count).sum();
	}

	@Test
	void nothingIsEatenBelowTheValueOfTheCheapestProduct() {
		Step step = new Storage(VISIBLE, 0, GEM, cobblestone(10)).step();
		assertEquals(new Step(0, List.of(), null, -1), step);
	}

	@Test
	void threeHundredCobblestoneMakeAnIronIngotInTwentySixSteps() {
		Storage storage = new Storage(VISIBLE, 0, GEM, cobblestone(64), cobblestone(64), cobblestone(64), cobblestone(64), cobblestone(44));
		assertEquals(new Step(10, List.of(new Eaten(1, 10)), null, -1), storage.step());
		for (int i = 2; i <= 25; i++) {
			assertNull(storage.step().product(), "step " + i);
		}
		assertEquals(250, storage.stored);
		assertEquals(IRON, storage.step().product());
		assertEquals(4, storage.stored);
		assertEquals(40, storage.count("minecraft:cobblestone"));
		assertEquals(1, storage.count(IRON.id()));
		assertEquals(new Step(4, List.of(), null, -1), storage.step());
	}

	/** The gold is paid from the first step, so no iron is made on the way to it. */
	@Test
	void anUnfinishedGoldIngotDoesNotGiveWayToIron() {
		Slot[] content = new Slot[48];
		Arrays.fill(content, cobblestone(64));
		content[0] = GEM;
		content[47] = cobblestone(56);
		Storage storage = new Storage(VISIBLE, 0, content);
		for (int i = 1; i <= 204; i++) {
			assertNull(storage.step().product(), "step " + i);
		}
		assertEquals(2040, storage.stored);
		assertEquals(GOLD, storage.step().product());
		assertEquals(2, storage.stored);
	}

	@Test
	void eightIronIngotsMakeAGoldIngot() {
		Storage storage = new Storage(VISIBLE, 0, GEM, of(IRON, 8));
		assertEquals(new Step(0, List.of(new Eaten(1, 8)), GOLD, 1), storage.step());
		assertEquals(0, storage.count(IRON.id()));
	}

	@Test
	void ironIngotsAloneAreNotTurnedIntoIron() {
		assertEquals(new Step(300, List.of(), null, -1), new Storage(VISIBLE, 300, GEM, of(IRON, 6)).step());
	}

	@Test
	void theStoredEmcAlonePaysTheDearestProductItCan() {
		assertEquals(new Step(100, List.of(), DIAMOND, 1), new Storage(VISIBLE, 8292, GEM).step());
	}

	@Test
	void materialsAreEatenInSlotOrderNotCheapestFirst() {
		Step step = new Storage(VISIBLE, 0, GEM, of(IRON, 7), cobblestone(64), cobblestone(64), cobblestone(64), cobblestone(64)).step();
		assertEquals(List.of(new Eaten(1, 7), new Eaten(2, 3)), step.eaten());
		assertEquals(7 * 256 + 3, step.stored());
	}

	@Test
	void darkMatterBecomesRedMatterWhichIsNeverEaten() {
		Slot redMatter = new Slot(RED_MATTER.id(), RED_MATTER.id(), 5, RED_MATTER.value(), 0, 0, true);
		Storage storage = new Storage(VISIBLE, 0, GEM, redMatter, of(DARK_MATTER, 4));
		assertEquals(new Step(4L * 139264 - 466944, List.of(new Eaten(2, 4)), RED_MATTER, 1), storage.step());
		for (int i = 0; i < 50; i++) {
			storage.step();
		}
		assertTrue(storage.count(RED_MATTER.id()) >= 6);
	}

	@Test
	void anExcludedSlotIsNeverEaten() {
		Slot star = new Slot("good-old-times:klein_star_ein", "good-old-times:klein_star_ein", 1, 300, 0, 0, true);
		assertEquals(new Step(0, List.of(), null, -1), new Storage(VISIBLE, 0, GEM, star).step());
		assertEquals(List.of(new Eaten(2, 10)), new Storage(VISIBLE, 0, GEM, star, new Slot("minecraft:charcoal", "minecraft:charcoal", 64, 32, 0, 0, false)).step().eaten());
	}

	@Test
	void aFullStorageKeepsTheEmcUntilASlotIsFreed() {
		Storage storage = new Storage(3, 300, GEM, junk(), junk());
		assertEquals(new Step(300, List.of(), null, -1), storage.step());
		storage.slots.set(1, Slot.EMPTY);
		assertEquals(new Step(44, List.of(), IRON, 1), storage.step());
	}

	@Test
	void aFullStorageGoesOnEatingIntoTheStoredEmc() {
		Storage storage = new Storage(3, 256, GEM, junk(), cobblestone(64));
		assertEquals(new Step(266, List.of(new Eaten(2, 10)), null, -1), storage.step());
	}

	@Test
	void aProductNeverGoesPastTheVisibleSlots() {
		Storage storage = new Storage(2, 300, GEM, junk(), Slot.EMPTY, Slot.EMPTY);
		assertEquals(new Step(300, List.of(), null, -1), storage.step());
	}

	@Test
	void aProductJoinsAStackWithRoomOrTheFirstEmptySlot() {
		// Excluded, so that the gold itself is not a material and only the stored EMC pays.
		Slot almostFull = new Slot(GOLD.id(), GOLD.id(), 63, GOLD.value(), 0, 0, true);
		Slot full = new Slot(GOLD.id(), GOLD.id(), 64, GOLD.value(), 0, 0, true);
		assertEquals(new Step(0, List.of(), GOLD, 2), new Storage(4, 2048, GEM, junk(), almostFull).step());
		assertEquals(new Step(0, List.of(), GOLD, 3), new Storage(4, 2048, GEM, junk(), full).step());
	}

	@Test
	void aProductDoesNotJoinANamedStack() {
		Slot named = new Slot(GOLD.id(), GOLD.id() + "#named", 5, GOLD.value(), 0, 0, true);
		assertEquals(new Step(0, List.of(), GOLD, 3), new Storage(4, 2048, GEM, junk(), named).step());
	}

	@Test
	void theWorkingItemIsNeitherEatenNorAddedTo() {
		Slot valued = new Slot(IRON.id(), IRON.id(), 1, 1, 0, 0, false);
		Slot material = new Slot("minecraft:charcoal", "minecraft:charcoal", 8, 32, 0, 0, false);
		assertEquals(new Step(0, List.of(new Eaten(1, 8)), IRON, 1), new Storage(2, 0, valued, material).step());
		assertEquals(new Step(300, List.of(), null, -1), new Storage(2, 300, valued, junk()).step());
	}

	/** TileCondenser.java:190-219: 8 ingots of 256 as the target pay for gold in the sum, so 10 cobblestone go at once. */
	@Test
	void whatLiesBeforeTheFirstSlotCountsButIsNeitherEatenNorAddedTo() {
		List<Slot> slots = List.of(of(IRON, 8), GEM, cobblestone(64), Slot.EMPTY);
		assertEquals(new Step(10, List.of(new Eaten(2, 10)), null, -1), CondenseRule.step(slots, 1, 1, 0, 4, CHAIN));
		assertEquals(new Step(0, List.of(), IRON, 3), CondenseRule.step(List.of(of(IRON, 8), GEM, junk(), Slot.EMPTY), 1, 1, 256, 4, List.of(IRON)));
		assertEquals(new Step(0, List.of(), IRON, 2), CondenseRule.step(List.of(GEM, junk(), Slot.EMPTY), 1, 0, 256, 3, CHAIN));
	}

	@Test
	void aStepEatsAtMostTenItemsAndMakesAtMostOneProduct() {
		Storage storage = new Storage(VISIBLE, 0, GEM, of(DIAMOND, 64), of(GOLD, 64), of(IRON, 64), cobblestone(64));
		for (int i = 0; i < 200; i++) {
			int before = storage.slots.stream().mapToInt(Slot::count).sum();
			Step step = storage.step();
			int made = step.product() == null ? 0 : 1;
			assertTrue(eaten(step) <= 10, "step " + i);
			assertEquals(before - eaten(step) + made, storage.slots.stream().mapToInt(Slot::count).sum(), "step " + i);
		}
	}
}
