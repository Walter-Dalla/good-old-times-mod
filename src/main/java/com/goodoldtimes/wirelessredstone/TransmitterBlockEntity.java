package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A block with a wireless transmitter. */
public final class TransmitterBlockEntity extends WirelessPartCore.TunedHost implements WirelessNode.Transmitter {
	public TransmitterBlockEntity(BlockPos pos, BlockState state) {
		super(WirelessParts.TRANSMITTER_ENTITY, pos, state);
	}

	@Override
	protected HostCore newCore() {
		return new WirelessPartCore(PartRule.TRANSMITTER, 0, 0);
	}

	@Override
	public boolean transmits() {
		WirelessPartCore part = part();
		return part != null && part.transmits();
	}
}
