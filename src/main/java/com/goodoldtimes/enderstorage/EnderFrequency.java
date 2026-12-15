package com.goodoldtimes.enderstorage;

/**
 * The frequency of an ender chest or pouch: three colours, one per dye button, packed in
 * 12 bits ({@code (c0 << 8) | (c1 << 4) | c2}). Every chest and pouch with the same frequency
 * shares one inventory. The int is what block entities and items save: it is a contract.
 */
public final class EnderFrequency {
	/** Highest frequency (all three colours black). */
	public static final int MAX = 4095;
	/** Number of dye buttons, so of colours in a frequency. */
	public static final int BUTTONS = 3;
	/** Number of colours a button can take. */
	public static final int COLOURS = 16;

	/** Colour names by index, the wool order (today's {@code DyeColor.getId()}). */
	private static final String[] NAMES = {
		"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
		"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
	};

	private EnderFrequency() {
	}

	/** Frequency of the three colours, button 0 first; each colour is masked to 4 bits. */
	public static int of(int c0, int c1, int c2) {
		return ((c0 & 15) << 8) | ((c1 & 15) << 4) | (c2 & 15);
	}

	/** Colour of a button in the frequency; a button other than 0, 1 or 2 gives 0, as the original. */
	public static int colour(int frequency, int button) {
		return switch (button) {
			case 0 -> frequency >> 8 & 15;
			case 1 -> frequency >> 4 & 15;
			case 2 -> frequency & 15;
			default -> 0;
		};
	}

	/** The frequency with one button recoloured (colour masked to 4 bits). */
	public static int withColour(int frequency, int button, int colour) {
		if (button < 0 || button >= BUTTONS) {
			throw new IllegalArgumentException("button " + button);
		}
		int[] colours = {colour(frequency, 0), colour(frequency, 1), colour(frequency, 2)};
		colours[button] = colour;
		return of(colours[0], colours[1], colours[2]);
	}

	/** A saved or received value brought into 0…{@link #MAX}. */
	public static int masked(int value) {
		return value & 0xFFF;
	}

	/** Lower-case name of a colour index ({@code white} … {@code black}). */
	public static String colourName(int colour) {
		if (colour < 0 || colour >= COLOURS) {
			throw new IllegalArgumentException("colour " + colour);
		}
		return NAMES[colour];
	}
}
