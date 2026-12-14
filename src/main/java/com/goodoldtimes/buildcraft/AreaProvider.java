package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.builders.Box;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * A block entity that offers a box to the machine beside it (the quarry, the filler, the architect
 * table) and can be taken out of the world once the box is used. The land mark is one
 * ({@code docs/modpack/buildcraft-marcos.md}, section A área para as máquinas).
 */
public interface AreaProvider {
	/** The neighbours asked, in order: x+1, x-1, z+1, z-1, y+1, y-1. */
	Direction[] NEIGHBOURS = { Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH, Direction.UP, Direction.DOWN };

	/** The box offered, corners inclusive, in world coordinates. */
	Box box();

	/** Takes the provider out of the world (for marks: every mark of the group, each dropped as an item). */
	void removeFromWorld();

	/**
	 * The first of the six neighbours of {@code pos} that is an area provider, in {@link #NEIGHBOURS}
	 * order; null when none is. A neighbour whose chunk is not loaded is passed over, so asking never
	 * loads a chunk.
	 */
	static @Nullable AreaProvider nearby(Level level, BlockPos pos) {
		for (Direction direction : NEIGHBOURS) {
			BlockPos at = pos.relative(direction);
			if (level.isLoaded(at) && level.getBlockEntity(at) instanceof AreaProvider provider) {
				return provider;
			}
		}
		return null;
	}
}
