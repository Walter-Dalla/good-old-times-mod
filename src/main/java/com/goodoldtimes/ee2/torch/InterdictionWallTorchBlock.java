package com.goodoldtimes.ee2.torch;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/** The interdiction torch on a wall. */
public class InterdictionWallTorchBlock extends WallTorchBlock implements InterdictionTorch {
	private static final double TOWARDS_THE_WALL = 0.27;
	private static final double SMOKE_HEIGHT = 0.7 + 0.22;

	public InterdictionWallTorchBlock(Properties properties) {
		super(ParticleTypes.SMOKE, properties);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, @Nullable Orientation orientation, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbour, orientation, movedByPiston);
		InterdictionTorch.neighbourChanged(level, pos);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		InterdictionTorch.tick(level, pos);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		Direction wall = state.getValue(FACING).getOpposite();
		level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5 + TOWARDS_THE_WALL * wall.getStepX(), pos.getY() + SMOKE_HEIGHT,
				pos.getZ() + 0.5 + TOWARDS_THE_WALL * wall.getStepZ(), 0.0, 0.0, 0.0);
	}
}
