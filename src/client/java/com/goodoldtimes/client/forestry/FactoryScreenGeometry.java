package com.goodoldtimes.client.forestry;

import java.util.ArrayList;
import java.util.List;

/**
 * Positions and sizes the screens of the Forestry processing machines draw, as the 1.2.5 ones do:
 * every x and y is in pixels from the corner of the panel (176 x 166), every u and v from the
 * corner of the 256 x 256 sheet. A part with nothing to show is {@link Part#NOTHING}.
 * <p>
 * The times are the ones the menu carries. The machines count down, so a bar that grows is the
 * whole bar less the time left.
 */
final class FactoryScreenGeometry {
	/** A rectangle of the sheet at (u, v) and the place (x, y) of the panel it is drawn at. */
	record Part(int x, int y, int u, int v, int width, int height) {
		static final Part NOTHING = new Part(0, 0, 0, 0, 0, 0);

		/** Whether there is nothing to draw. */
		boolean isEmpty() {
			return width <= 0 || height <= 0;
		}
	}

	/** Corner of a tank gauge on the panel. */
	record Gauge(int x, int y) {
	}

	private static final int PANEL_WIDTH = 176;
	/** Left edge, on every sheet, of the pieces drawn over the panel. */
	private static final int PIECES_U = 176;

	static final int TITLE_Y = 6;
	static final int RAIN_TANK_TITLE_X = 55;
	static final int CARPENTER_TITLE_X = 66;

	static final int GAUGE_WIDTH = 16;
	static final int GAUGE_HEIGHT = ForestryEngineGeometry.GAUGE_HEIGHT;
	private static final int GAUGE_SCALE_HEIGHT = 60;
	/** Side of a tile of the liquid's sprite, and of an icon of the error sheet. */
	private static final int TILE = 16;

	static final Gauge BOTTLER_GAUGE = new Gauge(53, 17);
	static final Gauge RAIN_TANK_GAUGE = new Gauge(53, 17);
	static final Gauge CARPENTER_GAUGE = new Gauge(16, 14);

	private static final int FILLING_WIDTH = 24;
	private static final int CARPENTER_WIDTH = 45;
	/** Width and full height of the upright bars. */
	private static final int BAR_WIDTH = 4;
	private static final int BAR_HEIGHT = 16;

	private static final int ERROR_X = 4;
	private static final int ERROR_Y = 4;
	private static final int ERROR_COLUMNS = 16;

	private FactoryScreenGeometry() {
	}

	/** The x of a title {@code textWidth} wide that stands in the middle of the panel. */
	static int centredTitleX(int textWidth) {
		return (PANEL_WIDTH - textWidth) / 2;
	}

	/** Rows of a gauge that {@code amount} units fill, 0 to 58. */
	static int gaugeRows(int amount, int capacity) {
		return scaled(amount, capacity, GAUGE_HEIGHT, 0);
	}

	/**
	 * The liquid in a gauge, from the bottom up: tiles of its 16 x 16 sprite, the last one only as
	 * tall as the rows left. Here u and v are inside the sprite: a short tile is the sprite's top.
	 */
	static List<Part> gaugeTiles(Gauge gauge, int amount, int capacity) {
		List<Part> tiles = new ArrayList<>();
		int bottom = gauge.y + GAUGE_HEIGHT;
		for (int rows = gaugeRows(amount, capacity); rows > 0; rows -= TILE) {
			int height = Math.min(rows, TILE);
			tiles.add(new Part(gauge.x, bottom - height, 0, 0, GAUGE_WIDTH, height));
			bottom -= TILE;
		}
		return tiles;
	}

	/** The scale drawn over the liquid of a gauge; nothing while no row is filled. */
	static Part gaugeScale(Gauge gauge, int amount, int capacity) {
		if (gaugeRows(amount, capacity) == 0) {
			return Part.NOTHING;
		}
		return new Part(gauge.x, gauge.y, PIECES_U, 0, GAUGE_WIDTH, GAUGE_SCALE_HEIGHT);
	}

	/** The arrow of the bottler, growing rightwards while a container is filled. */
	static Part bottlerProgress(int fillingTime, int fillingTotalTime) {
		return fillingArrow(fillingTime, fillingTotalTime);
	}

	/** The arrow of the rain tank, the same as the bottler's. */
	static Part rainTankProgress(int fillingTime, int fillingTotalTime) {
		return fillingArrow(fillingTime, fillingTotalTime);
	}

	private static Part fillingArrow(int time, int totalTime) {
		if (time <= 0) {
			return Part.NOTHING;
		}
		return new Part(80, 39, PIECES_U, 74, FILLING_WIDTH - scaled(time, totalTime, FILLING_WIDTH, 0), 16);
	}

	/** The arrow of the carpenter, growing rightwards while it crafts. */
	static Part carpenterProgress(int craftTime, int totalTime) {
		if (craftTime <= 0) {
			return Part.NOTHING;
		}
		return new Part(95, 34, PIECES_U, 74, CARPENTER_WIDTH - scaled(craftTime, totalTime, CARPENTER_WIDTH, 0), 18);
	}

	/** The bar of the centrifuge, growing upwards; with no work (no total time) there is none. */
	static Part centrifugeProgress(int productionTime, int timePerItem) {
		return bar(62, 36, 0, BAR_HEIGHT - scaled(productionTime, timePerItem, BAR_HEIGHT, BAR_HEIGHT));
	}

	/**
	 * The lowest {@code height} rows of an upright bar. The original places the bar's bottom 17
	 * rows under its {@code y} and {@code v}, one more than the bar is tall.
	 */
	private static Part bar(int x, int y, int v, int height) {
		if (height == 0) {
			return Part.NOTHING;
		}
		return new Part(x, y + BAR_HEIGHT + 1 - height, PIECES_U, v + BAR_HEIGHT + 1 - height, BAR_WIDTH, height);
	}

	/** The icon {@code index} of the error sheet (16 icons a row); nothing for a negative index. */
	static Part errorIcon(int index) {
		if (index < 0) {
			return Part.NOTHING;
		}
		return new Part(ERROR_X, ERROR_Y, index % ERROR_COLUMNS * TILE, index / ERROR_COLUMNS * TILE, TILE, TILE);
	}

	/**
	 * {@code value} of {@code total} scaled to {@code size} pixels, rounded down, {@code idle} with
	 * no total. Kept within the size: the two values reach the screen one after the other.
	 */
	private static int scaled(int value, int total, int size, int idle) {
		return total == 0 ? idle : Math.clamp(ForestryEngineGeometry.scaled(value, total, size), 0, size);
	}
}
