package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.energy.CollectorLevel;

/** Where the screens of the energy collectors draw and write, as in the original. No game class. */
public final class CollectorGeometry {
	/** Width and height of the pictures' files; a screen covers only a part of it. */
	public static final int PICTURE_SIZE = 256;
	public static final int LABEL_COLOUR = 0xFF404040;
	public static final int STORE_TEXT_Y = 32;
	public static final int KLEIN_TEXT_Y = 44;
	/** Rows of the sun in the picture; light 14 to 16 asks for more, and the rows above it are empty. */
	private static final int SUN_ROWS = 13;
	private static final int GAUGE_V = 166;
	private static final int GAUGE_HEIGHT = 10;

	/** A part of the picture, from {@code u}, {@code v}, drawn at {@code x}, {@code y} of the screen. */
	public record Piece(int x, int y, int u, int v, int width, int height) {
		public boolean isEmpty() {
			return width <= 0 || height <= 0;
		}
	}

	private CollectorGeometry() {
	}

	public static int screenWidth(CollectorLevel level) {
		return switch (level) {
			case MK1 -> 176;
			case MK2 -> 200;
			case MK3 -> 218;
		};
	}

	public static int screenHeight(CollectorLevel level) {
		return level == CollectorLevel.MK1 ? 166 : 165;
	}

	/** Both numbers start here. */
	public static int textX(CollectorLevel level) {
		return switch (level) {
			case MK1 -> 60;
			case MK2 -> 75;
			case MK3 -> 91;
		};
	}

	/** Grows upwards with the light, 1 to 16. */
	public static Piece sun(CollectorLevel level, int light) {
		int rows = Math.min(light, SUN_ROWS);
		return new Piece(right(level) - 12, 49 - rows, screenWidth(level) + (level == CollectorLevel.MK1 ? 1 : 2), SUN_ROWS - rows, 12, rows);
	}

	/** Grows upwards from one row, at 0, to 25. */
	public static Piece progress(CollectorLevel level, int progress) {
		return new Piece(right(level), 55 - progress, screenWidth(level) + (level == CollectorLevel.MK1 ? 0 : 1), 38 - progress, 10, progress + 1);
	}

	public static Piece storeGauge(CollectorLevel level, int width) {
		return new Piece(gaugeX(level), 18, 0, GAUGE_V, width, GAUGE_HEIGHT);
	}

	public static Piece kleinGauge(CollectorLevel level, int width) {
		return new Piece(gaugeX(level), 58, 0, GAUGE_V, width, GAUGE_HEIGHT);
	}

	private static int right(CollectorLevel level) {
		return switch (level) {
			case MK1 -> 138;
			case MK2 -> 154;
			case MK3 -> 172;
		};
	}

	private static int gaugeX(CollectorLevel level) {
		return switch (level) {
			case MK1 -> 64;
			case MK2 -> 80;
			case MK3 -> 98;
		};
	}
}
