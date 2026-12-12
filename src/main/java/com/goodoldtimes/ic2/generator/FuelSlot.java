package com.goodoldtimes.ic2.generator;

/** The fuel slot of the generator, as the world side sees it. */
public interface FuelSlot {
	/** Whether the slot holds a lava bucket, which the generator never takes. */
	boolean lavaBucket();

	/** The game's furnace burn time of the item in the slot, in ticks; 0 when empty or not a fuel. */
	int burnTime();

	/** Takes one item from the slot, leaving its crafting remainder when it has one. */
	void consume();
}
