package com.goodoldtimes.buildcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The mining pipe of BuildCraft Factory 3.1.5: what the mining well leaves in place of each cell it
 * dug, a thin column in the middle of the block, the full height of it. It joins no pipe.
 */
public class MiningPipeBlock extends Block {
	/** The column, a quarter of the block in from each side. */
	private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

	public MiningPipeBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
