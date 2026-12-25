package com.goodoldtimes.ee2;

import com.goodoldtimes.ee2.energy.CollectorLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** An energy collector of one of the three levels. */
public class CollectorBlock extends EnergyMachineBlock {
	private final CollectorLevel collectorLevel;

	public CollectorBlock(Properties properties, CollectorLevel collectorLevel) {
		super(properties);
		this.collectorLevel = collectorLevel;
	}

	public CollectorLevel collectorLevel() {
		return collectorLevel;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CollectorBlockEntity(pos, state);
	}
}
