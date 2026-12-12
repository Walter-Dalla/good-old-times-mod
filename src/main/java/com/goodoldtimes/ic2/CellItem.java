package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The empty cell of IndustrialCraft 2: used while looking at a water or lava source within reach,
 * it takes the source and becomes a water or lava cell. As in 1.2.5 the line of sight only stops at
 * liquid sources: it passes through flowing liquid to the source behind it, and flowing liquid alone
 * is never taken. A block the player may not change, or an inventory with no room for the filled
 * cell, does nothing. No sound, as in 1.2.5.
 */
public class CellItem extends Item {
	public CellItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		ItemStack stack = player.getItemInHand(hand);
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
			return InteractionResult.PASS;
		}
		ItemStack filled = filledFrom(level.getBlockState(pos), level, pos);
		if (filled.isEmpty() || !fits(player, filled)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			stack.consume(1, player);
			player.getInventory().add(filled);
		}
		return InteractionResult.SUCCESS;
	}

	/** One water or lava cell for a water or lava source block; empty for anything else. */
	private static ItemStack filledFrom(BlockState state, Level level, BlockPos pos) {
		if (state.getBlock() == Blocks.WATER && level.getFluidState(pos).isSourceOfType(Fluids.WATER)) {
			return new ItemStack(Ic2Materials.WATER_CELL);
		}
		if (state.getBlock() == Blocks.LAVA && level.getFluidState(pos).isSourceOfType(Fluids.LAVA)) {
			return new ItemStack(Ic2Materials.LAVA_CELL);
		}
		return ItemStack.EMPTY;
	}

	/** The filled cell joins a stack with room or an empty slot, before the empty cell is used up (as in 1.2.5). */
	private static boolean fits(Player player, ItemStack filled) {
		return player.getInventory().getSlotWithRemainingSpace(filled) >= 0 || player.getInventory().getFreeSlot() >= 0;
	}
}
