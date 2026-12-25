package com.goodoldtimes.redpower;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The block of the RedPower 2 wires, one for every kind, colour and face: which it is, its block entity knows. */
public class WireBlock extends MicroHostBlock {
	public WireBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new WireBlockEntity(pos, state);
	}
}
