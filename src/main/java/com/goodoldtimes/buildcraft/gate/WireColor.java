package com.goodoldtimes.buildcraft.gate;

/** The four pipe wire colours, in the order the original numbers them. */
public enum WireColor {
	RED,
	BLUE,
	GREEN,
	YELLOW;

	/** Lower-case name, the word the statement ids use for this colour. */
	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}
}
