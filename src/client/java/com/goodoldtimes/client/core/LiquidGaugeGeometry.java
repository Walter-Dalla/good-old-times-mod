package com.goodoldtimes.client.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Which rows of a liquid gauge are filled, and with which rows of the liquid's sprite. BuildCraft
 * 3.1.5 and Forestry 1.4.4.5 follow the same three rules in every tank screen (cited:
 * {@code buildcraft/energy/GuiCombustionEngine.java} and {@code forestry/energy/GuiEngineBronze.java};
 * the bio generator and factory screens of Forestry repeat the statements of the latter):
 * <ol>
 * <li>Rows: whole tiles stand on the bottom of the gauge and the piece on top is as tall as the rows
 * left. That short piece starts at the sprite's first row, so it is the sprite's bottom that is
 * missing (GuiCombustionEngine:64-76, GuiEngineBronze:68-80).</li>
 * <li>Scale: drawn whole, over the empty part too, after the liquid; a gauge without one filled row
 * gets neither (GuiCombustionEngine:32, 36 and 80; GuiEngineBronze:37, 41 and 84).</li>
 * <li>Colour: the sprite's own, under a white draw colour (GuiCombustionEngine:26,
 * GuiEngineBronze:26).</li>
 * </ol>
 */
public final class LiquidGaugeGeometry {
	/**
	 * A piece of the liquid.
	 *
	 * @param y from the top of the gauge to the top of the piece
	 * @param h height of the piece
	 * @param v first row of the sprite it shows
	 */
	public record Piece(int y, int h, int v) {
	}

	/** Corner of the scale on every tank screen's sheet. */
	static final int SCALE_U = 176;
	static final int SCALE_V = 0;
	/** Height of the scale on the sheets: two rows more than the gauges. */
	private static final int SCALE_HEIGHT = 60;

	private LiquidGaugeGeometry() {
	}

	/**
	 * Rows of a gauge of {@code height} that {@code amount} fills, rounded down, as the originals scale
	 * their tanks (forestry/energy/EngineBronze.java:183; buildcraft/energy/EngineIron.java:141 does it
	 * in floating point, with the same result for every amount of its tank). Kept from 0 to
	 * {@code height}; 0 with no capacity.
	 */
	public static int filled(long amount, long capacity, int height) {
		if (amount <= 0 || capacity <= 0) {
			return 0;
		}
		return (int) Math.min(height, amount * height / capacity);
	}

	/** Rows of the scale drawn over a gauge with {@code filled} rows of liquid: all of them, or none without liquid. */
	public static int scaleRows(int filled) {
		return filled > 0 ? SCALE_HEIGHT : 0;
	}

	/** The pieces that fill the lowest {@code filled} rows of a gauge of {@code height}, from the bottom up. */
	public static List<Piece> pieces(int height, int filled, int tile) {
		List<Piece> pieces = new ArrayList<>();
		int bottom = height;
		for (int rows = filled; rows > 0; rows -= tile) {
			int h = Math.min(rows, tile);
			pieces.add(new Piece(bottom - h, h, 0));
			bottom -= h;
		}
		return pieces;
	}
}
