package com.goodoldtimes.client.ee2;

/** Where the energy condenser's screen draws and writes, in pixels from its corner, as in the original. No game class. */
public final class CondenserGeometry {
	public static final int SCREEN_WIDTH = 255;
	public static final int SCREEN_HEIGHT = 233;
	/** Width and height of the picture's file; the screen covers only a part of it. */
	public static final int PICTURE_SIZE = 256;
	public static final int EMC_X = 140;
	public static final int EMC_Y = 10;
	public static final int LABEL_COLOUR = 0xFF404040;

	public static final int BAR_X = 33;
	public static final int BAR_Y = 9;
	public static final int BAR_HEIGHT = 10;
	/** Top of the full bar in the picture, below the screen; its left is the picture's. */
	public static final int BAR_PICTURE_Y = 234;

	private CondenserGeometry() {
	}
}
