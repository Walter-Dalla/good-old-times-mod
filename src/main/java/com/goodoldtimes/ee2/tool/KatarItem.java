package com.goodoldtimes.ee2.tool;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The red katar: the red shears, axe, hoe and sword in one. */
public class KatarItem extends MatterToolItem {
	public KatarItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		// Plants first: a vine counts as wood for the game's axes.
		return MatterShearsItem.plantSpeed(state, spec.speed(), groundSpeed(state, charge(stack)));
	}

	private float groundSpeed(BlockState state, int charge) {
		if (MatterHoeItem.isSoil(state)) {
			return ToolSpecs.RED_HOE.speedAt(charge);
		}
		return MatterAxeItem.isWood(state) ? ToolSpecs.RED_AXE.speedAt(charge) : spec.elsewhere();
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB);
	}
}
