package com.goodoldtimes.ic2.energy;

/**
 * A face of a block, in the game's direction order. North is towards negative z, west towards
 * negative x. The order matters: discovery tries the neighbours of a node in this order.
 */
public enum EuSide {
	DOWN(0, -1, 0),
	UP(0, 1, 0),
	NORTH(0, 0, -1),
	SOUTH(0, 0, 1),
	WEST(-1, 0, 0),
	EAST(1, 0, 0);

	private final int dx;
	private final int dy;
	private final int dz;

	EuSide(int dx, int dy, int dz) {
		this.dx = dx;
		this.dy = dy;
		this.dz = dz;
	}

	public int dx() {
		return dx;
	}

	public int dy() {
		return dy;
	}

	public int dz() {
		return dz;
	}

	/** The face pointing the other way. */
	public EuSide opposite() {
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
