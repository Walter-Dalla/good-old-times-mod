package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.factory.MiningWellRule;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The mining well's MJ store, found by the MJ lookup on every face. */
public class MiningWellBlockEntity extends BlockEntity {
	private final MjBuffer buffer = MiningWellRule.newBuffer();

	public MiningWellBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftFactory.MINING_WELL_BLOCK_ENTITY, pos, state);
	}

	/** What the MJ lookup finds on every face. */
	public MjReceiver mjReceiver() {
		return buffer;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, MiningWellBlockEntity well) {
	}
}
