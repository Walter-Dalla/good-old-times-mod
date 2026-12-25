package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A block with a wireless receiver. */
public final class ReceiverBlockEntity extends MicroHostBlockEntity {
	public ReceiverBlockEntity(BlockPos pos, BlockState state) {
		super(WirelessParts.RECEIVER_ENTITY, pos, state);
	}

	@Override
	protected HostCore newCore() {
		return new WirelessPartCore(PartRule.RECEIVER, 0, 0);
	}
}
