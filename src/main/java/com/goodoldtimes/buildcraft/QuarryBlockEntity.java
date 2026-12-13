package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.factory.QuarryArm;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The quarry in the world: its MJ store, found by the MJ lookup on every face. */
public class QuarryBlockEntity extends BlockEntity {
	private final MjBuffer buffer = new MjBuffer(QuarryArm.BUILD_MIN_RECEIVED, QuarryArm.BUILD_MAX_RECEIVED,
			QuarryArm.BUILD_ACTIVATION, QuarryArm.CAPACITY);
	private final MjReceiver receiver = FactoryMachine.receiver(buffer, buffer::powerRequest);

	public QuarryBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftFactory.QUARRY_BLOCK_ENTITY, pos, state);
	}

	/** What the MJ lookup finds on every face. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, QuarryBlockEntity quarry) {
		quarry.buffer.tick(level.getGameTime());
	}
}
