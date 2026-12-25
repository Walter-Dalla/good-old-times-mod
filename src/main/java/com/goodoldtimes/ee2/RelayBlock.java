package com.goodoldtimes.ee2;

import com.goodoldtimes.ee2.energy.RelayLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** An antimatter relay of one of the three levels. */
public class RelayBlock extends EnergyMachineBlock {
	private final RelayLevel relayLevel;

	public RelayBlock(Properties properties, RelayLevel relayLevel) {
		super(properties);
		this.relayLevel = relayLevel;
	}

	public RelayLevel relayLevel() {
		return relayLevel;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RelayBlockEntity(pos, state);
	}
}
