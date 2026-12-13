package com.goodoldtimes.buildcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block entity of the structure pipe, {@code good-old-times:structure_pipe}: it carries nothing,
 * only its wires and its gate ({@link PipeGate}). A structure pipe placed before it existed has none
 * in the save; the level makes one the first time it is asked for.
 */
public class StructurePipeBlockEntity extends GenericPipeBlockEntity {
	public StructurePipeBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftTransport.STRUCTURE_PIPE, pos, state);
	}
}
