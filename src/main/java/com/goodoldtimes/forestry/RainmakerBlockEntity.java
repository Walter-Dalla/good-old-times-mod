package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The rainmaker in the world. */
public class RainmakerBlockEntity extends MillBlockEntity {
	public RainmakerBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryMills.RAINMAKER_ENTITY, pos, state, 1, new MjBuffer(0, 0, 0, 0));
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
