package com.goodoldtimes.ee2.tool;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The matter swords. */
public class MatterSwordItem extends MatterToolItem {
	public MatterSwordItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB) ? spec.speedAt(charge(stack)) : spec.elsewhere();
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB);
	}
}
