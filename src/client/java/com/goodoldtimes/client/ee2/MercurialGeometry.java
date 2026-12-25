package com.goodoldtimes.client.ee2;

/** Where the Mercurial Eye's screen writes, as in the original. No game class. */
public final class MercurialGeometry {
	public static final int SCREEN_WIDTH = 171;
	public static final int SCREEN_HEIGHT = 134;
	/** Width and height of the picture's file; the screen covers only a part of it. */
	public static final int PICTURE_SIZE = 256;
	public static final int LABEL_COLOUR = 0xFF404040;

	public static final int TITLE_X = 52;
	public static final int TITLE_Y = 6;
	/** The label and the number of the star. */
	public static final int STAR_X = 5;
	/** The label and the number of the target. */
	public static final int TARGET_X = 124;
	public static final int NAME_Y = 24;
	public static final int VALUE_Y = 34;
	public static final int INVENTORY_LABEL_X = 5;
	public static final int INVENTORY_LABEL_Y = SCREEN_HEIGHT - 90;

	private MercurialGeometry() {
	}
}
