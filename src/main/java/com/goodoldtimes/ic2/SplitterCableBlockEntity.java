package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The conductor of the EU-splitter cable. Every 20 ticks it looks for a strong redstone signal:
 * powered, it leaves the network (the lookup finds no node in it); unpowered, it comes back. The
 * block is active while the cable is part of the network. Whether it is cut is not saved: after a
 * load it is in the network until its first look.
 */
public class SplitterCableBlockEntity extends CableBlockEntity {
	/** Ticks between two looks at the redstone signal. */
	private static final int LOOK_PERIOD = 20;

	private int ticksToLook;
	private boolean inNetwork = true;

	public SplitterCableBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2.EU_SPLITTER_CABLE, pos, state);
	}

	/** Whether the cable conducts now; the lookup answers no node while this is false. */
	public boolean inNetwork() {
		return inNetwork;
	}

	/** Server ticker: every 20 ticks, a strong signal cuts the cable from the network, and its absence brings it back. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, SplitterCableBlockEntity splitter) {
		if (!(level instanceof ServerLevel serverLevel) || splitter.ticksToLook-- > 0) {
			return;
		}
		splitter.ticksToLook = LOOK_PERIOD - 1;
		boolean powered = level.getDirectSignalTo(pos) > 0;
		if (powered == splitter.inNetwork) {
			splitter.inNetwork = !powered;
			if (powered) {
				Ic2Energy.nodeRemoved(serverLevel, pos);
			} else {
				Ic2Energy.nodeAdded(serverLevel, pos);
			}
		}
		BlockState current = level.getBlockState(pos);
		if (current.getValue(CableBlock.ACTIVE) != splitter.inNetwork) {
			level.setBlock(pos, current.setValue(CableBlock.ACTIVE, splitter.inNetwork), Block.UPDATE_ALL);
		}
	}
}
