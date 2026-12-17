package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The forester in the world. */
public class ForesterBlockEntity extends MillBlockEntity {
	public ForesterBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryMills.FORESTER_ENTITY, pos, state, 1, new MjBuffer(10, 50, 200, 500));
	}

	@Override
	protected boolean work() {
		return false;
	}

	@Override
	protected void fire() {
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return false;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}
}
