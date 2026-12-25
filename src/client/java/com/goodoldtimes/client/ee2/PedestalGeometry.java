package com.goodoldtimes.client.ee2;

/** Where the pedestal's screen writes and how its held item stands, as in the original. No game class. */
public final class PedestalGeometry {
	public static final int SCREEN_WIDTH = 175;
	public static final int SCREEN_HEIGHT = 135;
	/** Width and height of the picture's file; the screen covers only a part of it. */
	public static final int PICTURE_SIZE = 256;
	public static final int TITLE_X = 60;
	public static final int TITLE_Y = 6;
	public static final int INVENTORY_LABEL_X = 8;
	public static final int INVENTORY_LABEL_Y = SCREEN_HEIGHT - 96 + 2;
	public static final int LABEL_COLOUR = 0xFF404040;

	/** Side of the held item's picture, in blocks. */
	public static final float ITEM_SCALE = 1.0F / 3.0F;
	/** Height, in the block, that the original draws around; a quarter of the picture is below it. */
	private static final float ITEM_ANCHOR = 0.8F;
	private static final float PART_BELOW_ANCHOR = 0.25F;

	private PedestalGeometry() {
	}

	/** Height of the middle of the held item's picture above the foot of the block. */
	public static float itemHeight() {
		return ITEM_ANCHOR + (0.5F - PART_BELOW_ANCHOR) * ITEM_SCALE;
	}

	/**
	 * Degrees to turn the picture around the vertical axis so that whoever placed the block sees its front.
	 *
	 * @param frontYaw the yaw of the side the front looks to: 0 south, 90 west, 180 north, 270 east
	 */
	public static float itemTurn(float frontYaw) {
		return (360.0F - frontYaw) % 360.0F;
	}
}
