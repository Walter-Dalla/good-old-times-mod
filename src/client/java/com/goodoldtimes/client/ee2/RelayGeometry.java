package com.goodoldtimes.client.ee2;

import com.goodoldtimes.client.ee2.CollectorGeometry.Piece;
import com.goodoldtimes.ee2.energy.RelayLevel;

/** Where the screens of the antimatter relays draw and write, as in the original. No game class. */
public final class RelayGeometry {
	public static final int TITLE_Y = 6;
	public static final int STOCK_TEXT_Y = 19;
	private static final int GAUGE_HEIGHT = 10;
	/** The strip of the stock comes after that of the stars, 30 wide. */
	private static final int STOCK_GAUGE_U = 30;

	private RelayGeometry() {
	}

	public static int screenWidth(RelayLevel level) {
		return pick(level, 175, 193, 212);
	}

	public static int screenHeight(RelayLevel level) {
		return pick(level, 176, 182, 194);
	}

	public static int titleX(RelayLevel level) {
		return pick(level, 30, 28, 38);
	}

	/** The points of the star being drained start here. */
	public static int drainTextX(RelayLevel level) {
		return pick(level, 64, 81, 101);
	}

	/** The points of the star being charged start here. */
	public static int chargeTextX(RelayLevel level) {
		return pick(level, 116, 133, 153);
	}

	public static int pointsTextY(RelayLevel level) {
		return pick(level, 80, 81, 95);
	}

	public static int stockTextX(RelayLevel level) {
		return pick(level, 90, 107, 127);
	}

	/** Grows upwards; at 0 its foot is still drawn, one row at level 1 and two at the others. */
	public static Piece flame(RelayLevel level, int height) {
		return new Piece(pick(level, 67, 84, 104), pick(level, 36, 36, 51) - height, pieceU(level), 13 - height, 14,
				height + (level == RelayLevel.MK1 ? 1 : 2));
	}

	/** At 0 one column is still drawn. */
	public static Piece arrow(RelayLevel level, int width) {
		return new Piece(pick(level, 91, 108, 128), pick(level, 42, 43, 57), pieceU(level), 14, width + 1, 16);
	}

	public static Piece drainGauge(RelayLevel level, int width) {
		return new Piece(drainTextX(level), pointsTextY(level) - 13, 0, gaugeV(level), width, GAUGE_HEIGHT);
	}

	public static Piece chargeGauge(RelayLevel level, int width) {
		return new Piece(chargeTextX(level), pointsTextY(level) - 13, 0, gaugeV(level), width, GAUGE_HEIGHT);
	}

	public static Piece stockGauge(RelayLevel level, int width) {
		return new Piece(pick(level, 64, 86, 105), 6, STOCK_GAUGE_U, gaugeV(level), width, GAUGE_HEIGHT);
	}

	private static int pieceU(RelayLevel level) {
		return screenWidth(level) + 1;
	}

	private static int gaugeV(RelayLevel level) {
		return screenHeight(level) + 1;
	}

	private static int pick(RelayLevel level, int first, int second, int third) {
		return switch (level) {
			case MK1 -> first;
			case MK2 -> second;
			case MK3 -> third;
		};
	}
}
