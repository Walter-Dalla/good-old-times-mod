package com.goodoldtimes.ee2.tool;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The matter hoes. */
public class MatterHoeItem extends MatterToolItem {
	public MatterHoeItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return isSoil(state) ? spec.speedAt(charge(stack)) : spec.elsewhere();
	}

	/** Dirt of every kind and grass, but no sand, gravel or clay. */
	static boolean isSoil(BlockState state) {
		return state.is(BlockTags.DIRT) || state.is(BlockTags.GRASS_BLOCKS) || state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH);
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return false;
	}
}
