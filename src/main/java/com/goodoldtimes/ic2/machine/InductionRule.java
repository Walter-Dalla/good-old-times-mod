package com.goodoldtimes.ic2.machine;

/**
 * The induction furnace: heats up while it has energy and work (or a redstone signal), and the
 * hotter it is the faster it smelts; both inputs finish together.
 */
public final class InductionRule {
	public static final int STORAGE = 10000;
	public static final int MAX_INPUT = 128;
	public static final int MAX_HEAT = 10000;
	/** Progress of one operation. */
	public static final int PROGRESS = 4000;
	/** EU per tick to keep the heat. */
	public static final int HEAT_ENERGY = 1;
	/** EU per tick of work, on top of the heat. */
	public static final int WORK_ENERGY = 15;
	/** Heat lost per tick without energy or work. */
	public static final int COOLING = 4;
	/** Progress per tick is heat ÷ this. */
	public static final int HEAT_PER_PROGRESS = 30;

	private final MachineBuffer buffer;
	private int heat;
	private int progress;

	/** @param explode run when a packet above 128 arrives */
	public InductionRule(Runnable explode) {
		this.buffer = MachineBuffer.plain(STORAGE, MAX_INPUT, explode);
	}

	/** The furnace's energy: ceiling 10000, demands while a packet of 128 fits. */
	public MachineBuffer buffer() {
		return buffer;
	}

	public int heat() {
		return heat;
	}

	public void setHeat(int heat) {
		this.heat = Math.clamp(heat, 0, MAX_HEAT);
	}

	public int progress() {
		return progress;
	}

	public void setProgress(int progress) {
		this.progress = Math.max(0, progress);
	}

	/**
	 * One game tick.
	 *
	 * @param wasActive       whether the furnace was active after the previous tick
	 * @param redstonePowered whether the block receives a redstone signal (keeps it heating)
	 * @param work            {@code canWork}: at least one input can go to its output;
	 *                        {@code feed}: takes one redstone dust from the lower slot (the rule adds
	 *                        10000 EU); {@code finish}: processes both inputs
	 * @return whether the furnace is active after this tick
	 */
	public boolean tick(boolean wasActive, boolean redstonePowered, ProcessCycle.Work work) {
		if (buffer.energy() <= buffer.ceiling() && work.feed()) {
			buffer.add(STORAGE);
		}

		boolean active = wasActive && heat != 0;
		if (progress >= PROGRESS) {
			work.finish();
			progress = 0;
			active = false;
		}

		boolean canWork = work.canWork();
		if (buffer.energy() > 0 && (canWork || redstonePowered)) {
			buffer.take(HEAT_ENERGY);
			heat = Math.min(heat + 1, MAX_HEAT);
			active = true;
		} else {
			heat -= Math.min(heat, COOLING);
		}

		if (active && progress != 0) {
			if (!canWork || buffer.energy() < WORK_ENERGY) {
				if (!canWork) {
					progress = 0;
				}
				active = false;
			}
		} else if (canWork) {
			if (buffer.energy() >= WORK_ENERGY) {
				active = true;
			}
		} else {
			progress = 0;
		}

		if (active && canWork && buffer.take(WORK_ENERGY)) {
			progress += heat / HEAT_PER_PROGRESS;
		}
		return active;
	}
}
