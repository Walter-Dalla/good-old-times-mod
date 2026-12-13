package com.goodoldtimes.compactsolars;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.Wrenchable;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the three solar arrays, by its {@link SolarArrayKind}: no facing, no lit look. Right click
 * without sneaking opens its screen; the wrench takes it out whole and never turns it.
 */
public class SolarArrayBlock extends BaseEntityBlock implements Wrenchable {
	private final SolarArrayKind kind;

	public SolarArrayBlock(SolarArrayKind kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	public SolarArrayKind kind() {
		return kind;
	}

	@Override
	public WrenchRule.Target wrenchTarget() {
		return switch (kind) {
			case LV -> WrenchRule.Target.LV_SOLAR_ARRAY;
			case MV -> WrenchRule.Target.MV_SOLAR_ARRAY;
			case HV -> WrenchRule.Target.HV_SOLAR_ARRAY;
		};
	}

	/** A wrench acts before the array's screen. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		return Wrenchable.useItemOn(stack, level, pos, player, hand, hitResult);
	}

	/** Right click without sneaking opens the array's screen. */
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
		return new SolarArrayBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, CompactSolars.BLOCK_ENTITY, SolarArrayBlockEntity::serverTick);
	}
}
