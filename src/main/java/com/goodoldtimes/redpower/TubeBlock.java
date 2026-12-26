package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The block of the RedPower 2 tubes, one for the three kinds: which it is, its block entity knows. */
public class TubeBlock extends MicroHostBlock {
	public TubeBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TubeBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!level.isClientSide()) {
			return coreTicker(level);
		}
		return (at, pos, shown, blockEntity) -> {
			if (blockEntity instanceof TubeBlockEntity tube && tube.core() instanceof TubeCore core) {
				core.clientTick();
			}
		};
	}
}
