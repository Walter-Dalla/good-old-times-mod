package com.goodoldtimes.ic2.device;

/**
 * The rules of the three small devices of {@code docs/modpack/industrialcraft-2-aparelhos.md}: the
 * Tesla coil, the magnetizer and the luminator. Each nested class holds one block's energy and
 * counters; the block entity feeds it the world and acts on its answers. No game class.
 */
public final class SmallDeviceRules {
	private SmallDeviceRules() {
	}

	/** § Bobina de Tesla: a coil that, under redstone, shocks every living thing around it. */
	public static final class Tesla {
		public static final int MAX_ENERGY = 10000;
		/** The largest packet it takes; a larger one blows it up. */
		public static final int MAX_INPUT = 128;
		/** EU per point of damage, and the least energy it works with. */
		public static final int COST = 400;
		/** A shock every this many working ticks. */
		public static final int SHOCK_INTERVAL = 32;
		/** Blocks around the coil the shock reaches. */
		public static final int RANGE = 4;

		private int energy;
		private int ticker;

		public int energy() {
			return energy;
		}

		public void setEnergy(int energy) {
			this.energy = energy;
		}

		public boolean demands() {
			return energy < MAX_ENERGY;
		}

		public static boolean explodes(int amount) {
			return amount > MAX_INPUT;
		}

		/** Stores a packet; returns what did not fit. */
		public int inject(int amount) {
			energy += amount;
			if (energy > MAX_ENERGY) {
				int rest = energy - MAX_ENERGY;
				energy = MAX_ENERGY;
				return rest;
			}
			return 0;
		}

		/**
		 * One tick. With a signal and at least {@link #COST} EU it loses 1 EU, and on every
		 * {@link #SHOCK_INTERVAL}-th such tick, the first one included, returns the damage of the
		 * shock it gives: the energy before the loss over {@link #COST}. Otherwise returns 0.
		 */
		public int tick(boolean powered) {
			if (!powered || energy < COST) {
				return 0;
			}
			int damage = energy / COST;
			energy--;
			return ticker++ % SHOCK_INTERVAL == 0 ? damage : 0;
		}

		/** The shock of this tick hit at least one living thing: the coil empties. */
		public void hit() {
			energy = 0;
		}
	}

	/** § Magnetizador: fills the iron fence columns below and above it. */
	public static final class Magnetizer {
		public static final int MAX_ENERGY = 100;
		/** The largest packet it takes; a larger one blows it up. */
		public static final int MAX_INPUT = 32;
		/** How many fence blocks down and up a pass reaches. */
		public static final int REACH = 20;
		/** Ticks it waits after a pass that changed nothing. */
		public static final int IDLE_WAIT = 10;
		/** A full fence's charge. */
		public static final int FULL = 15;

		private int energy;
		private int ticker;

		public int energy() {
			return energy;
		}

		public void setEnergy(int energy) {
			this.energy = energy;
		}

		public boolean demands() {
			return energy < MAX_ENERGY;
		}

		public static boolean explodes(int amount) {
			return amount > MAX_INPUT;
		}

		/** Stores a packet; returns what did not fit. */
		public int inject(int amount) {
			energy += amount;
			if (energy > MAX_ENERGY) {
				int rest = energy - MAX_ENERGY;
				energy = MAX_ENERGY;
				return rest;
			}
			return 0;
		}

		/** Counts one tick of the wait down; true when a pass runs this tick. */
		public boolean due() {
			return ticker-- <= 0;
		}

		/**
		 * One pass. {@code below} and {@code above} are the charges of the fences in a row under and
		 * over the magnetizer, nearest first (at most {@link #REACH} each); the fences filled are set
		 * to {@link #FULL} in place. Below first, then above, while energy lasts. A fence that needs
		 * more than the energy left still fills: the energy is first raised to the need, so it ends
		 * at 0, as 1.95b did. Returns whether a fence changed; a pass that changed nothing starts the
		 * {@link #IDLE_WAIT}.
		 */
		public boolean pass(int[] below, int[] above) {
			boolean changed = fill(below);
			changed |= fill(above);
			if (!changed) {
				ticker = IDLE_WAIT;
			}
			return changed;
		}

		private boolean fill(int[] column) {
			boolean changed = false;
			for (int i = 0; i < column.length && energy > 0; i++) {
				int need = FULL - column[i];
				if (need > 0) {
					changed = true;
					energy = Math.max(energy, need) - need;
					column[i] = FULL;
				}
			}
			return changed;
		}
	}

	/** § Luminador: a lamp lit while it holds energy, fed by the cable behind it. */
	public static final class Luminator {
		public static final int MAX_ENERGY = 10000;
		/** How far a packet may take it past {@link #MAX_ENERGY}. */
		public static final int SLACK = 32;
		/** The largest packet it takes; a larger one pops it. */
		public static final int MAX_INPUT = 32;
		/** It loses 1 EU every this many ticks while lit. */
		public static final int DRAIN_INTERVAL = 4;
		public static final float EXPLOSION_POWER = 0.5F;
		public static final float EXPLOSION_DROP_RATE = 0.85F;

		private int energy;
		private int ticker = -1;

		public int energy() {
			return energy;
		}

		public void setEnergy(int energy) {
			this.energy = Math.max(0, energy);
		}

		public boolean lit() {
			return energy > 0;
		}

		public boolean demands() {
			return energy < MAX_ENERGY;
		}

		public static boolean pops(int amount) {
			return amount > MAX_INPUT;
		}

		/** Stores a packet, up to {@link #MAX_ENERGY} + {@link #SLACK}; returns what did not fit. */
		public int inject(int amount) {
			if (amount <= 0) {
				return 0;
			}
			energy += amount;
			if (energy > MAX_ENERGY + SLACK) {
				int rest = energy - (MAX_ENERGY + SLACK);
				energy = MAX_ENERGY + SLACK;
				return rest;
			}
			return 0;
		}

		/** What an electric item may give it: the room up to {@link #MAX_ENERGY}. */
		public int room() {
			return Math.max(0, MAX_ENERGY - energy);
		}

		/** Adds what an electric item gave. */
		public void charge(int amount) {
			energy += Math.max(0, amount);
		}

		/**
		 * One tick of a lit luminator: on the first tick and every {@link #DRAIN_INTERVAL}-th after
		 * it loses 1 EU. At 0 it goes dark, and the count starts over for the next time it lights.
		 * Returns whether it is still lit.
		 */
		public boolean tick() {
			ticker++;
			if (ticker % DRAIN_INTERVAL == 0) {
				energy--;
				if (energy <= 0) {
					energy = 0;
					ticker = -1;
					return false;
				}
			}
			return true;
		}
	}
}
