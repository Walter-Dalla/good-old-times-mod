package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.factory.LiquidContainers;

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
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A can or a capsule of Forestry, empty or filled with one bucket of a liquid. An empty one used
 * while looking at a source block of a liquid it takes removes the block and becomes the filled one;
 * as in 1.2.5 the line of sight only stops at sources, so flowing liquid is never taken. A block the
 * player may not change, or an inventory with no room for the filled one, does nothing. No sound, as
 * in 1.2.5. A filled one is never poured into the world.
 */
public class LiquidContainerItem extends Item {
	private final LiquidContainers.@Nullable Row row;

	/** @param row the row this item is the filled form of, or null for an empty container */
	public LiquidContainerItem(LiquidContainers.@Nullable Row row, Properties properties) {
		super(properties);
		this.row = row;
	}

	/** What this container holds and what it is when empty; null for an empty container. */
	public LiquidContainers.@Nullable Row row() {
		return row;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (row != null) {
			return super.use(level, player, hand);
		}
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		ItemStack stack = player.getItemInHand(hand);
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
			return InteractionResult.PASS;
		}
		// Only a block of liquid: a waterlogged block holds a source too, but is no liquid to remove.
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof LiquidBlock) || !state.getFluidState().isSource()) {
			return InteractionResult.PASS;
		}
		Item filledItem = ForestryContainers.filled(this, state.getFluidState().getType());
		if (filledItem == null) {
			return InteractionResult.PASS;
		}
		ItemStack filled = new ItemStack(filledItem);
		if (!fits(player, filled)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			stack.consume(1, player);
			player.getInventory().add(filled);
		}
		return InteractionResult.SUCCESS;
	}

	/** Asked before the empty one is used up, so the slot of a last one does not count as free (as in 1.2.5). */
	private static boolean fits(Player player, ItemStack filled) {
		return player.getInventory().getSlotWithRemainingSpace(filled) >= 0 || player.getInventory().getFreeSlot() >= 0;
	}
}
