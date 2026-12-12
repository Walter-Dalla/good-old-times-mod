package com.goodoldtimes.ic2.machine;

/**
 * The named voltage level of a packet size, by the ranges of the three transformers. A label only,
 * for tooltips and screens: no rule reads it (the packet size itself is what explodes a block).
 */
public enum VoltageTier {
	LOW("low", 32),
	MEDIUM("medium", 128),
	HIGH("high", 512),
	EXTREME("extreme", Integer.MAX_VALUE);

	private final String id;
	private final int maxPacket;

	VoltageTier(String id, int maxPacket) {
		this.id = id;
		this.maxPacket = maxPacket;
	}

	/** The level of a packet of {@code packet} EU; anything up to 32 is low. */
	public static VoltageTier of(int packet) {
		for (VoltageTier tier : values()) {
			if (packet <= tier.maxPacket) {
				return tier;
			}
		}
		return EXTREME;
	}

	/** The largest packet of this level. */
	public int maxPacket() {
		return maxPacket;
	}

	/** Key part for the lang entry {@code tooltip.good-old-times.voltage.<id>}. */
	public String id() {
		return id;
	}
}
