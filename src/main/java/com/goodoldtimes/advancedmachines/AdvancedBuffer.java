package com.goodoldtimes.advancedmachines;

import com.goodoldtimes.ic2.machine.Upgrades;

/**
 * The energy of an Advanced Machines machine, free of any game class. Same packet rule as the
 * IC2 machines, with the 4.1 numbers: 5000 of storage, 5000 more per storage upgrade, and a lower
 * slot read whenever the energy is at or under the ceiling.
 */
public final class AdvancedBuffer {
	/** Storage without upgrades, and what each storage upgrade adds. */
	public static final int STORAGE = 5000;
	/** Largest packet without transformer upgrades. */
	public static final int BASE_MAX_INPUT = 32;
	/** What a single-use battery in the lower slot adds. */
	public static final int SINGLE_USE_BATTERY = 1000;

	private final Runnable explode;
	private Upgrades upgrades = Upgrades.NONE;
	private int energy;

	/**
	 * @param explode run when a packet above the max input arrives; the world side removes the
	 *                block and makes the explosion
	 */
	public AdvancedBuffer(Runnable explode) {
		this.explode = explode;
	}

	/** Applies the machine's upgrades to the max input, the ceiling and the item tier. */
	public void upgrades(Upgrades upgrades) {
		this.upgrades = upgrades;
	}

	/** The upgrades last applied. */
	public Upgrades upgrades() {
		return upgrades;
	}

	public int energy() {
		return energy;
	}

	/** Loads the energy as is: above the ceiling or below 0, as it was saved. */
	public void setEnergy(int energy) {
		this.energy = energy;
	}

	/** Largest packet taken without exploding: 32 × 4 per transformer upgrade. */
	public int maxInput() {
		return upgrades.maxInput(BASE_MAX_INPUT);
	}

	/** The most packets fill: 5000 + 5000 per storage upgrade + max input − 1. */
	public int ceiling() {
		return STORAGE + STORAGE * upgrades.storages() + maxInput() - 1;
	}

	/** Wants energy while a whole packet of the max input still fits. */
	public boolean demands() {
		return energy <= ceiling() - maxInput();
	}

	/**
	 * A packet from the network: above the max input the machine explodes and keeps nothing;
	 * otherwise it is added and what passed the ceiling goes back, the energy cut to the ceiling.
	 *
	 * @return the energy given back; 0 when the machine exploded
	 */
	public int inject(int amount) {
		if (amount > maxInput()) {
			explode.run();
			return 0;
		}
		energy += amount;
		int rest = 0;
		if (energy > ceiling()) {
			rest = energy - ceiling();
			energy = ceiling();
		}
		return rest;
	}

	/** The lower slot is read while the energy is at or under the ceiling. */
	public boolean canFeed() {
		return energy <= ceiling();
	}

	/** EU a rechargeable item in the lower slot is asked for: what is missing to the ceiling. */
	public int room() {
		return ceiling() - energy;
	}

	/** A redstone dust from the lower slot: one whole ceiling, even past it. */
	public void addRedstone() {
		energy += ceiling();
	}

	/** A single-use battery from the lower slot: 1000 EU, even past the ceiling. */
	public void addSingleUseBattery() {
		energy += SINGLE_USE_BATTERY;
	}

	/** EU a rechargeable item in the lower slot gave. */
	public void addDischarged(int eu) {
		energy += eu;
	}

	/**
	 * Tier a rechargeable item in the lower slot is discharged at: the number of transformer
	 * upgrades. Without one it is 0 and no item discharges.
	 */
	public int itemTier() {
		return upgrades.transformers();
	}

	/** Spends {@code eu} with no floor: the last spending tick may leave the energy below 0. */
	public void spend(int eu) {
		energy -= eu;
	}
}
