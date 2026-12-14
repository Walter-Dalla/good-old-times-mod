package com.goodoldtimes.portalgun.rule;

/** Which of the two portals of a channel: the one fired with attack, or the one fired with use. */
public enum PortalColour {
	BLUE("blue", 1),
	ORANGE("orange", 2);

	private final String serialName;
	private final int bit;

	PortalColour(String serialName, int bit) {
		this.serialName = serialName;
		this.bit = bit;
	}

	/** The other portal of the pair. */
	public PortalColour other() {
		return this == BLUE ? ORANGE : BLUE;
	}

	/** Name written in saved data and components; never renamed. */
	public String serialName() {
		return serialName;
	}

	/** 1 for blue, 2 for orange: the colour number of the original, usable as a mask bit. */
	public int bit() {
		return bit;
	}
}
