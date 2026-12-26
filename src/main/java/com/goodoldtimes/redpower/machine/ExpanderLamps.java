package com.goodoldtimes.redpower.machine;

/**
 * The lamps of the I/O expander: four squares of two by two, each with the value of four of the sixteen outputs. No
 * Minecraft class. Written by {@code tools/extract/redpower-modem.py} from the original's model: change the script.
 */
public final class ExpanderLamps {
	/** The squares, the one of the outputs 0 to 3 first. */
	public static final int SQUARES = 4;
	/** Pixels from the box to the lamps, as in the block model. */
	public static final float RISE = 0.02F;
	/** Pixels to a side of the sheet. */
	public static final int SHEET = 256;

	private static final int OUTPUTS = 4;
	/** x and y, in pixels, of the lowest and of the highest corner of each square, in a block whose lamps look north. */
	private static final int[][] PLACES = {
			{10, 3, 12, 5}, {8, 3, 10, 5}, {6, 3, 8, 5}, {4, 3, 6, 5}};
	/** u and v, in pixels of the sheet, of the top left and of the bottom right corner of the picture of each value. */
	private static final int[][] PICTURES = {
			{112, 48, 114, 50}, {114, 48, 116, 50}, {116, 48, 118, 50}, {118, 48, 120, 50}, {120, 48, 122, 50}, {122, 48, 124, 50}, {124, 48, 126, 50}, {126, 48, 128, 50},
			{112, 50, 114, 52}, {114, 50, 116, 52}, {116, 50, 118, 52}, {118, 50, 120, 52}, {120, 50, 122, 52}, {122, 50, 124, 52}, {124, 50, 126, 52}, {126, 50, 128, 52}};

	private ExpanderLamps() {
	}

	/** The value, 0 to 15, that a square shows; the output n is bit n. */
	public static int value(int outputs, int square) {
		return outputs >> OUTPUTS * square & PICTURES.length - 1;
	}

	public static int[] place(int square) {
		return PLACES[square].clone();
	}

	public static int[] picture(int value) {
		return PICTURES[value].clone();
	}
}
