package com.goodoldtimes.forestry.energy;

/**
 * The peat-fired engine: burns one fuel item at a time from its fuel slot, makes one ash every
 * {@link #BURN_TICKS_PER_ASH} burn ticks and warms while it burns.
 */
public final class PeatEngineRule extends ForestryEngineRule {
	/** Burn ticks that make one ash. */
	public static final int BURN_TICKS_PER_ASH = 7500;

	/** What the engine takes from and gives to its inventory and the pipes around it. */
	public interface Inventory {
		/** The id of the item in the fuel slot, or null when the slot is empty. */
		String fuelItem();

		/** Removes one item from the fuel slot. */
		void takeFuel();

		/** Whether a waste slot is empty or holds ash below a full stack. */
		boolean hasFreeWasteSlot();

		/** Offers one ash to the waste slots; lost when none takes it. */
		void offerAsh();

		/** Offers the waste slots to the item pipes around the engine, except the front. */
		void dumpStash();
	}

	private final Inventory inventory;
	private int burnTime;
	private int totalBurnTime;
	private String fuelItem;
	private int ashProgress;

	public PeatEngineRule(Inventory inventory) {
		this.inventory = inventory;
	}

	@Override
	public int maxEnergy() {
		return 20000;
	}

	@Override
	public int maxExtracted() {
		return 200;
	}

	@Override
	public int maxHeat() {
		return 3000;
	}

	@Override
	public boolean burning() {
		return burnTime > 0;
	}

	@Override
	protected void update(boolean powered) {
	}

	@Override
	protected void dissipateHeat(boolean powered) {
		int loss = 0;
		if (stage() == HeatStage.OVERHEATING) {
			loss = 1;
		}
		if (!burning() && !powered) {
			loss = 1;
		}
		// No floor: an idle engine goes below 0, as the original.
		heat -= loss;
	}

	@Override
	protected void generateHeat(boolean powered) {
		if (burning() && stage() != HeatStage.OPERATING) {
			addHeat(1);
		}
	}

	@Override
	protected void burn(boolean powered) {
		if (burnTime > 0) {
			burnTime--;
			addAsh();
			addEnergy(fuelValue(fuelItem));
		} else if (powered) {
			String candidate = inventory.fuelItem();
			EngineFuels.ItemFuel fuel = EngineFuels.item(candidate);
			if (fuel != null && fuel.mjPerTick() > 0 && inventory.hasFreeWasteSlot()) {
				burnTime = totalBurnTime = fuel.burnTicks();
				if (burnTime > 0) {
					fuelItem = candidate;
					inventory.takeFuel();
				}
			}
		}
	}

	private void addAsh() {
		ashProgress++;
		if (ashProgress >= BURN_TICKS_PER_ASH) {
			inventory.offerAsh();
			ashProgress = 0;
			inventory.dumpStash();
		}
	}

	private static int fuelValue(String id) {
		EngineFuels.ItemFuel fuel = EngineFuels.item(id);
		return fuel == null ? 0 : fuel.mjPerTick();
	}

	/** Burn ticks left of the item burning. */
	public int burnTime() {
		return burnTime;
	}

	public void setBurnTime(int burnTime) {
		this.burnTime = burnTime;
	}

	/** Burn ticks of the item burning when it started (for the screen's flame). */
	public int totalBurnTime() {
		return totalBurnTime;
	}

	public void setTotalBurnTime(int totalBurnTime) {
		this.totalBurnTime = totalBurnTime;
	}

	/** The id of the item burning (or last burnt), or null. */
	public String fuelItem() {
		return fuelItem;
	}

	public void setFuelItem(String fuelItem) {
		this.fuelItem = fuelItem;
	}

	/** Burn ticks counted toward the next ash. */
	public int ashProgress() {
		return ashProgress;
	}

	public void setAshProgress(int ashProgress) {
		this.ashProgress = ashProgress;
	}
}
