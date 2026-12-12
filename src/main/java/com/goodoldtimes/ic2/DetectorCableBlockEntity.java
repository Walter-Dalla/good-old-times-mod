package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The conductor of the EU-detector cable. Every 20 ticks it reads the energy the network has
 * carried through it; from the second reading on, it is active while the total grew since the
 * reading before, and the block gives redstone then. The last reading is not saved: after a load
 * the first reading only sets the reference.
 */
public class DetectorCableBlockEntity extends CableBlockEntity {
	/** Ticks between two readings. */
	private static final int READING_PERIOD = 20;
	private static final long NO_READING = -1L;

	private int ticks;
	private long lastReading = NO_READING;

	public DetectorCableBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2.EU_DETECTOR_CABLE, pos, state);
	}

	/** Server ticker: a reading every 20 ticks, and the neighbours told when {@code active} changes. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, DetectorCableBlockEntity detector) {
		if (!(level instanceof ServerLevel serverLevel) || detector.ticks++ % READING_PERIOD != 0) {
			return;
		}
		long reading = Ic2Energy.network(serverLevel).totalConducted(Ic2Energy.euPos(pos));
		if (detector.lastReading != NO_READING) {
			boolean active = reading > detector.lastReading;
			BlockState current = level.getBlockState(pos);
			if (current.getValue(CableBlock.ACTIVE) != active) {
				level.setBlock(pos, current.setValue(CableBlock.ACTIVE, active), Block.UPDATE_ALL);
			}
		}
		detector.lastReading = reading;
	}
}
