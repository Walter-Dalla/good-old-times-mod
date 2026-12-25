package com.goodoldtimes.redpower.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GateScheduleTest {
	@Test
	void theEarlierRequestWins() {
		assertEquals(102, GateSchedule.request(GateSchedule.NONE, 100, 2));
		assertEquals(102, GateSchedule.request(356, 100, 2), "an earlier request replaces the pending one");
		assertEquals(102, GateSchedule.request(102, 101, 8), "a later one changes nothing");
		assertEquals(90, GateSchedule.request(90, 100, 2), "nor does one made while the pending tick is late");
	}

	@Test
	void aTickIsDueOnTimeAndLate() {
		assertFalse(GateSchedule.due(GateSchedule.NONE, 100));
		assertFalse(GateSchedule.due(101, 100));
		assertTrue(GateSchedule.due(100, 100));
		assertTrue(GateSchedule.due(40, 100));
		assertTrue(GateSchedule.due(0, 0));
	}

	@Test
	void aClockSetBackLeavesAWaitOf1200AtMost() {
		assertEquals(1300, GateSchedule.capped(24_000, 100));
		assertEquals(1300, GateSchedule.capped(1301, 100));
		assertEquals(1300, GateSchedule.capped(1300, 100));
		assertEquals(1299, GateSchedule.capped(1299, 100));
		assertEquals(GateSchedule.NONE, GateSchedule.capped(GateSchedule.NONE, 100));
		assertFalse(GateSchedule.due(GateSchedule.capped(24_000, 100), 100));
	}
}
