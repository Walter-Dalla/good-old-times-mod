package com.goodoldtimes.client.wirelessredstone;

import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Box;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule;

/**
 * Where the screen of the sniffers draws and how its squares glow, free of any game class so plain
 * tests can check it. The places are those of the 1.2.5 screen ({@code docs/modpack/wireless-redstone.md}
 * § Farejadores): the buttons and the background from the centre of the window, the rest from the
 * corner of the background.
 */
final class SnifferGeometry {
	static final Box PANEL = new Box(-128, -100, 256, 200);
	static final Box NEXT = new Box(40, 75, 50, 20);
	static final Box PREVIOUS = new Box(-90, 75, 50, 20);
	static final int TITLE_Y = 10;
	static final int RANGE_Y = 181;

	static final int COLUMNS = 40;
	static final int ROWS = 25;
	/** Side of a square, with its border of one pixel. */
	static final int SQUARE = 5;
	private static final int PITCH = 6;
	private static final int FIRST_X = 8;
	private static final int FIRST_Y = 24;

	/** The glow of a frequency that is on; one that goes off fades from it to 0. */
	static final int BRIGHTEST = 64;
	private static final double FADE = 0.9;

	/** The colours of the pack's configuration, in its section {@code addon.sniffer.gui}. */
	static final int ON = 0xFFFF0000;
	static final int OFF = 0xFF700000;
	static final int JAMMED = 0xFF707070;
	static final int BORDER_ON = 0xFFEE0000;
	static final int BORDER_OFF = 0xFF500000;
	static final int BORDER_JAMMED = 0xFF505050;

	private SnifferGeometry() {
	}

	/** The page after {@code change} more, going round at both ends. */
	static int turn(int page, int change) {
		return Math.floorMod(page + change, FrequencyRule.PAGES);
	}

	/** The square of a frequency on its page, from the corner of the background. */
	static Box square(int frequency) {
		int index = (frequency - 1) % FrequencyRule.PAGE_SIZE;
		return new Box(FIRST_X + index % COLUMNS * PITCH, FIRST_Y + index / COLUMNS * PITCH, SQUARE, SQUARE);
	}

	/**
	 * The frequency under a point given from the corner of the background, or {@link Ether#NO_FREQUENCY}.
	 * The gap after a square counts as the square, and so do the 5 pixels before the first ones: the
	 * original's division drops the fraction towards zero.
	 */
	static int frequencyAt(int page, int x, int y) {
		int column = (x - FIRST_X) / PITCH;
		int row = (y - FIRST_Y) / PITCH;
		boolean inside = column >= 0 && column < COLUMNS && row >= 0 && row < ROWS;
		return inside ? FrequencyRule.firstOfPage(page) + row * COLUMNS + column : Ether.NO_FREQUENCY;
	}

	/** The glow a tick later. */
	static int glow(int brightness, boolean on) {
		return on ? BRIGHTEST : (int) (brightness * FADE);
	}

	static int centre(int brightness, boolean jammed) {
		return jammed ? JAMMED : blend(OFF, ON, brightness);
	}

	/** {@code colour} is the number of the frequency's colour, or {@link Ether#NO_COLOUR}: a colour of its own does not glow. */
	static int border(int colour, int brightness, boolean jammed) {
		if (jammed) {
			return BORDER_JAMMED;
		}
		return colour == Ether.NO_COLOUR ? blend(BORDER_OFF, BORDER_ON, brightness) : FrequencyRule.Colour.values()[colour].argb();
	}

	/** From {@code off} towards {@code on}, each part rounded down; no part of {@code on} is under that of {@code off}. */
	private static int blend(int off, int on, int brightness) {
		int blended = 0;
		for (int shift = 0; shift < Integer.SIZE; shift += Byte.SIZE) {
			int from = off >>> shift & 0xFF;
			int to = on >>> shift & 0xFF;
			blended |= from + (to - from) * brightness / BRIGHTEST << shift;
		}
		return blended;
	}
}
