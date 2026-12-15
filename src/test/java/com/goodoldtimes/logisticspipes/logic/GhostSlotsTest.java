package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.logisticspipes.logic.GhostSlots.Ghost;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** The clicks on a ghost slot, one test per row of the table in {@code logistics-pipes-telas.md}. */
class GhostSlotsTest {
	private static final boolean LEFT = false;
	private static final boolean RIGHT = true;
	private static final boolean PLAIN = false;
	private static final boolean SHIFT = true;

	@Test
	void emptyHandLeavesAnEmptySlotEmpty() {
		assertNull(emptyHand(null, LEFT, PLAIN, 127));
		assertNull(emptyHand(null, LEFT, SHIFT, 127));
		assertNull(emptyHand(null, RIGHT, PLAIN, 127));
		assertNull(emptyHand(null, RIGHT, SHIFT, 127));
	}

	@Test
	void emptyHandLeftClears() {
		assertNull(emptyHand(stone(64), LEFT, PLAIN, 127));
		assertNull(emptyHand(stone(64), LEFT, SHIFT, 127));
	}

	@Test
	void emptyHandRightHalves() {
		assertEquals(stone(50), emptyHand(stone(100), RIGHT, PLAIN, 127));
		assertEquals(stone(3), emptyHand(stone(7), RIGHT, PLAIN, 127));
		assertNull(emptyHand(stone(1), RIGHT, PLAIN, 127));
	}

	@Test
	void emptyHandShiftRightDoubles() {
		assertEquals(stone(14), emptyHand(stone(7), RIGHT, SHIFT, 127));
		assertEquals(stone(126), emptyHand(stone(63), RIGHT, SHIFT, 127));
	}

	@Test
	void itemOnAnEmptySlotIsCopiedWithItsCount() {
		assertEquals(stone(33), carrying("stone", 33, null, LEFT, PLAIN, 127));
		assertEquals(stone(33), carrying("stone", 33, null, LEFT, SHIFT, 127));
	}

	@Test
	void rightButtonOnAnEmptySlotCopiesOne() {
		assertEquals(stone(1), carrying("stone", 33, null, RIGHT, PLAIN, 127));
		assertEquals(stone(1), carrying("stone", 33, null, RIGHT, SHIFT, 127));
	}

	@Test
	void sameItemLeftTakesAway() {
		assertEquals(stone(4), carrying("stone", 33, stone(5), LEFT, PLAIN, 127));
		assertNull(carrying("stone", 33, stone(1), LEFT, PLAIN, 127));
		assertEquals(stone(1), carrying("stone", 33, stone(11), LEFT, SHIFT, 127));
		assertNull(carrying("stone", 33, stone(10), LEFT, SHIFT, 127));
		assertNull(carrying("stone", 33, stone(5), LEFT, SHIFT, 127));
	}

	@Test
	void sameItemRightAdds() {
		assertEquals(stone(6), carrying("stone", 33, stone(5), RIGHT, PLAIN, 64));
		assertEquals(stone(15), carrying("stone", 33, stone(5), RIGHT, SHIFT, 64));
	}

	@Test
	void anAdditionThatDoesNotFitIsRefused() {
		assertEquals(stone(64), carrying("stone", 33, stone(54), RIGHT, SHIFT, 64));
		assertEquals(stone(55), carrying("stone", 33, stone(55), RIGHT, SHIFT, 64));
		assertEquals(stone(64), carrying("stone", 33, stone(64), RIGHT, PLAIN, 64));
		assertEquals(stone(127), carrying("stone", 33, stone(117), RIGHT, SHIFT, 127));
		assertEquals(stone(118), carrying("stone", 33, stone(118), RIGHT, SHIFT, 127));
	}

	@Test
	void anotherItemReplaces() {
		for (boolean button : new boolean[] {LEFT, RIGHT}) {
			assertEquals(new Ghost<>("dirt", 12), carrying("dirt", 12, stone(5), button, PLAIN, 127));
			assertEquals(new Ghost<>("dirt", 12), carrying("dirt", 12, stone(5), button, SHIFT, 127));
		}
	}

	@Test
	void countNeverPassesTheLimit() {
		for (int limit : new int[] {1, 64, 127}) {
			for (int count = 1; count <= limit; count++) {
				for (boolean button : new boolean[] {LEFT, RIGHT}) {
					for (boolean shift : new boolean[] {PLAIN, SHIFT}) {
						assertWithin(limit, emptyHand(stone(count), button, shift, limit));
						assertWithin(limit, carrying("stone", 99, stone(count), button, shift, limit));
						assertWithin(limit, carrying("dirt", 99, stone(count), button, shift, limit));
						assertWithin(limit, carrying("stone", 99, null, button, shift, limit));
					}
				}
			}
		}
		assertEquals(stone(64), emptyHand(stone(40), RIGHT, SHIFT, 64));
	}

	@Test
	void limitOneKeepsOne() {
		assertEquals(stone(1), carrying("stone", 64, null, LEFT, PLAIN, 1));
		assertEquals(stone(1), carrying("stone", 64, stone(1), RIGHT, PLAIN, 1));
		assertEquals(stone(1), emptyHand(stone(1), RIGHT, SHIFT, 1));
		assertEquals(new Ghost<>("dirt", 1), carrying("dirt", 64, stone(1), LEFT, PLAIN, 1));
	}

	@Test
	void doublingStopsAtOneHundredTwentySeven() {
		assertEquals(stone(127), emptyHand(stone(64), RIGHT, SHIFT, 127));
		assertEquals(stone(127), emptyHand(stone(127), RIGHT, SHIFT, 127));
		assertEquals(stone(127), emptyHand(stone(100), RIGHT, SHIFT, 1000));
	}

	private static Ghost<String> stone(int count) {
		return new Ghost<>("stone", count);
	}

	private static @Nullable Ghost<String> emptyHand(@Nullable Ghost<String> slot, boolean rightButton, boolean shift,
			int limit) {
		return GhostSlots.click(slot, null, 0, rightButton, shift, limit);
	}

	private static @Nullable Ghost<String> carrying(String item, int count, @Nullable Ghost<String> slot,
			boolean rightButton, boolean shift, int limit) {
		return GhostSlots.click(slot, item, count, rightButton, shift, limit);
	}

	private static void assertWithin(int limit, @Nullable Ghost<String> slot) {
		assertTrue(slot == null || slot.count() >= 1 && slot.count() <= limit, () -> slot + " with limit " + limit);
	}
}
