package com.goodoldtimes.buildcraft.energy;

/** The six faces a block receives MJ through, free of any game class. */
public enum MjSide {
	DOWN,
	UP,
	NORTH,
	SOUTH,
	WEST,
	EAST;

	/** The face on the other side of the block. */
	public MjSide opposite() {
		return switch (this) {
			case DOWN -> UP;
			case UP -> DOWN;
			case NORTH -> SOUTH;
			case SOUTH -> NORTH;
			case WEST -> EAST;
			case EAST -> WEST;
		};
	}
}
