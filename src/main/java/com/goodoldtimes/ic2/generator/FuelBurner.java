package com.goodoldtimes.ic2.generator;

/**
 * The fuel side of the generator: burns furnace fuel at a quarter of its furnace time, 10 EU per
 * tick, and keeps burning with a full buffer.
 */
public final class FuelBurner implements GeneratorBuffer.Fuel {
	/** Fuel ticks per furnace tick: the burn time is divided by this, rounding down. */
	public static final int BURN_DIVISOR = 4;

	private final FuelSlot slot;
	private int fuel;
	private int fuelOfItem;

	public FuelBurner(FuelSlot slot) {
		this.slot = slot;
	}

	@Override
	public int fuel() {
		return fuel;
	}

	public void setFuel(int fuel) {
		this.fuel = fuel;
	}

	/** Fuel ticks the last item gave: the full mark of the fuel gauge (0 before any item). */
	public int fuelOfItem() {
		return fuelOfItem;
	}

	@Override
	public int packet() {
		return GeneratorKind.GENERATOR.packet();
	}

	@Override
	public boolean gain() {
		if (slot.lavaBucket()) {
			return false;
		}
		int value = slot.burnTime() / BURN_DIVISOR;
		if (value <= 0) {
			return false;
		}
		fuel += value;
		fuelOfItem = value;
		slot.consume();
		return true;
	}

	/** Fuel above 0 alone: unlike the other generators, a full buffer does not stop the burn. */
	@Override
	public boolean converting(int stored, int packet, int capacity) {
		return fuel > 0;
	}

	@Override
	public void burn() {
		fuel--;
	}
}
