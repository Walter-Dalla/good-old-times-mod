package com.goodoldtimes.ee2.tool;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The matter axes. */
public class MatterAxeItem extends MatterToolItem {
	public MatterAxeItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return isWood(state) ? spec.speedAt(charge(stack)) : spec.elsewhere();
	}

	static boolean isWood(BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_AXE);
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return isWood(state);
	}
}
