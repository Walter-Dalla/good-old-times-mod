package com.goodoldtimes.ic2.machine;

/**
 * The common cycle of an electric machine (macerator, extractor, compressor, electric furnace,
 * recycler): one operation takes a number of ticks and spends EU every tick of it. The progress
 * is kept when the energy runs out and reset when the work goes away.
 */
public final class ProcessCycle {
	/** What the world side does for the cycle. */
	public interface Work {
		/** There is an input with a result, and the output has room for it. */
		boolean canWork();

		/**
		 * Takes one redstone dust from the lower slot.
		 *
		 * @return whether a dust was taken; the cycle then adds its energy to the buffer
		 */
		boolean feed();

		/** Ends an operation: consumes the input and puts the result in the output. */
		void finish();
	}

	private final int energyPerTick;
	private final int ticks;
	private int progress;

	/**
	 * @param energyPerTick EU per tick without upgrades
	 * @param ticks         ticks of an operation without upgrades
	 */
	public ProcessCycle(int energyPerTick, int ticks) {
		this.energyPerTick = energyPerTick;
		this.ticks = ticks;
	}

	public int progress() {
		return progress;
	}

	public void setProgress(int progress) {
		this.progress = Math.max(0, progress);
	}

	/** Ticks of an operation with these upgrades. */
	public int ticksNeeded(Upgrades upgrades) {
		return upgrades.ticks(ticks);
	}

	/** EU per tick with these upgrades. */
	public int energyPerTick(Upgrades upgrades) {
		return upgrades.energyPerTick(energyPerTick);
	}

	/**
	 * One game tick.
	 *
	 * @param buffer    the machine's energy
	 * @param upgrades  the upgrades in the machine's slots now
	 * @param wasActive whether the machine was active after the previous tick
	 * @param work      the world side
	 * @return whether the machine is active after this tick
	 */
	public boolean tick(MachineBuffer buffer, Upgrades upgrades, boolean wasActive, Work work) {
		boolean canWork = work.canWork();
		if (canWork) {
			buffer.upgrades(upgrades);
		}
		// The rates last applied: without work the machine keeps the previous ones.
		int energy = energyPerTick(buffer.upgrades());
		int length = ticksNeeded(buffer.upgrades());

		if (canWork && buffer.energy() <= (long) energy * length && work.feed()) {
			buffer.add(energyPerTick * ticks);
		}

		boolean active = wasActive;
		if (progress >= length) {
			work.finish();
			progress = 0;
			active = false;
		}

		canWork = work.canWork();
		if (active && progress != 0) {
			if (!canWork || buffer.energy() < energy) {
				if (!canWork) {
					progress = 0;
				}
				active = false;
			}
		} else if (canWork) {
			if (buffer.energy() >= energy) {
				active = true;
			}
		} else {
			progress = 0;
		}

		if (active) {
			if (buffer.take(energy)) {
				progress++;
			} else {
				active = false;
			}
		}
		return active;
	}
}
