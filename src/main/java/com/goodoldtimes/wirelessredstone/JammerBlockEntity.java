package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A block with a wireless jammer. It is not in the ether: {@link JamServer} knows it by position. */
public final class JammerBlockEntity extends MicroHostBlockEntity {
	public JammerBlockEntity(BlockPos pos, BlockState state) {
		super(WirelessParts.JAMMER_ENTITY, pos, state);
	}

	@Override
	protected HostCore newCore() {
		return new WirelessPartCore(PartRule.JAMMER, 0, 0);
	}
}
