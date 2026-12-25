package com.goodoldtimes.ee2.nova;

/**
 * What {@link BlastRule} reads from the world, by block position. The rule never changes the world: it returns what to
 * destroy, and the caller removes it.
 */
public interface BlastWorld {
	/** Whether the position is loaded and inside the height of the world. Elsewhere a ray goes on as through air and destroys nothing. */
	boolean loaded(int x, int y, int z);

	/** Whether there is nothing at the position. The resistances are asked only where there is something. */
	boolean air(int x, int y, int z);

	/** Blast resistance the block was declared with; 0 for the blocks of {@link BlastRule#UNDECLARED}. */
	float resistance(int x, int y, int z);

	/** Blast resistance of the block in the state it is in, which may be another (foam in a cable, a matter block). */
	float resistanceInPlace(int x, int y, int z);
}
