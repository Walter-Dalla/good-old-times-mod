package com.goodoldtimes.ic2.explosion;

/**
 * What the IC2 explosion rules read from the world, by block position. The rules never change
 * the world: they return what to destroy, and the binding removes it afterwards.
 */
public interface ExplosionWorld {
	/** Blast resistance of the block at the position; negative for air. */
	double resistance(int x, int y, int z);

	/** Whether the block may be destroyed even with an absorption above 1000. */
	boolean whitelisted(int x, int y, int z);

	/** Whether the position is loaded; an explosion never loads a chunk. */
	boolean loaded(int x, int y, int z);

	/** Lowest layer that holds blocks (inclusive). */
	int minY();

	/** Highest layer that holds blocks (inclusive). */
	int maxY();
}
