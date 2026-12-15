package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A logistics pipe of one {@link LogisticsPipeKind}: a BuildCraft item pipe that joins every other
 * item pipe. Only a chassis has {@link #TARGET}, the face of the inventory its modules work on.
 */
public class LogisticsPipeBlock extends GenericPipeBlock {
	private final LogisticsPipeKind logisticsKind;

	public LogisticsPipeBlock(LogisticsPipeKind logisticsKind, Properties properties) {
		this.logisticsKind = logisticsKind;
		super(PipeKind.LOGISTICS_PIPE, properties, logisticsKind.chassis());
	}

	public LogisticsPipeKind logisticsKind() {
		return logisticsKind;
	}

	@Override
	protected GenericPipeBlockEntity createPipe(BlockPos pos, BlockState state) {
		return new LogisticsPipeBlockEntity(pos, state);
	}

	@Override
	protected BlockEntityType<? extends GenericPipeBlockEntity> pipeType() {
		return LogisticsBlocks.PIPE;
	}
}
