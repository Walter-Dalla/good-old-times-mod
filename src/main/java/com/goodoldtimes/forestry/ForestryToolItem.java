package com.goodoldtimes.forestry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A tool of Forestry, the scoop or a bronze one: every block it breaks wears it by one use, also those that break at
 * once, which the game's own rule spares, and a hit wears it by none. Its tool component must cost nothing per block.
 */
final class ForestryToolItem extends Item {
	ForestryToolItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
		stack.hurtAndBreak(1, miner, EquipmentSlot.MAINHAND);
		return true;
	}
}
