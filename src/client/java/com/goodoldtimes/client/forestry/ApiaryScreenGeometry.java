package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Part;

/** Positions the screen of the apiary draws, in the pixels of {@link FactoryScreenGeometry}. */
final class ApiaryScreenGeometry {
	static final int TITLE_X = 70;

	private static final int BAR_X = 54;
	private static final int BAR_BOTTOM = 35;
	private static final int BAR_WIDTH = 5;
	private static final int BAR_HEIGHT = 16;
	/** The five colours of the bar stand side by side on the sheet, from the emptiest. */
	private static final int COLOURS_U = 176;
	private static final int COLOURS_BOTTOM = 108;
	/** Below each of these percentages the bar has the colour of that place; above all, the last one. */
	private static final int[] COLOUR_PERCENT = {5, 30, 60, 90};

	private ApiaryScreenGeometry() {
	}

	/** The life bar, the lowest rows of it; with no queen and no princess (no full mark) there is none. */
	static Part life(int life, int maxLife) {
		int height = scaled(life, maxLife, BAR_HEIGHT);
		if (height == 0) {
			return Part.NOTHING;
		}
		return new Part(BAR_X, BAR_BOTTOM - height, COLOURS_U + BAR_WIDTH * colour(scaled(life, maxLife, 100)), COLOURS_BOTTOM - height,
				BAR_WIDTH, height);
	}

	private static int colour(int percent) {
		int colour = 0;
		while (colour < COLOUR_PERCENT.length && percent >= COLOUR_PERCENT[colour]) {
			colour++;
		}
		return colour;
	}

	/** Kept within the size: the two values reach the screen one after the other. */
	private static int scaled(int life, int maxLife, int size) {
		return Math.clamp(ForestryEngineGeometry.scaled(life, maxLife, size), 0, size);
	}
}
