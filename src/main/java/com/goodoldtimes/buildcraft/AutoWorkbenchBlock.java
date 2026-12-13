package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The automatic crafting table, {@code good-old-times:auto_workbench}. A click opens its screen,
 * except with a pipe in hand, which is placed against it instead.
 */
public class AutoWorkbenchBlock extends BaseEntityBlock {
	public AutoWorkbenchBlock(Properties properties) {
		super(properties);
	}

	/** A pipe in hand goes on to its own use (placing it); any other item opens the screen. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof GenericPipeBlock) {
			return InteractionResult.PASS;
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** A click with an empty hand, or an item that is no pipe, opens the screen. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof AutoWorkbenchBlockEntity table) {
			player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> AutoWorkbenchMenu.server(containerId, inventory, table),
					Component.translatable("container." + GoodOldTimes.MOD_ID + "." + BuildCraftFactoryMachines.AUTO_WORKBENCH_ID)));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new AutoWorkbenchBlockEntity(pos, state);
	}
}
