package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

/** The counters of the portal view and their log line, on a clock of the test's. */
class PortalViewStatsTest {
	private static final long MILLI = 1_000_000L;
	private static final long SECOND = 1_000 * MILLI;

	private final PortalViewStats stats = new PortalViewStats();

	private void with(long start, long captureNanos) {
		stats.frame(new PortalViewStats.Frame(start, new PortalViewStats.Capture(start, start + captureNanos, 342, 678, 212, 3), false, 4, 2, 120, false));
	}

	private void without(long start) {
		stats.frame(new PortalViewStats.Frame(start, null, false, 4, 2, 120, false));
	}

	@Test
	void theLineHoldsTheWindowsNumbers() {
		long now = 0;
		for (int i = 0; i < 583; i++) {
			with(now, i == 0 ? 7_900_000L : 3_091_753L);
			now += 16_900_000L;
		}
		for (int i = 0; i < 15; i++) {
			without(now);
			now += 9_800_000L;
		}
		without(now);
		assertEquals(Optional.of("Portal view: 4 portals, 2 on screen, 58.3 captures/s, 0.0 skipped/s, capture 3.1 ms (max 7.9), "
				+ "frame 16.9 ms with the view and 9.8 ms without, image 342x678, 212 sections, limit 120 fps, vsync off"), stats.line(10 * SECOND));
		assertEquals(583, stats.last().captures());
		assertEquals(16.9, stats.last().withMillis(), 1e-6);
	}

	@Test
	void noLineBeforeTenSeconds() {
		with(0, MILLI);
		assertEquals(Optional.empty(), stats.line(10 * SECOND - 1));
		assertTrue(stats.line(10 * SECOND).isPresent());
	}

	@Test
	void noLineForAWindowWithoutACapture() {
		without(0);
		without(5 * SECOND);
		assertEquals(Optional.empty(), stats.line(10 * SECOND));
		assertEquals(0, stats.last().captures());
		assertEquals(5000.0, stats.last().withoutMillis());
	}

	@Test
	void aKindOfFrameTheWindowLacksIsNotAvailable() {
		with(0, 2 * MILLI);
		with(20 * MILLI, 2 * MILLI);
		String line = stats.line(10 * SECOND).orElseThrow();
		assertTrue(line.contains("frame 20.0 ms with the view and n/a without"), line);
	}

	@Test
	void skippedCapturesAreCounted() {
		with(0, MILLI);
		stats.frame(new PortalViewStats.Frame(10 * MILLI, null, true, 1, 1, 120, false));
		String line = stats.line(10 * SECOND).orElseThrow();
		assertTrue(line.contains("1 portals, 1 on screen, 0.1 captures/s, 0.1 skipped/s"), line);
	}

	@Test
	void theLastFrameDecidesTheLimitAndVsync() {
		with(0, MILLI);
		stats.frame(new PortalViewStats.Frame(10 * MILLI, null, false, 1, 1, 60, true));
		String line = stats.line(10 * SECOND).orElseThrow();
		assertTrue(line.endsWith("212 sections, limit 60 fps, vsync on"), line);
		with(11 * SECOND, MILLI);
		stats.frame(new PortalViewStats.Frame(12 * SECOND, null, false, 1, 1, PortalViewStats.NO_LIMIT, false));
		line = stats.line(20 * SECOND).orElseThrow();
		assertTrue(line.endsWith("212 sections, no limit, vsync off"), line);
	}

	@Test
	void theLastCapturesEntitiesAreKept() {
		with(0, MILLI);
		without(10 * MILLI);
		stats.line(10 * SECOND);
		assertEquals(3, stats.last().entities());
	}

	@Test
	void theWindowStartsAgainAfterALine() {
		with(0, 9 * MILLI);
		assertTrue(stats.line(10 * SECOND).isPresent());
		assertEquals(Optional.empty(), stats.line(11 * SECOND));
		with(12 * SECOND, 2 * MILLI);
		assertEquals(Optional.empty(), stats.line(20 * SECOND - 1));
		String line = stats.line(20 * SECOND).orElseThrow();
		assertTrue(line.contains("0.1 captures/s, 0.0 skipped/s, capture 2.0 ms (max 2.0)"), line);
	}
}
