package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The conductor of the EU-detector cable. */
public class DetectorCableBlockEntity extends CableBlockEntity {
	public DetectorCableBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2.EU_DETECTOR_CABLE, pos, state);
	}
}
