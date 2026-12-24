package com.goodoldtimes.ee2.stone;

import java.util.ArrayList;
import java.util.List;

/**
 * Which blocks one use of the Philosopher's Stone covers, by the face clicked, the shape mode and the charge
 * ({@code docs/modpack/equivalent-exchange-2-pedra.md} § Área). Pure: no game class.
 */
public final class StoneAreaRule {
	public static final int CUBE = 0;
	public static final int LINE = 1;
	public static final int PANEL = 2;
	public static final int MODES = 3;
	public static final int MAX_CHARGE = 4;

	private static final String SNOW_LAYER = "minecraft:snow";

	/** The clicked face, in the order both the original and the game number them; the step points out of it. */
	public enum Face {
		DOWN(0, -1, 0),
		UP(0, 1, 0),
		NORTH(0, 0, -1),
		SOUTH(0, 0, 1),
		WEST(-1, 0, 0),
		EAST(1, 0, 0);

		private final int[] step;

		Face(int x, int y, int z) {
			step = new int[] {x, y, z};
		}
	}

	private StoneAreaRule() {
	}

	/** Whether a click on {@code face} of {@code block} counts for the block below it: the top of a snow layer. */
	public static boolean clicksBelow(String block, Face face) {
		return face == Face.UP && block.equals(SNOW_LAYER);
	}

	/** The mode the toggle key goes to from {@code mode}. */
	public static int nextMode(int mode) {
		return (mode + 1) % MODES;
	}

	/**
	 * The blocks covered, as {x, y, z} from the clicked one, in the order they change: x, then y, then z, each
	 * rising. The cube goes 2 x charge deep and the line charge² deep into the clicked face; the panel lies in it.
	 */
	public static List<int[]> offsets(Face face, int mode, int charge) {
		int depth = switch (mode) {
			case CUBE -> 2 * charge;
			case LINE -> charge * charge;
			case PANEL -> 0;
			default -> throw new IllegalArgumentException("mode " + mode);
		};
		// To each side of the clicked block, across the face.
		int side = mode == LINE ? 1 : charge;
		int[] from = new int[3];
		int[] to = new int[3];
		for (int axis = 0; axis < 3; axis++) {
			int out = face.step[axis];
			from[axis] = out == 0 ? -side : out > 0 ? -depth : 0;
			to[axis] = out == 0 ? side : out < 0 ? depth : 0;
		}
		List<int[]> offsets = new ArrayList<>();
		for (int x = from[0]; x <= to[0]; x++) {
			for (int y = from[1]; y <= to[1]; y++) {
				for (int z = from[2]; z <= to[2]; z++) {
					offsets.add(new int[] {x, y, z});
				}
			}
		}
		return offsets;
	}
}
