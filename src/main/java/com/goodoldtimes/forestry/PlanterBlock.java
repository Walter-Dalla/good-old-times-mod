package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.cultivation.PlanterKind;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the seven planters; which one is its {@link #kind}. Every placement looks and works the same,
 * so it has no facing. A click without sneaking opens its screen. The whole machine is drawn by its
 * block entity renderer.
 */
public class PlanterBlock extends BaseEntityBlock {
	private final PlanterKind kind;

	public PlanterBlock(PlanterKind kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	public PlanterKind kind() {
		return kind;
	}

	/** Opens the screen; a sneaking click does nothing. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			MenuProvider provider = getMenuProvider(state, level, pos);
			if (provider != null) {
				player.openMenu(provider);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PlanterBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, ForestryPlanters.BLOCK_ENTITY, FactoryMachineBlockEntity::serverTick);
	}
}
