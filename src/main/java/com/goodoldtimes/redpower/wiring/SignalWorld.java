package com.goodoldtimes.redpower.wiring;

import java.util.Collection;
import java.util.List;

/** The world as {@link SignalEngine} sees it. No Minecraft class. */
public interface SignalWorld {
	/** A block position. */
	record Cell(int x, int y, int z) {
		/** The neighbour on a face, 0-5 = down, up, north, south, west, east. */
		public Cell at(int face) {
			return switch (face) {
				case 0 -> new Cell(x, y - 1, z);
				case 1 -> new Cell(x, y + 1, z);
				case 2 -> new Cell(x, y, z - 1);
				case 3 -> new Cell(x, y, z + 1);
				case 4 -> new Cell(x - 1, y, z);
				case 5 -> new Cell(x + 1, y, z);
				default -> throw new IllegalArgumentException("face " + face);
			};
		}
	}

	/** Null: no node of ours, or the chunk is not loaded (never loads one). */
	SignalNode node(Cell cell);

	/**
	 * What the game gives through that place: 0, the dust's level 1-15, or 255 for any other source; dust, our wires and
	 * arrays give 0 here. That last part is what reaches the place through a solid block: dust lying at the place itself
	 * gives its level.
	 */
	int outside(Cell cell, int place);

	/**
	 * May a connection go around the corner through this cell.
	 *
	 * @param cell the cell the connection crosses, between the two wires
	 * @param face the face on which the wire that asks lies, in its own cell
	 * @param towards the direction in which that wire leaves its cell to enter this one
	 * @see WireMask#closesCorner
	 */
	boolean cornerOpen(Cell cell, int face, int towards);

	/**
	 * The strength that a network of this cell keeps, on the lane whose lowest channel is given, because it came from a
	 * chunk that is not there now: to the engine a source of that strength. 0 for none.
	 */
	default int held(Cell cell, int net, int channel) {
		return 0;
	}

	/** Whether the engine is to say where the strengths of a cell come from: {@link #fed}. */
	default boolean remembers(Cell cell) {
		return false;
	}

	/**
	 * What gives a network of a cell the strength it has, told at each look that finds it right and after each that works
	 * it out: every place that gives as much. None when it feeds itself, has nothing, or has it by {@link #held} alone.
	 *
	 * @param channel the lowest of the lane
	 * @param places those that give it from the cell straight beside
	 * @param around those that give it around an outer corner
	 */
	default void fed(Cell cell, int net, int channel, int strength, int places, int around) {
	}

	/** After the flood, once per wire cell whose strength changed: tell the game. */
	void changed(Cell cell);

	/**
	 * The game's dust within the 63 positions of this wire cell computes its level again NOW, from the strengths as
	 * written; nothing else is told.
	 */
	void settleDust(Cell cell);

	/** {@link #settleDust(Cell)} for the wires of a network, all written: dust near many of them needs only one look. */
	default void settleDust(Collection<Cell> cells) {
		cells.forEach(this::settleDust);
	}

	/**
	 * The cells beside dust that {@link #settleDust} put to a lower level since this was last asked, whatever is in them, and
	 * those of the wires no stronger than dust that held some up: by them the engine follows a loop that goes from one wire to
	 * another through dust, and finds the wires that keep the same dust lit for each other.
	 */
	default Collection<Cell> besideFallenDust() {
		return List.of();
	}
}
