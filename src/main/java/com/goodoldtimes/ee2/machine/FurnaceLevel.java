package com.goodoldtimes.ee2.machine;

/** The two matter furnaces. Slot 0 is the fuel, then come the inputs and then the outputs. */
public enum FurnaceLevel {
	DARK_MATTER(9, 9, 16, 10),
	RED_MATTER(13, 3, 48, 3);

	/** Inputs, and as many outputs. */
	private final int inputs;
	private final int ticks;
	private final int fuelDivisor;
	private final int arrowTicks;

	FurnaceLevel(int inputs, int ticks, int fuelDivisor, int arrowTicks) {
		this.inputs = inputs;
		this.ticks = ticks;
		this.fuelDivisor = fuelDivisor;
		this.arrowTicks = arrowTicks;
	}

	public int slots() {
		return 1 + 2 * inputs;
	}

	/** The input that is smelted; the others only wait to move into it. */
	public int firstInput() {
		return 1;
	}

	public int lastInput() {
		return inputs;
	}

	/** The output products go to; the others only store what leaves it. */
	public int firstOutput() {
		return inputs + 1;
	}

	public int lastOutput() {
		return 2 * inputs;
	}

	/** Ticks one item takes, at the normal pace of time. */
	public int ticks() {
		return ticks;
	}

	/** A fuel burns this many times less than its {@link FurnaceRule#fuelTime}. */
	public int fuelDivisor() {
		return fuelDivisor;
	}

	/** The progress the arrow of the screen takes for a finished item; in the dark matter furnace it is never reached. */
	public int arrowTicks() {
		return arrowTicks;
	}
}
