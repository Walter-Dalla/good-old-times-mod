package com.goodoldtimes.redpower.control;

import java.util.List;

import org.jspecify.annotations.Nullable;

/**
 * Where the controls of the processor's screen are, in pixels from the corner of its panel, and what a click on them
 * changes ({@code GuiCPU.java:99-158}). No Minecraft class.
 */
public final class CpuScreenGeometry {
	/** The controls: three addresses, then three buttons. */
	public static final int DISK = 0;
	public static final int CONSOLE = 1;
	public static final int ADDRESS = 2;
	public static final int START = 3;
	public static final int HALT = 4;
	public static final int RESET = 5;

	public static final int BITS = 8;
	public static final int SWITCH_WIDTH = 12;
	public static final int SWITCH_HEIGHT = 32;
	private static final int BUTTON_X = 87;
	private static final int BUTTON_SIZE = 9;

	/** The eight switches of an address, one for each bit, the lowest at the left. */
	public record Switches(int control, int x, int y) {
		/** The bit of the switch at a point, or -1. The edge between two switches is of the left one. */
		private int bitAt(int pointX, int pointY) {
			if (pointX < x || pointX > x + BITS * SWITCH_WIDTH || pointY < y || pointY > y + SWITCH_HEIGHT) {
				return -1;
			}
			return Math.max(0, pointX - x - 1) / SWITCH_WIDTH;
		}
	}

	/** @param y of its label and its light; the button itself starts one pixel higher */
	public record Button(int control, int y) {
		private boolean has(int pointX, int pointY) {
			return pointX >= BUTTON_X && pointX <= BUTTON_X + BUTTON_SIZE && pointY >= y - 1 && pointY <= y - 1 + BUTTON_SIZE;
		}
	}

	/** @param mask the bit of the address that turns over; 0 for a button */
	public record Click(int control, int mask) {
	}

	public static final List<Switches> SWITCHES = List.of(new Switches(DISK, 14, 57), new Switches(CONSOLE, 118, 57), new Switches(ADDRESS, 118, 101));
	public static final List<Button> BUTTONS = List.of(new Button(START, 99), new Button(HALT, 112), new Button(RESET, 125));

	private CpuScreenGeometry() {
	}

	/** What a click at a point of the panel changes, or null. */
	public static @Nullable Click at(int x, int y) {
		for (Switches row : SWITCHES) {
			int bit = row.bitAt(x, y);
			if (bit >= 0) {
				return new Click(row.control(), 1 << bit);
			}
		}
		for (Button button : BUTTONS) {
			if (button.has(x, y)) {
				return new Click(button.control(), 0);
			}
		}
		return null;
	}

	/** The height of the light: beside the first button when the processor runs, beside the second when it does not. */
	public static int lightY(boolean running) {
		return BUTTONS.get(running ? 0 : 1).y();
	}
}
