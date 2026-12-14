package com.goodoldtimes.forestry.energy;

import java.util.function.IntUnaryOperator;

/**
 * The electrical engine: turns EU into MJ, {@link #EU_PER_BURN} EU into {@link #MJ_PER_BURN} MJ
 * per tick. Its EU store fills from the net only under redstone, and only to a few EU; a battery
 * used on it fills the store much further. Its heat never changes.
 */
public final class ElectricalEngineRule extends ForestryEngineRule {
	/** EU one burn tick takes. */
	public static final int EU_PER_BURN = 6;
	/** MJ one burn tick gives. */
	public static final int MJ_PER_BURN = 2;
	/** The store the net fills up to. */
	public static final int NET_LIMIT = 12;
	/** The net is asked for EU while the store is below this. */
	public static final int DEMAND_BELOW = 11;
	/** The store a battery fills up to. */
	public static final int BATTERY_LIMIT = 60000;

	private int eu;

	@Override
	public int maxEnergy() {
		return 10000;
	}

	@Override
	public int maxExtracted() {
		return 200;
	}

	@Override
	public int maxHeat() {
		return 3000;
	}

	/** Whether the store holds enough for one burn tick. */
	@Override
	public boolean burning() {
		return eu >= EU_PER_BURN;
	}

	@Override
	protected void update(boolean powered) {
	}

	@Override
	protected void dissipateHeat(boolean powered) {
	}

	/** None: the original computed a gain of 1 while cool and never applied it. */
	@Override
	protected void generateHeat(boolean powered) {
	}

	/** Every tick, with or without redstone. */
	@Override
	protected void burn(boolean powered) {
		if (eu >= EU_PER_BURN) {
			addEnergy(MJ_PER_BURN);
			eu -= EU_PER_BURN;
		}
	}

	/**
	 * EU offered by the net, of any packet size (the engine never explodes).
	 *
	 * @return the EU not taken: everything without redstone; with it, what does not fit below
	 *         {@link #NET_LIMIT} (a store already above the limit drops to it, as the original)
	 */
	public int inject(int amount, boolean powered) {
		if (!powered) {
			return amount;
		}
		int space = NET_LIMIT - eu;
		if (amount < space) {
			eu += amount;
			return 0;
		}
		eu = NET_LIMIT;
		return amount - space;
	}

	/** Whether the engine asks the net for EU. */
	public boolean demands(boolean powered) {
		return powered && eu < DEMAND_BELOW;
	}

	/**
	 * A battery used on the engine: when the store is below {@link #BATTERY_LIMIT}, asks
	 * {@code discharge} for up to the space left and adds what it gave.
	 *
	 * @param discharge the space left in EU to the EU the battery gave
	 */
	public void drainBattery(IntUnaryOperator discharge) {
		if (eu < BATTERY_LIMIT) {
			eu += discharge.applyAsInt(BATTERY_LIMIT - eu);
		}
	}

	/** The EU store. */
	public int eu() {
		return eu;
	}

	/** For loading: the saved value, as is. */
	public void setEu(int eu) {
		this.eu = eu;
	}
}
