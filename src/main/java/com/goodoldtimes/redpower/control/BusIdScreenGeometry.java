package com.goodoldtimes.redpower.control;

/**
 * Where the eight switches of the screen of a bus address are, in pixels from the corner of its panel, one for each bit
 * with the lowest at the left ({@code GuiBusId.java:31-75}). Unlike those of the processor's screen they do not touch.
 * No Minecraft class.
 */
public final class BusIdScreenGeometry {
	public static final int BITS = 8;
	public static final int SWITCH_WIDTH = 8;
	public static final int SWITCH_HEIGHT = 16;
	public static final int SWITCHES_Y = 25;
	private static final int SWITCHES_X = 16;
	/** From a switch to the next. */
	private static final int STEP = 12;

	private BusIdScreenGeometry() {
	}

	public static int switchX(int bit) {
		return SWITCHES_X + bit * STEP;
	}

	/** The bits of the address that a click at a point of the panel turns over: one, or 0 for none. The far edges count. */
	public static int maskAt(int x, int y) {
		if (y < SWITCHES_Y || y > SWITCHES_Y + SWITCH_HEIGHT) {
			return 0;
		}
		for (int bit = 0; bit < BITS; bit++) {
			if (x >= switchX(bit) && x <= switchX(bit) + SWITCH_WIDTH) {
				return 1 << bit;
			}
		}
		return 0;
	}
}
