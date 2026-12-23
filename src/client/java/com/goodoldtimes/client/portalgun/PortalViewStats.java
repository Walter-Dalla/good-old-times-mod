package com.goodoldtimes.client.portalgun;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

/**
 * What the view through linked portals costs, counted over windows of ten seconds, and the log line that
 * says it. Free of any game class and of the clock: every time comes from the caller, in nanoseconds.
 */
public final class PortalViewStats {
	/** The length of a window. */
	static final long WINDOW_NANOS = 10_000_000_000L;
	/** The frame limit of a game that has none. */
	static final int NO_LIMIT = 0;
	private static final double NANOS_PER_SECOND = 1e9;
	private static final double NANOS_PER_MILLI = 1e6;

	/** One drawing of the world for a portal: its time, the size of its image, the terrain sections and the entities drawn. */
	record Capture(long startNanos, long endNanos, int width, int height, int sections, int entities) {
	}

	/**
	 * One frame of the game.
	 *
	 * @param capture  what was drawn for a portal in it, or null
	 * @param skipped  whether a portal was due and nothing was drawn, to save time
	 * @param portals  open portals loaded
	 * @param onScreen those in the player's sight in the last frame
	 * @param limit    frames a second the game allows itself, or {@link #NO_LIMIT}
	 * @param vsync    whether frames wait for the monitor
	 */
	record Frame(long startNanos, @Nullable Capture capture, boolean skipped, int portals, int onScreen, int limit, boolean vsync) {
	}

	/**
	 * The numbers of a window. A mean of nothing is NaN.
	 *
	 * @param captureMillis    mean time of a capture
	 * @param maxCaptureMillis the longest capture
	 * @param withMillis       mean time from a frame with a capture to the next frame
	 * @param withoutMillis    the same of the frames without one
	 * @param width            of the last capture's image, with {@code height}, {@code sections} and {@code entities}
	 * @param limit            of the last frame, with {@code vsync}
	 */
	public record Window(double seconds, int captures, int skipped, int portals, int onScreen, double captureMillis,
			double maxCaptureMillis, double withMillis, double withoutMillis, int width, int height, int sections, int entities,
			int limit, boolean vsync) {
		@Override
		public String toString() {
			return String.format(Locale.ROOT, "Portal view: %d portals, %d on screen, %.1f captures/s, %.1f skipped/s, capture %s (max %.1f), "
					+ "frame %s with the view and %s without, image %dx%d, %d sections, %s, vsync %s", portals, onScreen, captures / seconds, skipped / seconds,
					millis(captureMillis), maxCaptureMillis, millis(withMillis), millis(withoutMillis), width, height, sections,
					limit == NO_LIMIT ? "no limit" : "limit " + limit + " fps", vsync ? "on" : "off");
		}

		private static String millis(double value) {
			return Double.isNaN(value) ? "n/a" : String.format(Locale.ROOT, "%.1f ms", value);
		}
	}

	/** How many times something was seen, and their sum. */
	private static final class Mean {
		private int count;
		private long nanos;

		void add(long more) {
			count++;
			nanos += more;
		}

		double millis() {
			return count == 0 ? Double.NaN : nanos / NANOS_PER_MILLI / count;
		}
	}

	private boolean started;
	private long windowStart;
	private @Nullable Frame before;
	private Mean captures = new Mean();
	private Mean with = new Mean();
	private Mean without = new Mean();
	private long longestCapture;
	private int skipped;
	private @Nullable Capture lastCapture;
	private Window last = new Window(0.0, 0, 0, 0, 0, Double.NaN, 0.0, Double.NaN, Double.NaN, 0, 0, 0, 0, NO_LIMIT, false);

	/** Counts a frame; the time to the next one belongs to it. */
	void frame(Frame frame) {
		if (!started) {
			started = true;
			windowStart = frame.startNanos;
		}
		if (before != null) {
			(before.capture == null ? without : with).add(frame.startNanos - before.startNanos);
		}
		before = frame;
		if (frame.skipped) {
			skipped++;
		}
		if (frame.capture != null) {
			lastCapture = frame.capture;
			long time = frame.capture.endNanos - frame.capture.startNanos;
			captures.add(time);
			longestCapture = Math.max(longestCapture, time);
		}
	}

	/**
	 * Ends the window when it is ten seconds old, and starts the next; the text is the ended window's, and
	 * there is none for a window without a capture.
	 */
	Optional<String> line(long nowNanos) {
		if (!started || nowNanos - windowStart < WINDOW_NANOS) {
			return Optional.empty();
		}
		last = window(nowNanos);
		windowStart = nowNanos;
		captures = new Mean();
		with = new Mean();
		without = new Mean();
		longestCapture = 0;
		skipped = 0;
		return last.captures == 0 ? Optional.empty() : Optional.of(last.toString());
	}

	private Window window(long nowNanos) {
		return new Window((nowNanos - windowStart) / NANOS_PER_SECOND, captures.count, skipped, before.portals, before.onScreen, captures.millis(),
				longestCapture / NANOS_PER_MILLI, with.millis(), without.millis(), lastCapture == null ? 0 : lastCapture.width,
				lastCapture == null ? 0 : lastCapture.height, lastCapture == null ? 0 : lastCapture.sections,
				lastCapture == null ? 0 : lastCapture.entities, before.limit, before.vsync);
	}

	/** The last window that ended, with or without a capture. */
	Window last() {
		return last;
	}
}
