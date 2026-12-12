package com.goodoldtimes.buildcraft;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block that may refuse the arm a pipe draws towards it. It only changes the drawn connection:
 * what goes through a pipe follows the working one ({@link GenericPipeBlock#connects}).
 */
public interface PipeConnectable {
	/** Whether a pipe on the {@code face} side of this block, in {@code state}, may be drawn joined to it. */
	boolean acceptsPipe(BlockState state, Direction face);
}
