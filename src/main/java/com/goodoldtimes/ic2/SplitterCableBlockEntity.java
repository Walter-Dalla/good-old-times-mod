package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The conductor of the EU-splitter cable. */
public class SplitterCableBlockEntity extends CableBlockEntity {
	public SplitterCableBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2.EU_SPLITTER_CABLE, pos, state);
	}
}
