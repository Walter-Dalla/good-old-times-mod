package com.goodoldtimes.ee2;

/**
 * Pixel positions inside the screen of an alchemical storage, the chest's or a bag's: the menu places its slots by
 * them and the screen draws its background by them.
 */
public final class AlchemicalStorageGeometry {
	public static final int COLUMNS = 13;
	public static final int ROWS = 8;
	/** Slots of the storage. */
	public static final int SLOTS = COLUMNS * ROWS;
	public static final int PLAYER_COLUMNS = 9;
	public static final int PLAYER_ROWS = 3;

	public static final int SCREEN_WIDTH = 255;
	public static final int SCREEN_HEIGHT = 230;
	/** Width and height of the picture's file; the screen covers only a part of it. */
	public static final int PICTURE_SIZE = 256;

	private static final int PITCH = 18;
	private static final int STORAGE_LEFT = 12;
	private static final int STORAGE_TOP = 5;
	private static final int PLAYER_LEFT = 48;
	private static final int PLAYER_TOP = 152;
	private static final int HOTBAR_TOP = 210;

	/** The background is drawn in these two parts, one under the other. */
	public static final Part TOP = new Part(0, 0, ROWS * PITCH + STORAGE_TOP);
	public static final Part BOTTOM = new Part(TOP.height(), 149, 81);

	/**
	 * A part of the background, {@link #SCREEN_WIDTH} wide and from the left edge of both the picture and the screen.
	 *
	 * @param screenY its top on the screen
	 * @param pictureY its top in the picture
	 */
	public record Part(int screenY, int pictureY, int height) {
	}

	private AlchemicalStorageGeometry() {
	}

	/** X of the storage's slot {@code index}, 0 to 103, row by row. */
	public static int storageX(int index) {
		return STORAGE_LEFT + index % COLUMNS * PITCH;
	}

	public static int storageY(int index) {
		return STORAGE_TOP + index / COLUMNS * PITCH;
	}

	/** X of a column of the player's inventory and of the hotbar. */
	public static int playerX(int column) {
		return PLAYER_LEFT + column * PITCH;
	}

	/** Y of a row of the player's inventory, 0 to 2. */
	public static int playerY(int row) {
		return PLAYER_TOP + row * PITCH;
	}

	public static int hotbarY() {
		return HOTBAR_TOP;
	}
}
