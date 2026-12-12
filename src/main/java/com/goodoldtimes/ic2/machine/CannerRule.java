package com.goodoldtimes.ic2.machine;

/**
 * The canning machine in food mode: one food and as many tin cans as its food value become as
 * many filled tin cans, in 50 ticks per food value.
 */
public final class CannerRule {
	public static final int STORAGE = 600;
	public static final int MAX_INPUT = 32;
	public static final int ENERGY_PER_TICK = 1;
	/** Ticks of work per point of food value. */
	public static final int TICKS_PER_FOOD = 50;
	/** Food value of the cake, which has no hunger points of its own. */
	public static final int CAKE_FOOD_VALUE = 6;
	/** The lower slot is tried while the energy is at most this. */
	public static final int FEED_BELOW = 600;

	private final MachineBuffer buffer;
	private int progress;

	/** @param explode run when a packet above 32 arrives */
	public CannerRule(Runnable explode) {
		this.buffer = new MachineBuffer(STORAGE, MAX_INPUT, explode);
	}

	/** Food value of an item: its hunger points ÷ 2, rounded up. */
	public static int foodValue(int hungerPoints) {
		return (int) Math.ceil(hungerPoints / 2.0);
	}

	/**
	 * Whether an operation can be done.
	 *
	 * @param foodValue   of the item in the food slot, 0 for none or not a food
	 * @param cans        tin cans in the can slot
	 * @param outputSpace filled tin cans that still fit in the output (0 when it holds something else)
	 */
	public static boolean canWork(int foodValue, int cans, int outputSpace) {
		return foodValue > 0 && foodValue <= cans && foodValue <= outputSpace;
	}

	/** Ticks of work of one operation on a food of this value. */
	public static int ticks(int foodValue) {
		return TICKS_PER_FOOD * foodValue;
	}

	/** The machine's energy: ceiling 631, demands while a packet of 32 fits. */
	public MachineBuffer buffer() {
		return buffer;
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
	 * @param wasActive whether the machine was active after the previous tick
	 * @param foodValue of the item in the food slot now, 0 for none
	 * @param work      {@code canWork}: see {@link #canWork(int, int, int)}; {@code feed}: takes one
	 *                  redstone dust (the rule adds the ceiling, 631); {@code finish}: consumes the
	 *                  food and {@code foodValue} cans, adds {@code foodValue} filled cans
	 * @return whether the machine is active after this tick
	 */
	public boolean tick(boolean wasActive, int foodValue, ProcessCycle.Work work) {
		// Read once: the original does not look again after finishing.
		boolean canWork = work.canWork();
		if (canWork && buffer.energy() <= FEED_BELOW && work.feed()) {
			buffer.add(buffer.ceiling());
		}

		boolean active = wasActive;
		if (canWork && progress >= ticks(foodValue)) {
			work.finish();
			progress = 0;
			active = false;
		}

		if (active && progress != 0) {
			if (!canWork || buffer.energy() < ENERGY_PER_TICK) {
				if (!canWork) {
					progress = 0;
				}
				active = false;
			}
		} else if (canWork) {
			if (buffer.energy() >= ENERGY_PER_TICK) {
				active = true;
			}
		} else {
			progress = 0;
		}

		if (active) {
			if (buffer.take(ENERGY_PER_TICK)) {
				progress++;
			} else {
				active = false;
			}
		}
		return active;
	}
}
