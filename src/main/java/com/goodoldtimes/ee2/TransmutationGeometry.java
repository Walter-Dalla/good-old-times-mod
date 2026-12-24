package com.goodoldtimes.ee2;

import java.util.List;

/**
 * Where everything is on the screen of the transmutation tablet, in pixels from its top left corner; the
 * original's positions. Shared by the menu and the screen, with nothing of the game in it.
 */
public final class TransmutationGeometry {
	public static final int WIDTH = 228;
	public static final int HEIGHT = 202;
	/** Width and height of the picture's file; the screen covers only a part of it. */
	public static final int PICTURE_SIZE = 256;
	/** Top left slot of the player's inventory; the hotbar is at {@link #HOTBAR_Y}. */
	public static final int INVENTORY_X = 35;
	public static final int INVENTORY_Y = 123;
	public static final int HOTBAR_Y = 181;
	/** Distance between the slots of the player's inventory. */
	public static final int SLOT_STEP = 18;

	/** Top left corner of the 16 x 16 pixels of a slot. */
	public record Position(int x, int y) {
	}

	/** The tablet's slots, by the numbers of {@link com.goodoldtimes.ee2.transmutation.TransmutationGrid}. */
	public static final List<Position> SLOTS = List.of(
			// Inputs, 0 to 7.
			new Position(43, 29), new Position(34, 47), new Position(52, 47), new Position(16, 56),
			new Position(70, 56), new Position(34, 65), new Position(52, 65), new Position(43, 83),
			// Target, then burn.
			new Position(158, 56),
			new Position(107, 103),
			// Results, 10 to 25.
			new Position(158, 15), new Position(140, 19), new Position(176, 19), new Position(123, 36),
			new Position(158, 37), new Position(193, 36), new Position(116, 56), new Position(139, 56),
			new Position(177, 56), new Position(199, 56), new Position(123, 76), new Position(158, 75),
			new Position(193, 76), new Position(140, 93), new Position(176, 93), new Position(158, 97));

	public static final Position TITLE = new Position(28, 6);
	public static final Position LOCK = new Position(110, 6);
	public static final Position ENERGY = new Position(6, 106);

	private static final Position LEARNED = new Position(98, 36);
	private static final int LEARNED_STEP_X = 1;
	private static final int LEARNED_STEP_Y = 8;
	/** How much further right the last character is, the original's exclamation mark. */
	private static final int LEARNED_LAST_SHIFT = 2;

	private TransmutationGeometry() {
	}

	/** Place of character {@code index}, from 0, of the word that says something was learned, written downwards. */
	public static Position learned(int index, int length) {
		int shift = index == length - 1 ? LEARNED_LAST_SHIFT : 0;
		return new Position(LEARNED.x() + index * LEARNED_STEP_X + shift, LEARNED.y() + index * LEARNED_STEP_Y);
	}
}
