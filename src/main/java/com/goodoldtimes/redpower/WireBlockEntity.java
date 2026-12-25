package com.goodoldtimes.redpower;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A block with a wire, and the covers that share it. */
public class WireBlockEntity extends MicroHostBlockEntity {
	public WireBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerWiring.WIRE_ENTITY, pos, state);
	}

	@Override
	protected HostCore newCore() {
		return WireCore.empty();
	}
}
