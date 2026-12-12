package com.goodoldtimes.ic2.generator;

import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;

/**
 * The fuel side of the wind mill: a value from the wind, the height and the blocks around,
 * gathered every tick into a fractional store whose whole part is the packet.
 */
public final class WindMillRule implements GeneratorBuffer.Fuel {
	/** Ticks between two computations of the value. */
	public static final int LOOK_PERIOD = 128;
	/** Ticks between two counts of the obstruction. */
	public static final int OBSTRUCTION_PERIOD = 8 * LOOK_PERIOD;
	/** The height at and below which a free-standing mill gives nothing. */
	public static final int BASE_HEIGHT = 64;
	/** Divisor of strength × height above the base. */
	public static final double DIVISOR = 750.0;
	public static final double THUNDER_FACTOR = 1.5;
	public static final double RAIN_FACTOR = 1.2;
	/** Above this value the mill may break. */
	public static final double SAFE_VALUE = 5.0;
	/** Bound of the break roll: 0 … 4999. */
	public static final int BREAK_ROLL = 5000;

	private final IntSupplier strength;
	private final WindSite site;
	private final IntUnaryOperator roll;
	private final Runnable breakMill;
	private int ticker;
	private boolean looked;
	private int obstruction;
	private double value;
	private double store;
	private int fuel;
	private int packet = GeneratorKind.WIND_MILL.packet();

	/**
	 * @param startPhase 0 … 127, random per mill
	 * @param strength   the server's {@link Wind#strength()}
	 * @param roll       given a bound, a random value from 0 to bound − 1
	 * @param breakMill  run when the mill breaks: the world side turns the block into an
	 *                   {@code ic2_generator} and drops 0 … 4 iron ingots
	 */
	public WindMillRule(int startPhase, IntSupplier strength, WindSite site, IntUnaryOperator roll, Runnable breakMill) {
		this.ticker = startPhase;
		this.strength = strength;
		this.site = site;
		this.roll = roll;
		this.breakMill = breakMill;
	}

	@Override
	public int fuel() {
		return fuel;
	}

	public void setFuel(int fuel) {
		this.fuel = fuel;
	}

	/** EU per tick of the last computation: the gauges show it (÷ 3 for the rotor, above 5 for the heat). */
	public double value() {
		return value;
	}

	@Override
	public int packet() {
		return packet;
	}

	@Override
	public boolean needsFuel(int stored, int packet, int capacity) {
		return true;
	}

	@Override
	public boolean gain() {
		ticker++;
		if (ticker % LOOK_PERIOD == 0 || !looked) {
			if (ticker % OBSTRUCTION_PERIOD == 0 || !looked) {
				obstruction = site.obstruction();
				looked = true;
			}
			value = strength.getAsInt() * (site.y() - BASE_HEIGHT - obstruction) / DIVISOR;
			if (value <= 0) {
				return false;
			}
			if (site.thundering()) {
				value *= THUNDER_FACTOR;
			} else if (site.raining()) {
				value *= RAIN_FACTOR;
			}
			if (value > SAFE_VALUE && roll.applyAsInt(BREAK_ROLL) <= value - SAFE_VALUE) {
				value = 0;
				breakMill.run();
				return false;
			}
		}
		store += value;
		packet = (int) store;
		store -= packet;
		if (packet > 0) {
			fuel++;
		}
		return false;
	}

	@Override
	public void burn() {
		fuel--;
	}
}
