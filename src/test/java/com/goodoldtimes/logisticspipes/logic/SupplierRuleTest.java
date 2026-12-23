package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** What a supplier pipe asks for; the numbers come from stepping the original's statements. */
class SupplierRuleTest {
	private static final long BUCKET = 1000;

	@Test
	void neededSubtractsStockAndTransit() {
		assertEquals(10, SupplierRule.needed(10, 0, 0));
		assertEquals(6, SupplierRule.needed(10, 4, 0));
		assertEquals(1, SupplierRule.needed(10, 4, 5));
	}

	@Test
	void neededIsNeverNegative() {
		assertEquals(0, SupplierRule.needed(10, 4, 6));
		assertEquals(0, SupplierRule.needed(10, 64, 0));
		assertEquals(0, SupplierRule.needed(0, 0, 3));
	}

	@Test
	void withoutPartialOnlyTheWholeAmount() {
		assertEquals(List.of(37), SupplierRule.attempts(37, false));
		assertEquals(List.of(1), SupplierRule.attempts(1, false));
		assertEquals(List.of(), SupplierRule.attempts(0, false));
	}

	@Test
	void partialHalvesDownToOne() {
		assertEquals(List.of(37, 18, 9, 4, 2, 1), SupplierRule.attempts(37, true));
		assertEquals(List.of(127, 63, 31, 15, 7, 3, 1), SupplierRule.attempts(127, true));
		assertEquals(List.of(1), SupplierRule.attempts(1, true));
		assertEquals(List.of(), SupplierRule.attempts(0, true));
	}

	/** Five minutes of 20 ticks a second (owner, 2026-12-22); the original forgot only with the world. */
	@Test
	void whatIsOnTheWayIsForgottenAfterFiveMinutesWithNoArrival() {
		assertEquals(5 * 60 * 20, SupplierRule.FORGET_AFTER);
		assertFalse(SupplierRule.forgets(0, SupplierRule.FORGET_AFTER));
		assertFalse(SupplierRule.forgets(5999, SupplierRule.FORGET_AFTER));
		assertTrue(SupplierRule.forgets(6000, SupplierRule.FORGET_AFTER));
	}

	@Test
	void containersAreWholeOnly() {
		assertEquals(5, SupplierRule.containers(5 * BUCKET, 0, BUCKET, 0));
		assertEquals(4, SupplierRule.containers(5 * BUCKET, 1, BUCKET, 0));
		assertEquals(3, SupplierRule.containers(5 * BUCKET, 1500, BUCKET, 0));
		assertEquals(1, SupplierRule.containers(5 * BUCKET, 4000, BUCKET, 0));
		assertEquals(0, SupplierRule.containers(5 * BUCKET, 4001, BUCKET, 0));
		assertEquals(0, SupplierRule.containers(5 * BUCKET, 8000, BUCKET, 0));
	}

	@Test
	void containersOnTheWayCount() {
		assertEquals(1, SupplierRule.containers(5 * BUCKET, 1500, BUCKET, 2));
		assertEquals(0, SupplierRule.containers(5 * BUCKET, 1500, BUCKET, 3));
		assertEquals(0, SupplierRule.containers(5 * BUCKET, 0, BUCKET, 7));
	}
}
