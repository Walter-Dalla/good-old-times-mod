package com.goodoldtimes.ic2.generator;

/**
 * The fluid slot of the geothermal generator (lava) or of the water mill (water), as the world
 * side sees it.
 */
public interface TankSlot {
	/** What the slot holds, for the generator's own fluid. */
	enum Fill {
		/** Empty, or anything that is not a container of the generator's fluid. */
		NONE,
		/** A bucket of the fluid. */
		BUCKET,
		/** A cell of the fluid ({@code lava_cell}, {@code water_cell}). */
		CELL
	}

	Fill fill();

	/** Empties what the slot holds: a bucket becomes an empty bucket, a cell is consumed. */
	void drain();
}
