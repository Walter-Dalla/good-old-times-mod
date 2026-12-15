package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The block entity of the 13 logistics pipes, {@code good-old-times:logistics_pipe}. */
public class LogisticsPipeBlockEntity extends ItemPipeBlockEntity {
	private final LogisticsPipeKind logisticsKind;

	public LogisticsPipeBlockEntity(BlockPos pos, BlockState state) {
		super(LogisticsBlocks.PIPE, pos, state);
		if (!(state.getBlock() instanceof LogisticsPipeBlock block)) {
			throw new IllegalArgumentException("a logistics pipe block entity on " + state);
		}
		this.logisticsKind = block.logisticsKind();
	}

	public LogisticsPipeKind logisticsKind() {
		return logisticsKind;
	}
}
