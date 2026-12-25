package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.machine.FurnaceLevel;

/**
 * Where the screen of a matter furnace draws and writes, in pixels, as in the original. The flame and the arrow are to the
 * right of the screen in the picture, the flame at its top. No game class.
 *
 * @param titleX left of both labels
 * @param pictureX left of the flame and of the arrow in the picture
 * @param arrowMore pixels the arrow shows beyond its length: one in the dark matter furnace, even when it is idle
 */
public record MatterFurnaceGeometry(int screenWidth, int titleX, int flameX, int arrowX, int pictureX, int arrowMore) {
	public static final int SCREEN_HEIGHT = 165;
	/** Width and height of the picture's file; the screen covers only a part of it. */
	public static final int PICTURE_SIZE = 256;
	public static final int TITLE_Y = 5;
	public static final int INVENTORY_LABEL_Y = SCREEN_HEIGHT - 96 + 2;
	public static final int LABEL_COLOUR = 0xFF404040;

	public static final int FLAME_WIDTH = 14;
	private static final int FLAME_TOP = 36;
	private static final int FLAME_FULL = 12;
	/** Rows of the flame that show as long as there is fire. */
	private static final int FLAME_ROOT = 2;

	public static final int ARROW_Y = 34;
	public static final int ARROW_PICTURE_Y = 14;
	public static final int ARROW_HEIGHT = 16;

	private static final MatterFurnaceGeometry DARK_MATTER = new MatterFurnaceGeometry(178, 57, 49, 73, 179, 1);
	private static final MatterFurnaceGeometry RED_MATTER = new MatterFurnaceGeometry(209, 76, 65, 88, 210, 0);

	public static MatterFurnaceGeometry of(FurnaceLevel level) {
		return level == FurnaceLevel.RED_MATTER ? RED_MATTER : DARK_MATTER;
	}

	/** Top of a flame of this height, 0 to 12, on the screen. */
	public static int flameY(int flame) {
		return FLAME_TOP + FLAME_FULL - flame;
	}

	/** Its top in the picture: a low flame is the foot of the whole one. */
	public static int flamePictureY(int flame) {
		return FLAME_FULL - flame;
	}

	public static int flameHeight(int flame) {
		return flame + FLAME_ROOT;
	}

	public int arrowWidth(int arrow) {
		return arrow + arrowMore;
	}
}
