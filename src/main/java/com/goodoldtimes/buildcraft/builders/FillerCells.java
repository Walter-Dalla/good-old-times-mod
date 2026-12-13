package com.goodoldtimes.buildcraft.builders;

/**
 * The world around a filler as its patterns see it, free of any game class. The filler block
 * entity implements it: it says which cells are soft or unbreakable, places the material it
 * holds and breaks blocks, and gives its own position and the height bounds of the flattener.
 */
public interface FillerCells {
	/**
	 * Whether the cell counts as empty for the patterns: air, and the blocks the block entity
	 * declares soft (in BuildCraft 3.1.5, tall grass, snow layer and water).
	 */
	boolean soft(int x, int y, int z);

	/** Whether the cell is never broken by a pattern (bedrock and lava). */
	boolean unbreakable(int x, int y, int z);

	/**
	 * Places the material the filler holds at the cell. The original uses the item on the top
	 * face of the cell below, so the block goes where an item used by a player would put it.
	 */
	void place(int x, int y, int z);

	/** Breaks the block at the cell, dropping what it drops, and leaves air. */
	void breakBlock(int x, int y, int z);

	int machineX();

	int machineY();

	int machineZ();

	/** The lowest height the flattener fills down to: the level's minimum build height. */
	int bottomY();

	/** The highest height the flattener clears up to, whatever the box top. */
	int topY();
}
