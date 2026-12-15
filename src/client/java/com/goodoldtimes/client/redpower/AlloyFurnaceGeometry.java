package com.goodoldtimes.client.redpower;

/**
 * Where the alloy furnace's screen draws its flame and its arrow, free of any game class so plain
 * tests can check it. The positions are those of the 1.2.5 screen
 * ({@code docs/modpack/redpower-2-fornalha-de-liga.md}, section Tela), relative to the window.
 */
final class AlloyFurnaceGeometry {
	/** Steps of the flame and of the arrow. */
	static final int FLAME_STEPS = 12;
	static final int ARROW_STEPS = 24;

	private static final int FLAME_X = 17;
	private static final int FLAME_Y = 25;
	private static final int FLAME_WIDTH = 14;
	private static final int ARROW_X = 107;
	private static final int ARROW_Y = 34;
	private static final int ARROW_V = 14;
	private static final int ARROW_HEIGHT = 16;
	/** Left edge of both drawings in the texture, right of the window. */
	private static final int SPRITES_U = 176;

	/** A piece of the texture, from ({@code u}, {@code v}), and where it goes in the window. */
	record Piece(int x, int y, int u, int v, int width, int height) {
	}

	private AlloyFurnaceGeometry() {
	}

	/** {@code value} of {@code total} on a gauge of {@code steps}, rounded down; 0 when the total is 0. */
	static int scaled(int value, int total, int steps) {
		return total == 0 ? 0 : value * steps / total;
	}

	/** The flame with {@code level} of its 12 steps left; it goes out from the top, and level 0 still shows two rows. */
	static Piece flame(int level) {
		int gone = FLAME_STEPS - level;
		return new Piece(FLAME_X, FLAME_Y + gone, SPRITES_U, gone, FLAME_WIDTH, level + 2);
	}

	/** The arrow with {@code level} of its 24 steps done; level 0 still shows one column. */
	static Piece arrow(int level) {
		return new Piece(ARROW_X, ARROW_Y, SPRITES_U, ARROW_V, level + 1, ARROW_HEIGHT);
	}
}
