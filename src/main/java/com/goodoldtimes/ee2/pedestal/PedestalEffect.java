package com.goodoldtimes.ee2.pedestal;

/** What a pedestal does with the item it holds. */
public interface PedestalEffect {
	/** Runs every tick of the pedestal, switched on or off: the effect decides by what {@code context} says. */
	void tick(PedestalContext context);
}
