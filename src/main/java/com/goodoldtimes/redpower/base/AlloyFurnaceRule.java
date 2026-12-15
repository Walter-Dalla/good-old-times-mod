package com.goodoldtimes.redpower.base;

/**
 * The fire and the progress of the alloy furnace. A fuel is taken only while a recipe can be made,
 * and the progress is lost in any tick without fire or without a recipe.
 */
public final class AlloyFurnaceRule {
	/** Ticks of one operation. */
	public static final int COOK_TICKS = 200;
	/** Light of the block while it burns. */
	public static final int LIGHT = 13;

	/** The furnace around the rule: its slots and its recipes. */
	public interface Host {
		/** Whether a recipe matches the inputs and its result fits the output slot. */
		boolean canSmelt();

		/**
		 * Takes one fuel from the fuel slot, leaving its container if it has one.
		 *
		 * @return its burn ticks; 0 when there is no fuel, and then nothing is taken
		 */
		int takeFuel();

		/** Takes the inputs of the matching recipe and adds its result to the output slot. */
		void smelt();
	}

	private int totalBurn;
	private int burnTime;
	private int cookTime;
	private boolean active;

	/** Burn ticks of the fuel taken last. */
	public int totalBurn() {
		return totalBurn;
	}

	/** Burn ticks left of that fuel. */
	public int burnTime() {
		return burnTime;
	}

	/** Ticks done of the current operation. */
	public int cookTime() {
		return cookTime;
	}

	/** Whether the block is lit. */
	public boolean active() {
		return active;
	}

	/** Puts back a saved state. */
	public void restore(int totalBurn, int burnTime, int cookTime, boolean active) {
		this.totalBurn = Math.max(0, totalBurn);
		this.burnTime = Math.max(0, burnTime);
		this.cookTime = Math.max(0, cookTime);
		this.active = active;
	}

	/**
	 * One game tick.
	 *
	 * @return whether the block went from lit to unlit or back; a fire that ends and starts again in
	 *         the same tick is no change
	 */
	public boolean tick(Host host) {
		boolean wasActive = active;
		if (burnTime > 0) {
			burnTime--;
			if (burnTime == 0) {
				active = false;
			}
		}

		boolean canSmelt = host.canSmelt();
		if (burnTime == 0 && canSmelt) {
			burnTime = totalBurn = Math.max(0, host.takeFuel());
			if (burnTime > 0) {
				active = true;
			}
		}

		if (burnTime > 0 && canSmelt) {
			cookTime++;
			if (cookTime >= COOK_TICKS) {
				cookTime = 0;
				host.smelt();
			}
		} else {
			cookTime = 0;
		}
		return active != wasActive;
	}

	/** The fire left on a gauge of {@code n} steps. */
	public int burnScaled(int n) {
		return totalBurn == 0 ? 0 : burnTime * n / totalBurn;
	}

	/** The progress on a gauge of {@code n} steps. */
	public int cookScaled(int n) {
		return cookTime * n / COOK_TICKS;
	}
}
