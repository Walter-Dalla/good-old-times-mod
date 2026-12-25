package com.goodoldtimes.ee2.torch;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** What the standing torch and the one on a wall have in common. */
interface InterdictionTorch extends EntityBlock {
	@Override
	default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new InterdictionTorchBlockEntity(pos, state);
	}

	@Override
	default <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : (world, pos, torch, entity) -> tick(world, pos);
	}

	/** Once a tick, and once more at each random tick of the block, as the original. */
	static void tick(Level level, BlockPos pos) {
		if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof InterdictionTorchBlockEntity torch) {
			torch.tick(server);
		}
	}

	static void neighbourChanged(Level level, BlockPos pos) {
		if (level instanceof ServerLevel server && level.hasNeighborSignal(pos)
				&& level.getBlockEntity(pos) instanceof InterdictionTorchBlockEntity torch) {
			torch.powered(server);
		}
	}
}
