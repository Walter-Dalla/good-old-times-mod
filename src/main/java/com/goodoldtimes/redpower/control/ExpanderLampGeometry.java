package com.goodoldtimes.redpower.control;

import com.goodoldtimes.redpower.machine.ExpanderLamps;

/** Where a lit square of the I/O expander is drawn in its block, turned with it. No Minecraft class. */
public final class ExpanderLampGeometry {
	public static final int CORNERS = 4;
	private static final float PIXELS = 16;
	private static final float MIDDLE = 0.5F;
	/** From the middle of the block to the lit lamps: past the face of the box and past the dark ones. */
	private static final float LIT = MIDDLE + 2 * ExpanderLamps.RISE / PIXELS;

	/** A corner: its place in the block, from 0 to 1, and its place in the sheet, from 0 to 1. */
	public record Corner(float x, float y, float z, float u, float v) {
	}

	private ExpanderLampGeometry() {
	}

	/**
	 * A corner of a square, in the order that shows the side to who looks at the lamps: from the top left, down first.
	 *
	 * @param frontX the way the lamps look, with {@code frontZ}: one is 0, the other 1 or -1
	 * @param value  what the square shows, 0 to 15
	 */
	public static Corner corner(int frontX, int frontZ, int square, int value, int index) {
		int[] place = ExpanderLamps.place(square);
		int[] picture = ExpanderLamps.picture(value);
		boolean left = index < 2;
		boolean top = index == 0 || index == CORNERS - 1;
		// The places are of a block that looks north, where x grows to the left of who looks at it.
		float aside = place[left ? 2 : 0] / PIXELS - MIDDLE;
		return new Corner(MIDDLE - aside * frontZ + LIT * frontX, place[top ? 3 : 1] / PIXELS, MIDDLE + aside * frontX + LIT * frontZ,
				(float) picture[left ? 0 : 2] / ExpanderLamps.SHEET, (float) picture[top ? 1 : 3] / ExpanderLamps.SHEET);
	}
}
