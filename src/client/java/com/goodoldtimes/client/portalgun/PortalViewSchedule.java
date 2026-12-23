package com.goodoldtimes.client.portalgun;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Whose image is redrawn in a frame: at most one portal, the one on screen whose image is oldest, and
 * only while the redraws take no more than a fixed share of the time. It takes the place of the 1.2.5
 * mod's fixed 25 ms between redraws. Free of any game class; every time is passed in, in nanoseconds.
 *
 * @param <P> the portal's handle, compared by {@code equals}
 */
final class PortalViewSchedule<P> {
	/** The largest share of the time the captures may take. */
	static final double SHARE = 0.5;
	/** The most a slow capture can hold back the next ones. */
	static final long MAX_DEBT = 100_000_000L;

	/** In the order the portals were first seen, which breaks ties between images of the same age. */
	private final Map<P, Entry> portals = new LinkedHashMap<>();
	/** Time the captures took and the rest of the game has not made up for yet. */
	private long debt;
	/** Time spent in captures since the last {@link #next}. */
	private long capturing;
	private long lastNext;
	private boolean started;
	private boolean skipped;

	private static final class Entry {
		private long lastSeen;
		private boolean drawn;
		private long drawnAt;
	}

	/** The portal was drawn on screen in {@code frame}. */
	void seen(P portal, long frame) {
		portals.computeIfAbsent(portal, key -> new Entry()).lastSeen = frame;
	}

	/** The portal and its image are gone. */
	void forget(P portal) {
		portals.remove(portal);
	}

	/** Back to the start, with no portal and no debt. */
	void clear() {
		portals.clear();
		debt = 0;
		capturing = 0;
		started = false;
		skipped = false;
	}

	/**
	 * The portal to redraw in {@code frame}, if any. Called once per frame, before the frame's
	 * {@link #seen} calls: it chooses among the portals seen in the frame before.
	 */
	Optional<P> next(long frame, long nowNanos, Predicate<P> canRedraw) {
		pay(nowNanos);
		P oldest = null;
		Entry oldestEntry = null;
		for (Map.Entry<P, Entry> portal : portals.entrySet()) {
			Entry entry = portal.getValue();
			if (entry.lastSeen == frame - 1 && (oldestEntry == null || older(entry, oldestEntry)) && canRedraw.test(portal.getKey())) {
				oldest = portal.getKey();
				oldestEntry = entry;
			}
		}
		skipped = oldest != null && debt > 0;
		return skipped ? Optional.empty() : Optional.ofNullable(oldest);
	}

	/** The portal's image was redrawn between the two times. */
	void captured(P portal, long startNanos, long endNanos) {
		long cost = endNanos - startNanos;
		capturing += cost;
		debt = Math.min(MAX_DEBT, debt + cost);
		Entry entry = portals.get(portal);
		if (entry != null) {
			entry.drawn = true;
			entry.drawnAt = startNanos;
		}
	}

	/** Whether the last {@link #next} had a portal to redraw and the budget refused it. */
	boolean skipped() {
		return skipped;
	}

	/** Pays the debt with the time since the last call that no capture took. */
	private void pay(long nowNanos) {
		if (started) {
			long free = Math.max(0, nowNanos - lastNext - capturing);
			debt = Math.max(0, debt - (long) (free * SHARE / (1.0 - SHARE)));
		}
		started = true;
		lastNext = nowNanos;
		capturing = 0;
	}

	private static boolean older(Entry one, Entry other) {
		if (!one.drawn || !other.drawn) {
			return !one.drawn && other.drawn;
		}
		// Nanosecond clocks may wrap around: only differences compare.
		return one.drawnAt - other.drawnAt < 0;
	}
}
