package com.goodoldtimes.ee2.energy;

/**
 * The machines on the six sides of one, in the order every scan follows: up, down, south, north, east, west.
 * Asked again for each packet, so the game's side of it may look at the world each time.
 */
@FunctionalInterface
public interface Neighbours {
	int SIDES = 6;

	/** The machine on {@code side}, 0 to 5, or null when there is none. */
	EmcNode at(int side);

	/** Fixed machines; null = none on that side. */
	static Neighbours of(EmcNode up, EmcNode down, EmcNode south, EmcNode north, EmcNode east, EmcNode west) {
		EmcNode[] nodes = {up, down, south, north, east, west};
		return side -> nodes[side];
	}
}
