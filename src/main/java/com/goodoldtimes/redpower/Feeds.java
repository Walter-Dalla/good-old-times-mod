package com.goodoldtimes.redpower;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;

/**
 * Where the signal of a node near the border of its chunk came from, when it was last worked out: so that what came from a
 * chunk that is not there any more can be told from what loaded blocks gave, with no look at the world. It is not saved.
 * Only {@link WireWorld} uses it.
 */
final class Feeds {
	/** The bit, after those of the six directions, of a block that gives signal by itself and not by what powers it. */
	static final int ITSELF = 1 << 6;
	static final int ANY = (ITSELF << 1) - 1;
	/** Of a side that was not read since the part came from disk. */
	static final int UNKNOWN = -1;
	private static final int BITS = 7;
	private static final int CHANNELS = 17;

	/**
	 * What gave a network its strength.
	 *
	 * @param places those that gave it, straight
	 * @param around those that gave it around an outer corner
	 * @param behind for each face a wire lies on, among the places, what gave signal to the block there, a mask of the six
	 *     directions and {@link #ITSELF}
	 */
	record Feed(int strength, int places, int around, long behind) {
		static final Feed NONE = new Feed(0, 0, 0, 0);

		int behind(int face) {
			return (int) (behind >> face * BITS) & ANY;
		}

		static long behind(int face, int givers) {
			return (long) givers << face * BITS;
		}

		boolean isNone() {
			return places == 0 && around == 0;
		}
	}

	final HostCore core;
	/** By network and channel. */
	private final Feed[] now;
	/** What came from chunks that are not there: more may come meanwhile from one that is. */
	private final Feed[] held;
	/** By side of a part, as a direction: what gives signal there, as {@link Feed#behind}. */
	final int[] sides = new int[6];
	/** Whether it is known where the strengths came from; after a load it is not. */
	boolean known;

	Feeds(HostCore core, int nets) {
		this.core = core;
		now = new Feed[nets * CHANNELS];
		held = new Feed[nets * CHANNELS];
		Arrays.fill(now, Feed.NONE);
		Arrays.fill(held, Feed.NONE);
		Arrays.fill(sides, UNKNOWN);
	}

	Feed now(int net, int channel) {
		return now[net * CHANNELS + channel];
	}

	Feed held(int net, int channel) {
		return held[net * CHANNELS + channel];
	}

	void put(int net, int channel, @Nullable Feed gives, Feed holds) {
		int at = net * CHANNELS + channel;
		if (gives != null && !gives.equals(now[at])) {
			now[at] = gives;
		}
		held[at] = holds;
	}
}
