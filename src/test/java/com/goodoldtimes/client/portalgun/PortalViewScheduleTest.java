package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

/** Whose image is redrawn in each frame, and the time the redraws may take. */
class PortalViewScheduleTest {
	private static final long MILLISECOND = 1_000_000L;
	private static final long CHEAP_CAPTURE = 2 * MILLISECOND;
	private static final long COSTLY_CAPTURE = 8 * MILLISECOND;
	private static final long HUGE_CAPTURE = 2_000 * MILLISECOND;
	/** What a frame does besides the capture. */
	private static final long LIGHT_WORK = 4 * MILLISECOND;
	private static final long WORK = 8 * MILLISECOND;
	private static final Predicate<String> ANY = portal -> true;

	private final PortalViewSchedule<String> schedule = new PortalViewSchedule<>();
	private long frame = 1;
	/** Any start will do: the schedule only reads differences. */
	private long now = 12_345 * MILLISECOND;

	/** One frame: the turn, the capture if there is one, the portals on screen and the rest of the work. */
	private Optional<String> frame(long capture, long work, Predicate<String> canRedraw, String... onScreen) {
		Optional<String> turn = schedule.next(frame, now, canRedraw);
		turn.ifPresent(portal -> {
			schedule.captured(portal, now, now + capture);
			now += capture;
		});
		for (String portal : onScreen) {
			schedule.seen(portal, frame);
		}
		now += work;
		frame++;
		return turn;
	}

	/** Whose turn each of the next {@code count} frames was, "-" for none. */
	private List<String> turns(int count, long capture, long work, String... onScreen) {
		List<String> turns = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			turns.add(frame(capture, work, ANY, onScreen).orElse("-"));
		}
		return turns;
	}

	@Test
	void aCheapCaptureHappensInEveryFrame() {
		assertEquals(List.of("-", "a", "a", "a", "a", "a"), turns(6, CHEAP_CAPTURE, WORK, "a"));
		assertFalse(schedule.skipped());
	}

	@Test
	void aCostlyCaptureSkipsFramesUntilItIsPaid() {
		assertEquals(List.of("-", "a", "-", "a", "-", "a", "-"), turns(7, COSTLY_CAPTURE, LIGHT_WORK, "a"));
	}

	@Test
	void portalsTakeTurnsInTheOrderTheyWereFirstSeen() {
		assertEquals(List.of("-", "a", "b", "c", "a", "b", "c"), turns(7, CHEAP_CAPTURE, WORK, "a", "b", "c"));
	}

	@Test
	void aPortalNeverDrawnComesFirstThenTheOldestImage() {
		assertEquals(List.of("-", "a", "b", "a"), turns(4, CHEAP_CAPTURE, WORK, "a", "b"));
		// c appears in this frame, in which b has its turn.
		assertEquals(List.of("b", "c", "a", "b", "c"), turns(5, CHEAP_CAPTURE, WORK, "a", "b", "c"));
	}

	@Test
	void aPortalNotSeenInTheFrameBeforeIsNeverReturned() {
		assertEquals(List.of("-", "a", "b"), turns(3, CHEAP_CAPTURE, WORK, "a", "b"));
		assertEquals(Optional.of("a"), frame(CHEAP_CAPTURE, WORK, ANY, "b"));
		assertEquals(List.of("b", "b", "b"), turns(3, CHEAP_CAPTURE, WORK, "b"));
		assertEquals(Optional.of("b"), frame(CHEAP_CAPTURE, WORK, ANY));
		assertEquals(Optional.empty(), frame(CHEAP_CAPTURE, WORK, ANY));
		assertFalse(schedule.skipped());
	}

	@Test
	void aPortalBackOnScreenHasTheOldestImage() {
		turns(3, CHEAP_CAPTURE, WORK, "a", "b");
		turns(4, CHEAP_CAPTURE, WORK, "b");
		assertEquals(List.of("b", "a", "b"), turns(3, CHEAP_CAPTURE, WORK, "a", "b"));
	}

	@Test
	void aPortalThatCannotBeRedrawnDoesNotStarveTheOthers() {
		Predicate<String> notA = portal -> !portal.equals("a");
		List<String> turns = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			turns.add(frame(CHEAP_CAPTURE, WORK, notA, "a", "b", "c").orElse("-"));
		}
		assertEquals(List.of("-", "b", "c", "b", "c"), turns);
		assertEquals(Optional.empty(), frame(CHEAP_CAPTURE, WORK, portal -> false, "a", "b", "c"));
		assertFalse(schedule.skipped(), "nothing to redraw is not a refusal of the budget");
	}

	@Test
	void aHugeCaptureLeavesNoMoreThanTheLargestDebt() {
		assertEquals(100 * MILLISECOND, PortalViewSchedule.MAX_DEBT);
		schedule.seen("a", frame);
		frame++;
		assertEquals(Optional.of("a"), schedule.next(frame, now, ANY));
		schedule.captured("a", now, now + HUGE_CAPTURE);
		now += HUGE_CAPTURE;
		schedule.seen("a", frame);
		frame++;

		now += PortalViewSchedule.MAX_DEBT - 1;
		assertEquals(Optional.empty(), schedule.next(frame, now, ANY));
		assertTrue(schedule.skipped());
		schedule.seen("a", frame);
		frame++;

		now += 1;
		assertEquals(Optional.of("a"), schedule.next(frame, now, ANY));
		assertFalse(schedule.skipped());
	}

	@Test
	void skippedTellsTheBudgetRefusedAPortal() {
		assertEquals(Optional.empty(), frame(COSTLY_CAPTURE, LIGHT_WORK, ANY, "a"));
		assertFalse(schedule.skipped(), "no portal seen yet");
		assertEquals(Optional.of("a"), frame(COSTLY_CAPTURE, LIGHT_WORK, ANY, "a"));
		assertFalse(schedule.skipped());
		assertEquals(Optional.empty(), frame(COSTLY_CAPTURE, LIGHT_WORK, ANY, "a"));
		assertTrue(schedule.skipped());
	}

	@Test
	void aForgottenPortalLosesItsImage() {
		assertEquals(List.of("-", "a", "b"), turns(3, CHEAP_CAPTURE, WORK, "a", "b"));
		schedule.forget("a");
		schedule.forget("b");
		assertEquals(Optional.empty(), frame(CHEAP_CAPTURE, WORK, ANY, "a", "b"));
		// b's image would be the newer one; with both forgotten they start over in the order seen.
		schedule.forget("b");
		assertEquals(Optional.of("a"), frame(CHEAP_CAPTURE, WORK, ANY, "a", "b"));
		schedule.forget("a");
		schedule.captured("a", now, now);
		assertEquals(Optional.of("b"), frame(CHEAP_CAPTURE, WORK, ANY, "b"), "a capture does not bring a portal back");
	}

	@Test
	void clearForgetsThePortalsAndTheDebt() {
		turns(2, COSTLY_CAPTURE, LIGHT_WORK, "a");
		assertEquals(Optional.empty(), frame(COSTLY_CAPTURE, LIGHT_WORK, ANY, "a"));
		assertTrue(schedule.skipped());
		schedule.clear();
		assertFalse(schedule.skipped());
		assertEquals(Optional.empty(), frame(COSTLY_CAPTURE, LIGHT_WORK, ANY, "a"));
		assertEquals(Optional.of("a"), frame(COSTLY_CAPTURE, LIGHT_WORK, ANY, "a"));
	}
}
