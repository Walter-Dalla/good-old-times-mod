package com.goodoldtimes.ic2.machine;

/**
 * The canning machine. In food mode one food and as many tin cans as its food value become as
 * many filled tin cans, in 50 ticks per food value ({@link #tick}). In fuel mode an empty fuel can
 * or a fuel jetpack gathers the value of one fuel item every {@link #FUEL_STEP_TICKS} ticks, six
 * in {@link #FUEL_TICKS}, and then takes the gathered fuel ({@link #fuelTick}). In foam mode a CF
 * pack is refilled from construction foam pellets, one pellet every {@link #FOAM_TICKS} ticks
 * ({@link #foamTick}).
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
	/** Ticks of work of one filling in fuel mode. */
	public static final int FUEL_TICKS = 600;
	/** One fuel item is taken every this many ticks of work. */
	public static final int FUEL_STEP_TICKS = 100;
	public static final int COALFUEL_VALUE = 2548;
	public static final int BIOFUEL_VALUE = 868;
	/** Ticks of work of one pellet in foam mode. */
	public static final int FOAM_TICKS = 50;
	/** Damage one pellet takes off the CF pack. */
	public static final int PELLET_REPAIR = 2;

	/** What the item in the can slot makes the machine do. */
	public enum Mode {
		/** Nothing to fill: the machine does not work. */
		NONE,
		/** Tin cans. */
		FOOD,
		/** An empty fuel can or a fuel jetpack. */
		FUEL,
		/** A CF pack, refilled from pellets. */
		FOAM
	}

	/**
	 * The fuel items: the two cells add a fixed value, the boosters a share of the fuel gathered
	 * (the fraction times the fuel, in floating point, cut to an integer), and nothing while none is
	 * gathered.
	 */
	public enum Fuel {
		COALFUEL_CELL(COALFUEL_VALUE, 0.0),
		BIOFUEL_CELL(BIOFUEL_VALUE, 0.0),
		REDSTONE(0, 0.2),
		GLOWSTONE_DUST(0, 0.3),
		GUNPOWDER(0, 0.4);

		private final int value;
		private final double share;

		Fuel(int value, double share) {
			this.value = value;
			this.share = share;
		}

		/** What one item adds to {@code gathered}. */
		public int value(int gathered) {
			if (share == 0.0) {
				return value;
			}
			return gathered > 0 ? (int) (gathered * share) : 0;
		}
	}

	/** The world side of the fuel mode, for one tick. */
	public interface FuelWork {
		/** The fuel item in the input has a value at the fuel gathered now, and the output is empty. */
		boolean canWork();

		/** As {@link ProcessCycle.Work#feed()}. */
		boolean feed();

		/**
		 * Takes one fuel item from the input.
		 *
		 * @return its value at the fuel gathered so far, {@code gathered}
		 */
		int take(int gathered);

		/** Ends the filling: the fuel can or the jetpack takes {@code gathered} and goes to the output. */
		void fill(int gathered);
	}

	private final MachineBuffer buffer;
	private int progress;
	private int fuelGathered;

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

	/** Fuel gathered so far in fuel mode. */
	public int fuelGathered() {
		return fuelGathered;
	}

	public void setFuelGathered(int fuelGathered) {
		this.fuelGathered = Math.max(0, fuelGathered);
	}

	/**
	 * Ticks of work of one operation: the food's in food mode, {@link #FUEL_TICKS} in fuel mode,
	 * {@link #FOAM_TICKS} in foam mode, 0 for none.
	 */
	public static int ticks(Mode mode, int foodValue) {
		return switch (mode) {
			case FOOD -> foodValue > 0 ? ticks(foodValue) : 0;
			case FUEL -> FUEL_TICKS;
			case FOAM -> FOAM_TICKS;
			case NONE -> 0;
		};
	}

	/**
	 * Whether foam mode can work: the pack's damage is above {@link #PELLET_REPAIR}, a pellet is in
	 * the input and the output is empty.
	 */
	public static boolean canFoam(int damage, int pellets, boolean outputEmpty) {
		return damage > PELLET_REPAIR && pellets > 0 && outputEmpty;
	}

	/** The pack's damage after one pellet. */
	public static int foamRepaired(int damage) {
		return damage - PELLET_REPAIR;
	}

	/** Whether the pack leaves the can slot for the output: no pellet left, or damage 1 or less. */
	public static boolean foamLeaves(int damage, int pelletsLeft) {
		return pelletsLeft <= 0 || damage <= 1;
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
		return tickFor(wasActive, ticks(foodValue), work);
	}

	/**
	 * One game tick in foam mode: as {@link #tick} with an operation of {@link #FOAM_TICKS}.
	 *
	 * @param work {@code canWork}: see {@link #canFoam}; {@code finish}: takes one pellet, repairs
	 *             the pack by {@link #PELLET_REPAIR} and moves it to the output when
	 *             {@link #foamLeaves}
	 */
	public boolean foamTick(boolean wasActive, ProcessCycle.Work work) {
		return tickFor(wasActive, FOAM_TICKS, work);
	}

	private boolean tickFor(boolean wasActive, int ticks, ProcessCycle.Work work) {
		// Read once: the original does not look again after finishing.
		boolean canWork = work.canWork();
		if (canWork && buffer.energy() <= FEED_BELOW && work.feed()) {
			buffer.add(buffer.ceiling());
		}

		boolean active = wasActive;
		if (canWork && progress >= ticks) {
			work.finish();
			reset();
			active = false;
		}

		if (active && progress != 0) {
			if (!canWork || buffer.energy() < ENERGY_PER_TICK) {
				if (!canWork) {
					reset();
				}
				active = false;
			}
		} else if (canWork) {
			if (buffer.energy() >= ENERGY_PER_TICK) {
				active = true;
			}
		} else {
			reset();
		}
		return work(active);
	}

	/**
	 * One game tick in fuel mode: as {@link #tick}, but at each {@link #FUEL_STEP_TICKS} of progress
	 * one fuel item is taken and its value gathered, the filling ends at {@link #FUEL_TICKS}, and
	 * without work the progress and the fuel gathered are kept.
	 *
	 * @param wasActive whether the machine was active after the previous tick
	 * @return whether the machine is active after this tick
	 */
	public boolean fuelTick(boolean wasActive, FuelWork work) {
		// Read once, as in food mode.
		boolean canWork = work.canWork();
		if (canWork && buffer.energy() <= FEED_BELOW && work.feed()) {
			buffer.add(buffer.ceiling());
		}

		boolean active = wasActive;
		if (canWork && progress > 0 && progress % FUEL_STEP_TICKS == 0) {
			fuelGathered += work.take(fuelGathered);
			if (progress >= FUEL_TICKS) {
				work.fill(fuelGathered);
				reset();
				active = false;
			}
		}

		if (active && progress != 0) {
			if (!canWork || buffer.energy() < ENERGY_PER_TICK) {
				active = false;
			}
		} else if (canWork && buffer.energy() >= ENERGY_PER_TICK) {
			active = true;
		}
		return work(active);
	}

	private void reset() {
		progress = 0;
		fuelGathered = 0;
	}

	/** One EU and one tick of progress while active. */
	private boolean work(boolean active) {
		if (active) {
			if (buffer.take(ENERGY_PER_TICK)) {
				progress++;
			} else {
				return false;
			}
		}
		return active;
	}
}
