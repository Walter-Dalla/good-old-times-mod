package com.goodoldtimes.forestry.factory;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;

/**
 * The still: distils biomass into biofuel. A batch leaves the resource tank whole and then gives its
 * product step by step.
 */
public final class StillRule {
	public static final int MIN_MJ = 1;
	public static final int MAX_MJ = 90;
	/** MJ one work step costs. */
	public static final int ACTIVATION_MJ = 18;
	public static final int CAPACITY_MJ = 100;

	/** Units each tank holds. */
	public static final int TANK_CAPACITY = 10000;

	public static final int SLOT_CAN_OUTPUT = 0;
	public static final int SLOT_CAN_INPUT = 1;
	public static final int SLOT_FILLED_INPUT = 2;
	public static final int SLOTS = 3;
	/** The answer of {@link #slotFor} for an item the machine refuses. */
	public static final int NO_SLOT = -1;

	/**
	 * A recipe. A batch takes {@code time x in} units at once.
	 *
	 * @param inFluid fluid id taken
	 * @param in units of it one step stands for
	 * @param outFluid fluid id given
	 * @param out units of it one step gives
	 * @param time steps of a batch
	 */
	public record Recipe(String inFluid, int in, String outFluid, int out, int time) {}

	/** The machine around the rule: its slots, the liquid containers and the recipes. */
	public interface Host {
		/** The id of the item in the slot, or null when it is empty. */
		String itemAt(int slot);

		/** The fluid a filled container in the slot can pour, or null when none can. */
		String fluidIn(int slot);

		/** Whether the item is an empty container of some liquid. */
		boolean isEmptyContainer(String item);

		/** Empties the filled container of the slot into the tank, only when all of it fits. */
		void pour(int slot, Tank tank);

		/** Fills one empty container of {@code from} with the tank's liquid into {@code to}, if it can. */
		void bottle(int from, int to, Tank tank);

		/** The first recipe, by id, that takes the liquid, or null. */
		Recipe findRecipe(String fluid);
	}

	private final Host host;
	private final Tank resourceTank = new Tank(TANK_CAPACITY);
	private final Tank productTank = new Tank(TANK_CAPACITY);
	/** The recipe of the resource tank's liquid, looked up every {@link #update}. */
	private Recipe recipe;
	private int distillationTime;
	private int distillationTotalTime;

	public StillRule(Host host) {
		this.host = host;
	}

	/** Every tick, without energy: the filled container in, the empty one out, the recipe looked up. */
	public void update() {
		if (isInput(host.fluidIn(SLOT_FILLED_INPUT))) {
			host.pour(SLOT_FILLED_INPUT, resourceTank);
		}
		if (host.itemAt(SLOT_CAN_INPUT) != null) {
			host.bottle(SLOT_CAN_INPUT, SLOT_CAN_OUTPUT, productTank);
		}
		// An empty tank still remembers its liquid, so a batch running keeps its recipe.
		String fluid = resourceTank.fluid();
		recipe = fluid == null ? null : host.findRecipe(fluid);
	}

	/**
	 * One work step.
	 *
	 * @return whether it did something, so it costs {@link #ACTIVATION_MJ}
	 */
	public boolean work() {
		if (recipe == null) {
			return false;
		}
		if (distillationTime > 0) {
			distillationTime -= recipe.in();
			// The tank takes what fits; the rest of the product is lost.
			productTank.fill(recipe.outFluid(), recipe.out(), true);
			return true;
		}
		int batch = recipe.time() * recipe.in();
		if (productTank.amount() + recipe.out() > TANK_CAPACITY || resourceTank.amount() < batch) {
			return false;
		}
		distillationTime = distillationTotalTime = batch;
		resourceTank.setAmount(resourceTank.amount() - batch);
		return true;
	}

	/** Whether some recipe takes the liquid (null: no). */
	public boolean isInput(String fluid) {
		return fluid != null && host.findRecipe(fluid) != null;
	}

	/**
	 * The slot automation puts the item in, or {@link #NO_SLOT}.
	 *
	 * @param fluid the fluid the item can pour as a filled container, or null
	 */
	public int slotFor(String item, String fluid) {
		if (isInput(fluid)) {
			return SLOT_FILLED_INPUT;
		}
		return host.isEmptyContainer(item) ? SLOT_CAN_INPUT : NO_SLOT;
	}

	/** Whether automation may take from the slot. */
	public static boolean canExtract(int slot) {
		return slot == SLOT_CAN_OUTPUT;
	}

	/** For loading: the saved counters, as they are. The tanks are loaded through their setters. */
	public void restore(int distillationTime, int distillationTotalTime) {
		this.distillationTime = distillationTime;
		this.distillationTotalTime = distillationTotalTime;
	}

	public Tank resourceTank() {
		return resourceTank;
	}

	public Tank productTank() {
		return productTank;
	}

	/** Units left to distil of the batch. */
	public int distillationTime() {
		return distillationTime;
	}

	/** Units the batch had when it started (for the screen). */
	public int distillationTotalTime() {
		return distillationTotalTime;
	}
}
