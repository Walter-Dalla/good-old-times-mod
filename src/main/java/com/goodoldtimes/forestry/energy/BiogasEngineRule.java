package com.goodoldtimes.forestry.energy;

/**
 * The biogas engine: burns fluid fuel from its fuel tank in cycles of
 * {@link EngineFuels#UNITS_PER_CYCLE} units, only while hot; once it cools into shutdown it needs
 * the heating fluid of its heating tank to warm up again.
 */
public final class BiogasEngineRule extends ForestryEngineRule {
	/** Units each tank holds. */
	public static final int TANK_CAPACITY = 10000;
	/** Above this heat a cycle burns; at or below it the engine shuts down. */
	public static final int BURN_HEAT = 1000;
	/** Above this heat a shutdown ends. */
	public static final int RESTART_HEAT = 1500;

	/** The container slot: a bucket (or another container) of fluid poured into the tanks. */
	public interface ContainerSlot {
		/**
		 * The id of the fluid of the container in the slot, which holds {@link EngineFuels#UNITS_PER_CYCLE}
		 * units, or null when the slot holds no full container.
		 */
		String fluid();

		/** The tank took the container's fluid: leave the empty container (or use it up). */
		void empty();
	}

	/** One tank: a fluid id and its units. The id stays when the tank runs empty. */
	public static final class Tank {
		private final int capacity;
		private String fluid;
		private int amount;

		public Tank(int capacity) {
			this.capacity = capacity;
		}

		/**
		 * Takes {@code units} of {@code id} when the tank is empty or holds the same fluid.
		 *
		 * @param doFill false only asks: the tank does not change
		 * @return the units taken (or that would be taken): all of them, or the room left
		 */
		public int fill(String id, int units, boolean doFill) {
			if (amount != 0 && !id.equals(fluid)) {
				return 0;
			}
			int used = Math.min(units, capacity - amount);
			if (doFill) {
				amount += used;
				fluid = id;
			}
			return used;
		}

		public int capacity() {
			return capacity;
		}

		/** The id of the fluid held (or last held), or null. */
		public String fluid() {
			return fluid;
		}

		public int amount() {
			return amount;
		}

		/** For loading: the saved fluid id, as is. */
		public void setFluid(String fluid) {
			this.fluid = fluid;
		}

		/** For loading: the saved units, as is. */
		public void setAmount(int amount) {
			this.amount = amount;
		}
	}

	private final ContainerSlot slot;
	private final Tank fuelTank = new Tank(TANK_CAPACITY);
	private final Tank heatingTank = new Tank(TANK_CAPACITY);
	private int burnTime;
	private int totalBurnTime;
	private boolean shutdown;

	public BiogasEngineRule(ContainerSlot slot) {
		this.slot = slot;
	}

	@Override
	public int maxEnergy() {
		return 100000;
	}

	@Override
	public int maxExtracted() {
		return 500;
	}

	@Override
	public int maxHeat() {
		return 3000;
	}

	@Override
	public boolean burning() {
		return burnTime > 0;
	}

	/**
	 * Fluid offered from outside (a pipe): fuels go to the fuel tank, the heating fluid to the
	 * heating tank, anything else is refused.
	 *
	 * @param doFill false only asks: the tanks do not change
	 * @return the units taken
	 */
	public int fill(String id, int units, boolean doFill) {
		Tank tank = tankFor(id);
		return tank == null ? 0 : tank.fill(id, units, doFill);
	}

	private Tank tankFor(String id) {
		if (EngineFuels.isHeating(id)) {
			return heatingTank;
		}
		if (EngineFuels.fluid(id) != null) {
			return fuelTank;
		}
		return null;
	}

	@Override
	protected void update(boolean powered) {
		String id = slot.fluid();
		if (id == null) {
			return;
		}
		Tank tank = tankFor(id);
		int units = EngineFuels.UNITS_PER_CYCLE;
		if (tank != null && tank.fill(id, units, false) >= units) {
			tank.fill(id, units, true);
			slot.empty();
		}
	}

	@Override
	protected void dissipateHeat(boolean powered) {
		if (heat <= 0) {
			return;
		}
		int loss = burning() ? 1 : 2;
		EngineFuels.FluidFuel fuel = EngineFuels.fluid(fuelTank.fluid());
		if (fuel != null) {
			loss *= fuel.dissipationMultiplier();
		}
		heat -= loss;
	}

	@Override
	protected void generateHeat(boolean powered) {
		if (heat <= 0) {
			return;
		}
		// Not capped at the maximum, as the original: above it the piston stops.
		if (heat > maxHeat() * 0.75) {
			heat += 3;
		} else if (heat > maxHeat() / 5) {
			heat += 1;
		}
	}

	@Override
	protected void burn(boolean powered) {
		if (!powered || (fuelTank.amount() <= 0 && burnTime <= 0)) {
			return;
		}
		if (heat > RESTART_HEAT && shutdown) {
			shutdown = false;
		} else if (shutdown && heatingTank.amount() > 0) {
			addHeat(EngineFuels.HEAT_PER_HEATING_UNIT);
			heatingTank.setAmount(heatingTank.amount() - 1);
		}
		if (heat > BURN_HEAT) {
			EngineFuels.FluidFuel fuel = EngineFuels.fluid(fuelTank.fluid());
			if (burnTime > 0) {
				burnTime--;
				addEnergy(fuel == null ? 0 : fuel.mjPerTick());
			} else {
				burnTime = totalBurnTime = fuel == null ? 0 : fuel.burnTicks();
				fuelTank.setAmount(Math.max(0, fuelTank.amount() - EngineFuels.UNITS_PER_CYCLE));
			}
		} else {
			shutdown = true;
		}
	}

	/** The tank of fuel fluids. */
	public Tank fuelTank() {
		return fuelTank;
	}

	/** The tank of the heating fluid. */
	public Tank heatingTank() {
		return heatingTank;
	}

	/** Burn ticks left of the cycle running. */
	public int burnTime() {
		return burnTime;
	}

	public void setBurnTime(int burnTime) {
		this.burnTime = burnTime;
	}

	/** Burn ticks of the cycle running when it started (for the screen). */
	public int totalBurnTime() {
		return totalBurnTime;
	}

	public void setTotalBurnTime(int totalBurnTime) {
		this.totalBurnTime = totalBurnTime;
	}

	/** Whether the engine cooled down and waits for heat above {@link #RESTART_HEAT}. */
	public boolean shutdown() {
		return shutdown;
	}

	public void setShutdown(boolean shutdown) {
		this.shutdown = shutdown;
	}
}
