package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.logisticspipes.OrderPayloads;

import org.junit.jupiter.api.Test;

/** A budget of ten uses, one back every four ticks, and the order screen's own against a fast clicker. */
class RateBucketTest {
	private static final long START = 1_000;

	private final RateBucket bucket = new RateBucket(10, 4);

	@Test
	void startsFull() {
		assertEquals(10, takenAt(START));
	}

	@Test
	void oneComesBackAfterFourTicks() {
		takenAt(START);
		assertFalse(bucket.take(START + 3));
		assertEquals(1, takenAt(START + 4));
		assertFalse(bucket.take(START + 7));
		assertEquals(1, takenAt(START + 8));
	}

	@Test
	void theRestOfAWaitIsKept() {
		takenAt(START);
		assertEquals(1, takenAt(START + 6));
		assertEquals(1, takenAt(START + 8));
	}

	@Test
	void theWaitStartsWithTheFirstUseOfAFullBudget() {
		assertTrue(bucket.take(START + 3));
		assertEquals(9, takenAt(START + 4));
		assertEquals(1, takenAt(START + 7));
	}

	@Test
	void neverHoldsMoreThanTen() {
		takenAt(START);
		assertEquals(10, takenAt(START + 1_000_000));
		assertFalse(bucket.take(START + 1_000_003));
	}

	@Test
	void aTickGoingBackGivesNothing() {
		takenAt(START);
		assertFalse(bucket.take(START - 500));
		assertFalse(bucket.take(START - 497));
		assertEquals(1, takenAt(START - 496));
	}

	@Test
	void tenClicksASecondAreNeverRefused() {
		assertEquals(-1, firstRefusal(OrderPayloads.newBudget()));
	}

	@Test
	void theOldRefillRefusedAFastClicker() {
		assertEquals(12, firstRefusal(new RateBucket(10, 4)));
	}

	/** The first tick that refuses one of ten clicks a second, two uses each, for a minute; -1 when none does. */
	private static long firstRefusal(RateBucket budget) {
		for (long tick = 0; tick < 1200; tick += 2) {
			if (!budget.take(tick) || !budget.take(tick)) {
				return tick;
			}
		}
		return -1;
	}

	/** How many uses there are at a tick; it takes them all. */
	private int takenAt(long tick) {
		int taken = 0;
		while (bucket.take(tick)) {
			taken++;
		}
		return taken;
	}
}
