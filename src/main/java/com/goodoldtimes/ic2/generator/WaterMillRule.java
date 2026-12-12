package com.goodoldtimes.ic2.generator;

import java.util.function.IntSupplier;

/**
 * The fuel side of the water mill: a water tank filled by buckets and cells, and, with the tank
 * empty, the water blocks around the mill.
 */
public final class WaterMillRule implements GeneratorBuffer.Fuel {
	/** Water units the tank holds at most. */
	public static final int TANK = 2000;
	/** Water units one bucket or one water cell adds. */
	public static final int PORTION = 500;
	/** Packet set by a water bucket. */
	public static final int BUCKET_PACKET = 2;
	/** Ticks between two counts of the water around the mill. */
	public static final int LOOK_PERIOD = 128;
	/** Store units per EU of the flow. */
	public static final int FLOW_DIVISOR = 100;

	private final TankSlot slot;
	private final IntSupplier waterAround;
	private int ticker;
	private boolean looked;
	private int water;
	private int flowStore;
	private int fuel;
	private int packet = GeneratorKind.WATER_MILL.packet();

	/**
	 * @param startPhase  0 … 127, random per mill
	 * @param waterAround counts the water blocks (source or flowing) in the 3×3×3 around the mill,
	 *                    0 … 26; asked on the first look and then every 128 ticks
	 */
	public WaterMillRule(int startPhase, TankSlot slot, IntSupplier waterAround) {
		this.ticker = startPhase;
		this.slot = slot;
		this.waterAround = waterAround;
	}

	/** Water units in the tank (one per producing tick). */
	@Override
	public int fuel() {
		return fuel;
	}

	public void setFuel(int fuel) {
		this.fuel = fuel;
	}

	@Override
	public int packet() {
		return packet;
	}

	/** Whenever the tank is not above its maximum, so every tick in practice. */
	@Override
	public boolean needsFuel(int stored, int packet, int capacity) {
		return fuel <= TANK;
	}

	/**
	 * A bucket (which also sets the packet to 2) or a cell (which keeps the packet as it was) while
	 * a portion fits; else, with the tank empty, the flow of the water around.
	 */
	@Override
	public boolean gain() {
		TankSlot.Fill fill = slot.fill();
		if (fill != TankSlot.Fill.NONE && TANK - fuel >= PORTION) {
			if (fill == TankSlot.Fill.BUCKET) {
				packet = BUCKET_PACKET;
			}
			fuel += PORTION;
			slot.drain();
			return true;
		}
		if (fuel > 0) {
			return false;
		}
		flow();
		packet = flowStore / FLOW_DIVISOR;
		flowStore -= packet * FLOW_DIVISOR;
		if (packet > 0) {
			fuel++;
		}
		return false;
	}

	@Override
	public void burn() {
		fuel--;
	}

	private void flow() {
		if (ticker++ % LOOK_PERIOD == 0 || !looked) {
			water = waterAround.getAsInt();
			looked = true;
		}
		if (water > 0) {
			flowStore += water;
		}
	}
}
