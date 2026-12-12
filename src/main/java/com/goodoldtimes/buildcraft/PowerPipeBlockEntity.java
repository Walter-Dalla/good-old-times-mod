package com.goodoldtimes.buildcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The block entity of the pipes that carry MJ, {@code good-old-times:power_pipe}. */
public class PowerPipeBlockEntity extends GenericPipeBlockEntity {
	public PowerPipeBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftTransport.POWER_PIPE, pos, state);
	}
}
