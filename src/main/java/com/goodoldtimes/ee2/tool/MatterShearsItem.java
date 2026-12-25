package com.goodoldtimes.ee2.tool;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The matter shears. */
public class MatterShearsItem extends MatterToolItem {
	private static final float WOOL_SPEED = 5.0F;

	public MatterShearsItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return plantSpeed(state, spec.speed(), spec.elsewhere());
	}

	/** The digging speed of what cuts: {@code onPlants} on leaves, vines and cobweb, {@link #WOOL_SPEED} on wool. */
	static float plantSpeed(BlockState state, float onPlants, float elsewhere) {
		if (state.is(BlockTags.LEAVES) || state.is(Blocks.VINE) || state.is(Blocks.COBWEB)) {
			return onPlants;
		}
		return state.is(BlockTags.WOOL) ? WOOL_SPEED : elsewhere;
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB);
	}
}
