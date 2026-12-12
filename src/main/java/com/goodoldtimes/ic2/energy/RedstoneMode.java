package com.goodoldtimes.ic2.energy;

/**
 * The six redstone modes of a storage block, in the order the screen button cycles them. The
 * first four decide when the block gives a redstone signal; the last two hold its energy output
 * while it is strongly powered.
 */
public enum RedstoneMode {
	/** No signal, output never held. */
	NOTHING,
	/** Signal when the energy reached the capacity. */
	SIGNAL_WHEN_FULL,
	/** Signal when the energy is above one packet and below the capacity. */
	SIGNAL_WHEN_PARTLY_FILLED,
	/** Signal when the energy is below one packet. */
	SIGNAL_WHEN_EMPTY,
	/** No energy output while strongly powered. */
	HOLD_WHEN_POWERED,
	/** As {@link #HOLD_WHEN_POWERED}, unless full. */
	HOLD_WHEN_POWERED_UNLESS_FULL;

	private static final RedstoneMode[] VALUES = values();

	/** The mode after this one, back to the first after the last. */
	public RedstoneMode next() {
		return VALUES[(ordinal() + 1) % VALUES.length];
	}
}
