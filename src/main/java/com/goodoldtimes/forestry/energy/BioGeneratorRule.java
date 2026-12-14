package com.goodoldtimes.forestry.energy;

import java.util.function.IntUnaryOperator;

/**
 * The bio generator: turns biomass or biofuel from its tank into EU packets and keeps what the
 * network did not take in a store, which it sends out in small packets once the fuel runs out or
 * the store is full.
 * <p>
 * Each tick, while the tank has fuel and the store is at most {@link #MAX_STORED} minus
 * {@link #STORE_HEADROOM}, it sends a packet of the fuel ({@link #BIOFUEL_PACKET} for biofuel, using
 * one unit every second tick; {@link #BIOMASS_PACKET} for biomass, one unit every tick) and stores
 * the part nobody took. Otherwise a store above 0 sends up to {@link #DRAIN_PACKET} and takes back
 * the part nobody took. Then a full container in the slot pours into the tank when all of it fits.
 */
public final class BioGeneratorRule {
	/** Units the tank holds. */
	public static final int TANK_CAPACITY = 10000;
	/** The store's maximum. */
	public static final int MAX_STORED = 30000;
	/** The fuel burns only while the store is at most the maximum less this. */
	public static final int STORE_HEADROOM = 10;
	/** Packet of a biofuel tick. */
	public static final int BIOFUEL_PACKET = 32;
	/** Packet of a biomass tick. */
	public static final int BIOMASS_PACKET = 8;
	/** Largest packet drawn from the store. */
	public static final int DRAIN_PACKET = 20;
	/** The packet the generator declares to the network (smaller than a biofuel packet, as the original). */
	public static final int MAX_OUTPUT = 20;
	/** Units a container pours at once. */
	public static final int CONTAINER_UNITS = EngineFuels.UNITS_PER_CYCLE;
	/** The fluid id of biomass. */
	public static final String BIOMASS = "good-old-times:biomass";
	/** The fluid id of biofuel. */
	public static final String BIOFUEL = "good-old-times:biofuel";
	/** Tank level thresholds, in percent of the tank: below each, the level before it. */
	private static final int[] LEVEL_PERCENT = {5, 30, 60, 90};

	private final BiogasEngineRule.ContainerSlot slot;
	private final BiogasEngineRule.Tank tank = new BiogasEngineRule.Tank(TANK_CAPACITY);
	private int stored;
	private boolean halfTick;

	public BioGeneratorRule(BiogasEngineRule.ContainerSlot slot) {
		this.slot = slot;
	}

	/** Whether the tank takes the fluid {@code id}: only biomass and biofuel. */
	public static boolean takes(String id) {
		return BIOMASS.equals(id) || BIOFUEL.equals(id);
	}

	/**
	 * One tick.
	 *
	 * @param emit sends a packet into the network and answers the part of it nobody took
	 */
	public void tick(IntUnaryOperator emit) {
		if (tank.amount() > 0 && stored <= MAX_STORED - STORE_HEADROOM) {
			if (BIOFUEL.equals(tank.fluid())) {
				stored += emit.applyAsInt(BIOFUEL_PACKET);
				if (halfTick) {
					halfTick = false;
					tank.setAmount(tank.amount() - 1);
				} else {
					halfTick = true;
				}
			} else if (BIOMASS.equals(tank.fluid())) {
				stored += emit.applyAsInt(BIOMASS_PACKET);
				tank.setAmount(tank.amount() - 1);
			}
		} else if (stored > 0) {
			int packet = Math.min(stored, DRAIN_PACKET);
			stored -= packet;
			stored += emit.applyAsInt(packet);
		}
		String id = slot.fluid();
		if (id != null && takes(id) && tank.fill(id, CONTAINER_UNITS, false) >= CONTAINER_UNITS) {
			tank.fill(id, CONTAINER_UNITS, true);
			slot.empty();
		}
	}

	/**
	 * Fluid offered from outside (a pipe): biomass or biofuel into the tank, refused while it holds
	 * the other one; anything else refused.
	 *
	 * @param doFill false only asks: the tank does not change
	 * @return the units taken
	 */
	public int fill(String id, int units, boolean doFill) {
		return takes(id) ? tank.fill(id, units, doFill) : 0;
	}

	/** The fuel tank. Its fluid id stays when it runs empty. */
	public BiogasEngineRule.Tank tank() {
		return tank;
	}

	/** EU in the store. */
	public int stored() {
		return stored;
	}

	public void setStored(int stored) {
		this.stored = stored;
	}

	/** Whether the next biofuel tick uses a unit. */
	public boolean halfTick() {
		return halfTick;
	}

	public void setHalfTick(boolean halfTick) {
		this.halfTick = halfTick;
	}

	/** How full the tank looks: 0 empty, 1 low, 2 medium, 3 high, 4 maximum. */
	public int tankLevel() {
		return tankLevel(tank.amount());
	}

	/** The look of a tank holding {@code units}: below 5, 30, 60 and 90 percent of it, 0 to 3; else 4. */
	public static int tankLevel(int units) {
		int percent = units * 100 / TANK_CAPACITY;
		for (int level = 0; level < LEVEL_PERCENT.length; level++) {
			if (percent < LEVEL_PERCENT[level]) {
				return level;
			}
		}
		return LEVEL_PERCENT.length;
	}
}
