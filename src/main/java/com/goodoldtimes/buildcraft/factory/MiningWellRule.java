package com.goodoldtimes.buildcraft.factory;

import java.util.List;
import java.util.function.Consumer;

import com.goodoldtimes.buildcraft.energy.MjBuffer;

/**
 * The mining well of BuildCraft Factory 3.1.5, free of any game class: on each working tick it pays
 * {@link #WORK_COST} MJ, goes down its own column of mining pipe and turns the first other cell
 * into mining pipe, sending out what that block drops. A cell below the world or one that blocks
 * stops it asking power pipes for MJ; the work itself never looks at that: fed straight by an
 * engine, a stopped well keeps paying and looking down, and digs again once the cell is free.
 */
public final class MiningWellRule {
	/** The values of the well's MJ store. */
	public static final int MIN_RECEIVED = 25;
	public static final int MAX_RECEIVED = 25;
	public static final int ACTIVATION = 25;
	public static final int CAPACITY = 1000;
	/** MJ one dig costs, taken whole or not at all. */
	public static final int WORK_COST = 25;

	/** The column under the well, as the rule sees it, by height. */
	public interface Shaft<S> {
		/** Whether the cell at {@code y} is mining pipe. */
		boolean isPipe(int y);

		/** Whether the cell at {@code y} is below the bottom of the world. */
		boolean belowWorld(int y);

		/** Whether the block at {@code y} stops the well (the adapter says which blocks do). */
		boolean blocking(int y);

		/** What the block at {@code y} drops as it is now; none for air. */
		List<S> drops(int y);

		/** Turns the cell at {@code y} into mining pipe. */
		void placePipe(int y);
	}

	private boolean digging = true;

	/** A store with the well's values. */
	public static MjBuffer newBuffer() {
		return new MjBuffer(MIN_RECEIVED, MAX_RECEIVED, ACTIVATION, CAPACITY);
	}

	/**
	 * The work of one tick, run by {@link MjBuffer#tick(long, Runnable)} when the store reaches
	 * the activation minimum. Pays {@link #WORK_COST}; with less than that in the store nothing
	 * happens.
	 *
	 * @param wellY  the height of the well
	 * @param output where each dropped stack goes
	 */
	public <S> void work(MjBuffer buffer, int wellY, Shaft<S> shaft, Consumer<S> output) {
		if (buffer.use(WORK_COST, WORK_COST, true) < WORK_COST) {
			return;
		}
		int y = wellY - 1;
		while (shaft.isPipe(y)) {
			y--;
		}
		if (shaft.belowWorld(y) || shaft.blocking(y)) {
			digging = false;
			return;
		}
		List<S> drops = shaft.drops(y);
		shaft.placePipe(y);
		drops.forEach(output);
	}

	/** Whether the well has not met a stop yet; starts true, never goes back to true, is not saved. */
	public boolean digging() {
		return digging;
	}

	/** The MJ the well asks of power pipes: its maximum while digging, else none. */
	public int powerRequest() {
		return digging ? MAX_RECEIVED : 0;
	}
}
