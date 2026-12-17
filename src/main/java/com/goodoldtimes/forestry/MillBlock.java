package com.goodoldtimes.forestry;

import java.util.function.BiFunction;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The block of Forestry's three mills; what one does is its block entity's. It looks the same however
 * it is placed, so it has no state, and its block entity renderer draws all of it.
 */
public class MillBlock extends BaseEntityBlock {
	private final BiFunction<BlockPos, BlockState, ? extends MillBlockEntity> blockEntity;

	/** @param blockEntity makes the mill's block entity */
	public MillBlock(Properties properties, BiFunction<BlockPos, BlockState, ? extends MillBlockEntity> blockEntity) {
		super(properties);
		this.blockEntity = blockEntity;
	}

	/** Every mill takes the click, also one with no use for it; a sneaking click does nothing. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MillBlockEntity mill) {
			mill.clicked(player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return blockEntity.apply(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof MillBlockEntity mill) {
				if (tickLevel.isClientSide()) {
					mill.clientTick();
				} else {
					FactoryMachineBlockEntity.serverTick(tickLevel, pos, tickState, mill);
				}
			}
		};
	}
}
