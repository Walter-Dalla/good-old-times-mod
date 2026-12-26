package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A block with a tube, and the covers that share it. */
public class TubeBlockEntity extends MicroHostBlockEntity {
	public TubeBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerTubes.TUBE_ENTITY, pos, state);
	}

	@Override
	protected HostCore newCore() {
		return TubeCore.empty();
	}

	/** What {@link TubePort#LOOKUP} finds; null for the moment in which the block has no tube yet, or no longer. */
	@Nullable TubePort port() {
		return core() instanceof TubeCore tube ? tube : null;
	}
}
