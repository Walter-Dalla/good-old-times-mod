package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.energy.MjSide;

import net.minecraft.core.Direction;

/** The rules' {@link MjSide} and the game's {@link Direction}, one for the other. */
public final class MjSides {
	private MjSides() {
	}

	public static MjSide of(Direction direction) {
		return switch (direction) {
			case DOWN -> MjSide.DOWN;
			case UP -> MjSide.UP;
			case NORTH -> MjSide.NORTH;
			case SOUTH -> MjSide.SOUTH;
			case WEST -> MjSide.WEST;
			case EAST -> MjSide.EAST;
		};
	}

	public static Direction direction(MjSide side) {
		return switch (side) {
			case DOWN -> Direction.DOWN;
			case UP -> Direction.UP;
			case NORTH -> Direction.NORTH;
			case SOUTH -> Direction.SOUTH;
			case WEST -> Direction.WEST;
			case EAST -> Direction.EAST;
		};
	}
}
