package com.goodoldtimes.ee2.tool;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The red morning star: the red pickaxe, shovel and hammer in one. */
public class MorningStarItem extends MatterToolItem {
	private static final float EARTH_PER_CHARGE = 4.0F;

	public MorningStarItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		if (breaksMatter(state)) {
			return MATTER_SPEED;
		}
		if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
			return spec.speedAt(charge(stack));
		}
		// Charge helps it on everything else too.
		return (state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? ToolSpecs.RED_SHOVEL.speed() : spec.elsewhere()) + EARTH_PER_CHARGE * charge(stack);
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
	}
}
