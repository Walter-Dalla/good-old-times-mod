package com.goodoldtimes.ic2.generator;

/** The fuel side of the geothermal generator: a lava tank, 20 EU per unit of lava. */
public final class GeothermalTank implements GeneratorBuffer.Fuel {
	/** Lava units the tank holds at most. */
	public static final int TANK = 24000;
	/** Lava units one bucket or one lava cell adds. */
	public static final int PORTION = 1000;

	private final TankSlot slot;
	private int fuel;

	public GeothermalTank(TankSlot slot) {
		this.slot = slot;
	}

	/** Lava units in the tank. */
	@Override
	public int fuel() {
		return fuel;
	}

	public void setFuel(int fuel) {
		this.fuel = fuel;
	}

	@Override
	public int packet() {
		return GeneratorKind.GEOTHERMAL.packet();
	}

	/** Whenever the tank is not above its maximum, so every tick in practice. */
	@Override
	public boolean needsFuel(int stored, int packet, int capacity) {
		return fuel <= TANK;
	}

	/** Pours one bucket or cell while a whole portion still fits. */
	@Override
	public boolean gain() {
		if (slot.fill() == TankSlot.Fill.NONE || TANK - fuel < PORTION) {
			return false;
		}
		fuel += PORTION;
		slot.drain();
		return true;
	}

	/**
	 * Lava poured in from outside (a pump beside): of {@code amount} the tank takes what it has room
	 * for, and that much counts half, as in 1.2.5.
	 *
	 * @return the part of {@code amount} not taken
	 */
	public int fill(int amount) {
		int taken = Math.max(0, Math.min(TANK - fuel, amount));
		fuel += taken / 2;
		return amount - taken;
	}

	/**
	 * Lava from a pipe: up to {@code units}, as much as the tank has room for, each counted whole.
	 *
	 * @return the units taken
	 */
	public int add(int units) {
		int taken = Math.max(0, Math.min(TANK - fuel, units));
		fuel += taken;
		return taken;
	}

	@Override
	public void burn() {
		fuel--;
	}
}
