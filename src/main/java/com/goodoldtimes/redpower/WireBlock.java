package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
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

	/** The same from every direction, the null one too, which is dust one block higher or lower asking ({@code BlockMicro.java:21-28}). */
	@Override
	protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
		return level.getBlockEntity(pos) instanceof MicroHostBlockEntity host && host.core() instanceof WireCore wire && wire.joinsRedstone();
	}
}
